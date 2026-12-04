import hashlib
import json
import struct
import tempfile
import unittest
from pathlib import Path
from zipfile import ZipFile

import reader_hot_code as hot


def synthetic_dex(names, variation=b""):
    names = sorted(names)
    n = len(names)
    strings = 112
    types = strings + n * 4
    classes = types + n * 4
    out = bytearray(classes + n * 32)
    out[:8] = b"dex\n039\0"
    for i, name in enumerate(names):
        struct.pack_into("<I", out, strings + i * 4, len(out))
        struct.pack_into("<I", out, types + i * 4, i)
        struct.pack_into("<I", out, classes + i * 32, i)
        out.extend(bytes([len(name)]) + name + b"\0")
    out.extend(variation)
    struct.pack_into("<3I", out, 32, len(out), 112, 0x12345678)
    struct.pack_into("<4I", out, 56, n, strings, n, types)
    struct.pack_into("<2I", out, 96, n, classes)
    return bytes(out)


class HotCodeTest(unittest.TestCase):
    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory()
        self.addCleanup(self.tmp.cleanup)
        self.root = Path(self.tmp.name)
        for relative in ("app/build.gradle.kts", "app/src/devPreview/AndroidManifest.xml", "gradle/libs.versions.toml",
                         "gradle/wrapper/gradle-wrapper.properties", hot.BOOTSTRAP / "CodePatch.kt"):
            p = self.root / relative
            p.parent.mkdir(parents=True, exist_ok=True)
            p.write_text("bootstrap is fixed\n")

    def apk(self, name, *, app=hot.REQUIRED, manifest=b"stable", change=b"", lib=b"", signing=b"one"):
        path = self.root / name
        with ZipFile(path, "x") as z:
            z.writestr("classes.dex", synthetic_dex({b"Landroidx/Foo;", hot.APP + b"R$style;", hot.APP + b"R;"}, lib))
            z.writestr("classes2.dex", synthetic_dex(app, change))
            z.writestr("AndroidManifest.xml", manifest)
            z.writestr("resources.arsc", b"resource table")
            z.writestr("META-INF/DEV.SF", signing)
        return path

    def test_only_app_code_and_apk_signature_may_differ(self):
        a, fingerprint = hot.inspect_apk(self.apk("host.apk"), self.root)
        b, next_fingerprint = hot.inspect_apk(self.apk("candidate.apk", change=b"new", signing=b"other"), self.root)
        self.assertEqual(fingerprint, next_fingerprint)
        self.assertNotEqual(a, b)
        for name, kwargs in (("new-manifest", {"manifest": b"different"}), ("new-lib", {"lib": b"different"})):
            self.assertNotEqual(fingerprint, hot.inspect_apk(self.apk(name, **kwargs), self.root)[1])
        (self.root / hot.BOOTSTRAP / "CodePatch.kt").write_text("changed bootstrap\n")
        self.assertNotEqual(fingerprint, hot.inspect_apk(self.root / "host.apk", self.root)[1])

    def test_reject_mixed_dex_and_missing_components(self):
        with self.assertRaisesRegex(ValueError, "Application code shares"):
            hot.inspect_apk(self.apk("mixed.apk", app=hot.REQUIRED | {b"Lforeign/X;"}), self.root)
        with self.assertRaisesRegex(ValueError, "Incomplete"):
            hot.inspect_apk(self.apk("partial.apk", app={hot.APP + b"MainActivity;"}), self.root)
        with self.assertRaises(ValueError):
            hot.dex_classes(synthetic_dex(hot.REQUIRED)[:-1])

    def test_candidate_capsule_bounds_and_wire_layout(self):
        data = synthetic_dex(hot.REQUIRED)
        info = {"apk_sha256": "12" * 32, "revision": "b" * 40, "compatibility": "ab" * 32, "dex_count": 1}
        capsule = self.root / "candidate.zip"
        with ZipFile(capsule, "x") as z:
            z.writestr("meta.json", json.dumps(info))
            z.writestr("patch-0.dex", data)
        self.assertEqual((info, [data]), hot.read_candidate(capsule))
        with ZipFile(capsule, "a") as z:
            z.writestr("unexpected.dex", data)
        with self.assertRaisesRegex(ValueError, "Unexpected"):
            hot.read_candidate(capsule)
        payload = hot.encode_payload(info["apk_sha256"], info["revision"], [data])
        self.assertEqual(payload[:8], hot.MAGIC)
        self.assertEqual(int.from_bytes(payload[8:12], "big"), len(payload))
        self.assertEqual(payload[12:44].hex(), info["apk_sha256"])
        self.assertEqual(payload[44:84].decode(), info["revision"])
        self.assertEqual(payload[84:89], b"\x01" + struct.pack(">I", len(data)))
        self.assertEqual(hashlib.sha256(payload[89:]).digest(), hashlib.sha256(data).digest())
        with self.assertRaisesRegex(ValueError, "exceeds"):
            hot.encode_payload(info["apk_sha256"], info["revision"], [b"\0" * hot.MAX_PATCH])


if __name__ == "__main__":
    unittest.main()
