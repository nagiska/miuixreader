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
    fun changingTheSourceChangesWhichBooksMatch() {
        val baseline = readFixture("ShelfSearch.kt")
        val titleOnly = readFixture("ShelfSearchTitleOnly.kt")

        val books = listOf("浮光之城" to "林岚", "纸上星河" to "陈弦", "山间来信" to "林岚")
        fun count(interpreter: Interpreter, query: String): Int = books.count { (title, author) ->
            interpreter.call("matchesShelfBook", title, author, query) == true
        }

        assertEquals(2, count(baseline, " 林岚 "))
        assertEquals(0, count(titleOnly, " 林岚 "))
        for (fixture in listOf(baseline, titleOnly)) {
            assertEquals(1, count(fixture, "星河"))
            assertEquals(3, count(fixture, ""))
            assertEquals(true, fixture.call("matchesShelfBook", "Orbital", "Lin", " ORB "))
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

    private fun readFixture(name: String): Interpreter {
        val fixturesDir = requireNotNull(System.getProperty("bookshelfPreview.fixturesDir")) {
            "Missing path to the preview APK's source fixtures"
        }
        val fixture = File(fixturesDir, name)
        require(fixture.isFile) { "Missing test fixture: $fixture" }
        val source = fixture.inputStream().use(::readPreviewSource)
        val parsed = KotlinParser.parse(source, path = name)
        assertFalse(parsed.diagnostics.joinToString(), parsed.hasErrors)
        return Interpreter(parsed.program, Registry())
    }
}
