package io.github.nagiska.miuixreader.preview

import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException

internal const val MAX_PREVIEW_SOURCE_BYTES = 16 * 1024

/** One interpreted file, with the unmodified reader source before the preview-only declarations. */
internal fun bookshelfPreviewSource(readerSource: String, demoSource: String): String = "$readerSource\n\n$demoSource"

/** Read one user-selected, local source document. No filesystem path or extra permission is needed. */
@Throws(IOException::class)
internal fun readPreviewSource(input: InputStream): String {
    val bytes = ByteArrayOutputStream()
    val buffer = ByteArray(4096)
    while (true) {
        val count = input.read(buffer)
        if (count == -1) break
        if (bytes.size() + count > MAX_PREVIEW_SOURCE_BYTES) {
            throw IOException("预览源码超过 16 KB")
        }
        bytes.write(buffer, 0, count)
    }
    val source = try {
        Charsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes.toByteArray())).toString()
    } catch (error: CharacterCodingException) {
        throw IOException("预览源码不是有效的 UTF-8 文本", error)
    }
    return source.removePrefix("\uFEFF").also {
        if (it.isBlank()) throw IOException("预览源码为空")
    }
}
