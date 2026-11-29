package io.github.nagiska.miuixreader.ui

import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import ma7moud3ly.fast.compose.parser.ast.Program

internal const val LIVE_SHELF_ENTRY = "LiveShelfCard"
internal const val MAX_SHELF_SOURCE_BYTES = 16 * 1024
private val expectedParameters = listOf("featured", "title", "progress", "neverOpened")

internal fun Program.hasShelfEntry(): Boolean = functions.any {
    it.name == LIVE_SHELF_ENTRY && it.receiver == null && it.annotations.any { a -> a.name == "Composable" } &&
        it.params.map { p -> p.name } == expectedParameters
}

/** Bounded local document reader reused from the standalone bookshelf pilot. */
@Throws(IOException::class)
internal fun readShelfSource(input: InputStream): String {
    val bytes = ByteArrayOutputStream()
    val buffer = ByteArray(4096)
    while (true) {
        val count = input.read(buffer)
        if (count == -1) break
        if (bytes.size() + count > MAX_SHELF_SOURCE_BYTES) throw IOException("Preview file exceeds 16 KiB")
        bytes.write(buffer, 0, count)
    }
    val source = try {
        Charsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes.toByteArray())).toString()
    } catch (error: CharacterCodingException) {
        throw IOException("Preview file is not UTF-8", error)
    }
    return source.removePrefix("\uFEFF").also {
        if (it.isBlank()) throw IOException("Preview file is empty")
    }
}
