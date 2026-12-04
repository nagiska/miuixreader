package io.github.nagiska.miuixreader.bootstrap

import android.content.pm.ApplicationInfo
import android.util.AtomicFile
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException
import java.io.InputStream
import java.security.MessageDigest

/** One app-private slot; an unconfirmed boot is never automatically attempted twice. */
internal class CodeSlot(private val info: ApplicationInfo) {
    private val directory = File(info.dataDir, "files/reader-hot-code")
    private val patch = AtomicFile(File(directory, "patch"))
    private val trial = AtomicFile(File(directory, "trial"))
    private val accepted = AtomicFile(File(directory, "accepted"))
    private val installedApk = File(info.sourceDir)

    init {
        require(info.packageName == CodePatch.PACKAGE && (info.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0)
    }

    private fun apkStamp(): String = "${installedApk.absolutePath}:${installedApk.length()}:${installedApk.lastModified()}"

    fun stage(input: InputStream): String {
        val bytes = CodePatch.read(input)
        val verified = CodePatch.verify(bytes)
        val stamp = apkStamp()
        require(verified.host.contentEquals(digestApk())) { "Patch was not built for this exact host APK" }
        require(apkStamp() == stamp) { "The host APK changed while verifying" }
        // The stamp is stored exclusively in the app's UID, after the full APK digest check.
        patch.writeAtomically { stream ->
            DataOutputStream(stream).apply {
                writeUTF(stamp)
                write(bytes)
                flush()
            }
        }
        trial.delete()
        accepted.delete()
        return verified.revision.take(7)
    }

    fun load(): CodePatch.Verified? {
        val input = try {
            patch.openRead()
        } catch (_: FileNotFoundException) {
            return null
        }
        return DataInputStream(input).use { reader ->
            if (reader.readUTF() != apkStamp()) return null
            CodePatch.verify(CodePatch.read(reader))
        }
    }

    fun mayTry(id: String): Boolean = trial.readId() != id || accepted.readId() == id

    fun begin(id: String) {
        if (accepted.readId() != id) trial.writeId(id)
    }

    fun confirm(id: String) {
        if (trial.readId() == id && accepted.readId() != id) accepted.writeId(id)
    }

    fun clear() {
        // Drop the patch before the trial markers. An interrupted rollback still boots the APK.
        patch.delete()
        trial.delete()
        accepted.delete()
    }

    private fun digestApk(): ByteArray {
        val digest = MessageDigest.getInstance("SHA-256")
        installedApk.inputStream().use { input ->
            val buffer = ByteArray(256 * 1024)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                digest.update(buffer, 0, count)
            }
        }
        return digest.digest()
    }

    private fun AtomicFile.readId(): String? = try {
        openRead().use { it.readNBytes(65).toString(Charsets.US_ASCII) }
    } catch (_: IOException) {
        null
    }

    private fun AtomicFile.writeId(id: String) = writeAtomically { it.write(id.toByteArray(Charsets.US_ASCII)) }

    private inline fun AtomicFile.writeAtomically(write: (java.io.FileOutputStream) -> Unit) {
        val output = startWrite()
        try {
            write(output)
            finishWrite(output)
        } catch (error: Exception) {
            failWrite(output)
            throw error
        }
    }
}
