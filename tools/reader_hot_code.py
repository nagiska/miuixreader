#!/usr/bin/env python3
"""Export app-owned DEX from a CI-built preview and sign it for one exact installed host."""

import argparse
import base64
import hashlib
import json
import re
import struct
import subprocess
from pathlib import Path
from zipfile import ZIP_STORED, ZipFile

APP = b"Lio/github/nagiska/miuixreader/"
REQUIRED = {
    APP + name + b";" for name in (
        b"ReaderApplication", b"MainActivity", b"ReaderActivity", b"tts/NarrationService",
        b"bootstrap/ReaderCodeFactory", b"bootstrap/CodeRecoveryActivity",
    )
}
BOOTSTRAP = Path("app/src/devPreview/java/io/github/nagiska/miuixreader/bootstrap")
MAGIC = b"MIUIHOT1"
MAX_PATCH = 8 * 1024 * 1024
MAX_DEX = 64 * 1024 * 1024
HEX256 = re.compile(r"[0-9a-f]{64}")
REV = re.compile(r"[0-9a-f]{40}")
APK_DEX = re.compile(r"classes(?:[2-9]|[1-9][0-9]+)?\.dex")
APK_SIGNATURE = re.compile(r"META-INF/(?:MANIFEST\.MF|[^/]+\.(?:SF|RSA|DSA|EC))", re.I)


def must(condition, message):
    if not condition:
        raise ValueError(message)


def file_hash(path):
    with path.open("rb") as stream:
        return hashlib.file_digest(stream, "sha256").hexdigest()


def dex_classes(data):
    """Parse only class definitions (not references), preserving D8's dex partition."""
    must(112 <= len(data) <= MAX_DEX and re.fullmatch(rb"dex\n[0-9]{3}\0", data[:8]), "Not a supported DEX")
    size, header, endian = struct.unpack_from("<3I", data, 32)
    must((size, header, endian) == (len(data), 112, 0x12345678), "Unsupported DEX header")
    strings_n, strings, types_n, types = struct.unpack_from("<4I", data, 56)
    count, classes = struct.unpack_from("<2I", data, 96)
    for offset, n, stride in ((strings, strings_n, 4), (types, types_n, 4), (classes, count, 32)):
        must(offset >= 112 and n > 0 and offset + n * stride <= len(data), "Invalid DEX table bounds")
    result = set()
    for i in range(count):
        kind, = struct.unpack_from("<I", data, classes + i * 32)
        must(kind < types_n, "Invalid DEX class type index")
        index, = struct.unpack_from("<I", data, types + kind * 4)
        must(index < strings_n, "Invalid DEX descriptor index")
        p, = struct.unpack_from("<I", data, strings + index * 4)
        must(112 <= p < len(data), "Invalid DEX descriptor offset")
        for _ in range(5):
            must(p < len(data), "Truncated DEX descriptor length")
            p += 1
            if data[p - 1] & 128 == 0:
                break
        else:
            raise ValueError("Invalid DEX descriptor length")
        end = data.find(b"\0", p, p + 4096)
        must(end > p and data[p:p + 1] == b"L" and data[end - 1:end] == b";", "Invalid DEX descriptor")
        result.add(data[p:end])
    must(len(result) == count, "Duplicate DEX definition")
    return result


def owns_code(descriptor):
    # AAPT puts the app's R classes into the resource DEX alongside library R classes.
    # These IDs (and BuildConfig) stay in the installed loader, not in the patch.
    return descriptor.startswith(APP) and descriptor not in {APP + b"R;", APP + b"BuildConfig;"} \
        and not descriptor.startswith(APP + b"R$")


def record(digest, name, content_hash):
    name = name.encode("utf-8")
    digest.update(struct.pack(">I", len(name)))
    digest.update(name)
    digest.update(content_hash)


def inspect_apk(apk, source):
    own, dependencies, classes = [], [], set()
    compatibility = hashlib.sha256(b"reader-code-host-v1\0")
    with ZipFile(apk) as z:
        entries = sorted(z.infolist(), key=lambda i: i.filename)
        must(len({i.filename for i in entries}) == len(entries), "Duplicate APK entries")
        for i in entries:
            if i.is_dir() or APK_SIGNATURE.fullmatch(i.filename):
                continue
            if APK_DEX.fullmatch(i.filename):
                must(i.file_size <= MAX_DEX, "DEX exceeds export limit")
                data = z.read(i)
                definitions = dex_classes(data)
                if any(owns_code(name) for name in definitions):
                    foreign = sorted(x for x in definitions if not x.startswith(APP))
                    must(not foreign, f"Application code shares {i.filename} with {foreign[:3]}")
                    must(not classes.intersection(definitions), "App classes duplicated across DEX files")
                    classes.update(definitions)
                    own.append(data)
                else:
                    dependencies.append(hashlib.sha256(data).digest())
            else:
                with z.open(i) as f:
                    record(compatibility, i.filename, hashlib.file_digest(f, "sha256").digest())
    must(REQUIRED <= classes and dependencies and 0 < len(own) <= 16, "Incomplete reader hot APK")
    for i, digest in enumerate(sorted(dependencies)):
        record(compatibility, f"dependency-dex/{i}", digest)
    stable = [Path("app/build.gradle.kts"), Path("app/src/devPreview/AndroidManifest.xml"),
              Path("gradle/libs.versions.toml"), Path("gradle/wrapper/gradle-wrapper.properties")]
    stable += sorted(p.relative_to(source) for p in (source / BOOTSTRAP).glob("*.kt"))
    must(len(stable) > 4, "Missing host bootstrap source")
    for name in stable:
        record(compatibility, f"source/{name.as_posix()}", bytes.fromhex(file_hash(source / name)))
    return own, compatibility.hexdigest()


