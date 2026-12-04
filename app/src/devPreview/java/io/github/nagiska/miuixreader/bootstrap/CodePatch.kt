package io.github.nagiska.miuixreader.bootstrap

import java.io.IOException
import java.io.InputStream
import java.nio.ByteBuffer
import java.security.KeyFactory
import java.security.MessageDigest
import java.security.Signature
import java.security.spec.X509EncodedKeySpec
import java.util.Base64

/** Bootstrap wire format. This package always loads from the installed, opt-in APK. */
internal object CodePatch {
    const val PACKAGE = "io.github.nagiska.miuixreader.preview.glasmio.hot"
    const val MAX_BYTES = 8 * 1024 * 1024
    private const val PUBLIC_KEY = "MFkwEwYHKoZIzj0CAQYIKoZIzj0DAQcDQgAElyzBBJaI2Z3/k0ZwQ1oC+vPitmKX4rg172XyWcTSKyTyAgwdKSeMd0zxHIr+D97O3YUAS9MNUZq23OfvXL0rIw=="
    private val magic = "MIUIHOT1".toByteArray(Charsets.US_ASCII)
    private val revisionFormat = Regex("[0-9a-f]{40}")
    private val key by lazy {
        KeyFactory.getInstance("EC").generatePublic(X509EncodedKeySpec(Base64.getDecoder().decode(PUBLIC_KEY)))
    }

    data class Verified(val host: ByteArray, val revision: String, val id: String, val dex: Array<ByteBuffer>)

    fun read(input: InputStream): ByteArray = input.readNBytes(MAX_BYTES + 1).also {
        if (it.size > MAX_BYTES) throw IOException("Patch exceeds 8 MiB")
    }

    fun verify(bytes: ByteArray): Verified {
        require(bytes.size in 100..MAX_BYTES) { "Invalid patch size" }
        val cursor = ByteBuffer.wrap(bytes)
        require(ByteArray(magic.size).also { cursor.get(it) }.contentEquals(magic)) { "Not a reader code patch" }
        val signedSize = cursor.int
        val offset = cursor.position()
        require(signedSize in (offset + 32 + 40 + 1 + 4 + 112)..(bytes.size - 8)) { "Invalid patch header" }
        val signatureSize = bytes.size - signedSize
        require(signatureSize in 8..80) { "Invalid patch signature" }
        val authentic = Signature.getInstance("SHA256withECDSA").run {
            initVerify(key)
            update(bytes, 0, signedSize)
            verify(bytes, signedSize, signatureSize)
        }
        require(authentic) { "Untrusted patch signer or altered file" }
        cursor.limit(signedSize)
        val host = ByteArray(32).also { cursor.get(it) }
        val rev = ByteArray(40).also { cursor.get(it) }.toString(Charsets.US_ASCII)
        require(revisionFormat.matches(rev)) { "Missing source revision" }
        val count = cursor.get().toInt()
        require(count in 1..16) { "Invalid DEX count" }
        val dex = Array(count) {
            require(cursor.remaining() >= 4) { "Missing DEX length" }
            val length = cursor.int
            require(length in 112..cursor.remaining()) { "Invalid DEX length" }
            val start = cursor.position()
            require(bytes[start] == 'd'.code.toByte() && bytes[start + 1] == 'e'.code.toByte() &&
                bytes[start + 2] == 'x'.code.toByte() && bytes[start + 3] == '\n'.code.toByte()) { "Invalid DEX header" }
            cursor.position(start + length)
            ByteBuffer.wrap(bytes.copyOfRange(start, start + length))
        }
        require(!cursor.hasRemaining()) { "Unexpected patch payload" }
        val id = MessageDigest.getInstance("SHA-256").digest(bytes).toHexString()
        return Verified(host, rev, id, dex)
    }
}
