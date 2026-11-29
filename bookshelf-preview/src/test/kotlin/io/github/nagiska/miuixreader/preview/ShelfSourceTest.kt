package io.github.nagiska.miuixreader.preview

import java.io.File
import java.io.IOException
import ma7moud3ly.fast.compose.interpreter.Interpreter
import ma7moud3ly.fast.compose.interpreter.Registry
import ma7moud3ly.fast.compose.parser.KotlinParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Test

class ShelfSourceTest {
    @Test
    fun previewInterpretsTheCompiledReadersSearchSource() {
        val readerSource = readSource("bookshelfPreview.readerSearchSource")
        val driver = readSource("bookshelfPreview.driver")
        val baseline = interpreter(readerSource, driver)
        val authorMatch = " || author.contains(query, ignoreCase = true)"
        check(authorMatch in readerSource)
        val titleOnly = interpreter(readerSource.replace(authorMatch, ""), driver)

        val books = listOf("浮光之城" to "林岚", "纸上星河" to "陈弦", "山间来信" to "林岚")
        fun count(interpreter: Interpreter, query: String): Int {
            val normalized = interpreter.call("normalizeBookshelfQuery", query)
            return books.count { (title, author) ->
                interpreter.call("matchesBookshelfSearch", title, author, normalized) == true
            }
        }
        assertEquals(2, count(baseline, " 林岚 "))
        assertEquals(0, count(titleOnly, " 林岚 "))
        for (preview in listOf(baseline, titleOnly)) {
            assertEquals(0, count(preview, "不存在"))
            assertEquals(1, count(preview, "星河"))
            assertEquals(3, count(preview, ""))
            assertEquals(true, preview.call("matchesBookshelfSearch", "Orbit", "Lin", "ORBıT"))
        }
    }

    @Test
    fun sourceReaderAcceptsUtf8AndRejectsOversizedOrInvalidInput() {
        val text = "fun hint() = \"只搜书名\""
        assertEquals(text, readPreviewSource("\uFEFF$text".byteInputStream()))
        val exactLimit = "a".repeat(MAX_PREVIEW_SOURCE_BYTES)
        assertEquals(exactLimit, readPreviewSource(exactLimit.byteInputStream()))
        assertThrows(IOException::class.java) { readPreviewSource((exactLimit + "a").byteInputStream()) }
        assertThrows(IOException::class.java) { readPreviewSource(byteArrayOf(0xff.toByte()).inputStream()) }
        assertThrows(IOException::class.java) { readPreviewSource(" \n".byteInputStream()) }
    }

    private fun readSource(property: String): String {
        val path = requireNotNull(System.getProperty(property)) { "Missing path property: $property" }
        return File(path).inputStream().use(::readPreviewSource)
    }

    private fun interpreter(readerSource: String, driver: String): Interpreter {
        val parsed = KotlinParser.parse(bookshelfPreviewSource(readerSource, driver), path = "BookshelfSearch.kt")
        assertFalse(parsed.diagnostics.joinToString(), parsed.hasErrors)
        return Interpreter(parsed.program, Registry().apply { install(BookshelfSearchStringBindings) })
    }
}