def canonical_meta(raw):
    must(len(raw) <= 4096, "Oversize metadata")
    data = json.loads(raw)
    must(type(data) is dict and data.keys() == {"revision", "compatibility", "apk_sha256", "dex_count"}, "Invalid metadata")
    must(all(type(data[k]) is str and pattern.fullmatch(data[k]) for k, pattern in (
        ("revision", REV), ("compatibility", HEX256), ("apk_sha256", HEX256),
    )), "Invalid build identity or digest")
    must(type(data["dex_count"]) is int and 1 <= data["dex_count"] <= 16, "Invalid metadata DEX count")
    return data


def encode_payload(host, revision, dex):
    must(HEX256.fullmatch(host) and REV.fullmatch(revision) and 0 < len(dex) <= 16, "Malformed patch identity")
    body = bytes.fromhex(host) + revision.encode("ascii") + bytes([len(dex)])
    body += b"".join(struct.pack(">I", len(data)) + data for data in dex)
    must(12 + len(body) + 80 <= MAX_PATCH, "Patch exceeds 8 MiB")
    return MAGIC + struct.pack(">I", 12 + len(body)) + body


def export(args):
    own, compatibility = inspect_apk(args.apk, args.source)
    apk_hash = file_hash(args.apk)
    encode_payload(apk_hash, args.revision, own)  # Verify the candidate can fit in one bounded document.
    info = {"revision": args.revision, "compatibility": compatibility, "apk_sha256": apk_hash,
            "dex_count": len(own)}
    raw = (json.dumps(info, sort_keys=True) + "\n").encode("utf-8")
    with ZipFile(args.output, "x", ZIP_STORED) as z:
        z.writestr("meta.json", raw)
        for n, data in enumerate(own):
            z.writestr(f"patch-{n}.dex", data)
    with args.info.open("xb") as stream:
        stream.write(raw)
    print("CI candidate SHA-256:", file_hash(args.output))
    print("CI metadata SHA-256:", file_hash(args.info))
    print("Host APK SHA-256:", apk_hash)
    print("Found", len(own), "application DEX files; compatibility", compatibility)


def read_candidate(path):
    must(path.stat().st_size <= MAX_PATCH + 8192, "Oversize candidate")
    with ZipFile(path) as z:
        must(z.getinfo("meta.json").file_size <= 4096, "Oversize candidate metadata")
        meta = canonical_meta(z.read("meta.json"))
        names = [f"patch-{n}.dex" for n in range(meta["dex_count"])]
        must(z.namelist() == ["meta.json", *names], "Unexpected candidate files")
        must(sum(z.getinfo(n).file_size for n in names) <= MAX_PATCH, "Expanded candidate exceeds limit")
        dex = [z.read(n) for n in names]
        classes = set()
        for data in dex:
            defined = dex_classes(data)
            must(all(name.startswith(APP) for name in defined) and not classes.intersection(defined), "Foreign or duplicate classes")
            classes.update(defined)
    must(REQUIRED <= classes, "Incomplete application code")
    return meta, dex


def sign(args):
    must(args.host_info.stat().st_size <= 4096 and file_hash(args.host_info) == args.host_info_sha256,
         "Host identity does not match verified Actions metadata")
    host = canonical_meta(args.host_info.read_bytes())
    must(file_hash(args.host_apk) == host["apk_sha256"], "Host APK is not the selected baseline")
    must(args.candidate.stat().st_size <= MAX_PATCH + 8192 and file_hash(args.candidate) == args.candidate_sha256,
         "Candidate does not match the verified Actions artifact")
    candidate, dex = read_candidate(args.candidate)
    must(candidate["revision"] == args.revision, "Wrong source revision")
    must(candidate["compatibility"] == host["compatibility"],
         "Manifest, resources, dependency bytes or loader changed; install a compatible host instead")
    must(args.key.is_file() and not args.key.is_symlink() and args.key.stat().st_mode & 0o077 == 0,
         "Signing key must be a private, non-symlink file")
    public_der = subprocess.check_output(["openssl", "pkey", "-in", str(args.key), "-pubout", "-outform", "DER"])
    pinned, = re.findall(r'private const val PUBLIC_KEY = "([A-Za-z0-9+/=]+)"',
                        (args.source / BOOTSTRAP / "CodePatch.kt").read_text())
    must(public_der == base64.b64decode(pinned, validate=True), "Signing key does not match the development host")
    message = encode_payload(host["apk_sha256"], candidate["revision"], dex)
    signature = subprocess.check_output(["openssl", "dgst", "-sha256", "-sign", str(args.key)], input=message)
    must(8 <= len(signature) <= 80, "Unexpected signature encoding")
    with args.output.open("xb") as stream:
        stream.write(message + signature)
    print("Signed patch SHA-256:", file_hash(args.output))


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    sub = parser.add_subparsers(required=True)
    make = sub.add_parser("export")
    make.set_defaults(action=export)
    for name in ("apk", "info", "output"):
        make.add_argument(f"--{name}", type=Path, required=True)
    create = sub.add_parser("sign")
    create.set_defaults(action=sign)
    for name in ("host-info", "host-apk", "candidate", "key", "output"):
        create.add_argument(f"--{name}", type=Path, required=True)
    for name in ("host-info-sha256", "candidate-sha256"):
        create.add_argument(f"--{name}", required=True)
    for command in (make, create):
        command.add_argument("--revision", required=True)
        command.add_argument("--source", type=Path, default=Path.cwd())
    args = parser.parse_args()
    try:
        args.action(args)
    except (ValueError, KeyError, OSError, subprocess.SubprocessError) as error:
        parser.exit(2, f"reader hot code: {error}\n")


if __name__ == "__main__":
    main()
