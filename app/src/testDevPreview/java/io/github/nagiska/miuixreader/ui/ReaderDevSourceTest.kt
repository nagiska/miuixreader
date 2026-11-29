package io.github.nagiska.miuixreader.ui

import java.io.File
import java.io.IOException
import ma7moud3ly.fast.compose.parser.KotlinParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class ReaderDevSourceTest {
    @Test
    fun sharedShelfCardSourceIsStrictUtf8WithinLimitAndHasExpectedEntry() {
        val sourcePath = requireNotNull(System.getProperty(SHELF_SOURCE_PROPERTY)) {
            "Missing path property: $SHELF_SOURCE_PROPERTY"
        }
        val file = File(sourcePath)
        assertTrue("Shared shelf source file does not exist: $sourcePath", file.isFile)
        assertTrue(
            "Shared shelf source exceeds $MAX_SHELF_SOURCE_BYTES bytes",
            file.length() <= MAX_SHELF_SOURCE_BYTES,
        )

        val source = file.inputStream().use(::readShelfSource)
        val parsed = KotlinParser.parse(source, path = file.name)
        assertFalse(parsed.diagnostics.joinToString(), parsed.hasErrors)
        assertTrue("Expected the shared LiveShelfCard entry", parsed.program.hasShelfEntry())
    }

    @Test
    fun rejectsComposableWithWrongEntryName() {
        val parsed = parseSnippet(
            """
            @Composable
            internal fun NotLiveShelfCard(
                featured: Boolean,
                title: String,
                progress: Float?,
                neverOpened: Boolean,
            ) {}
            """.trimIndent(),
        )

        assertFalse(parsed.program.hasShelfEntry())
    }

    @Test
    fun rejectsComposableWithWrongParameterShape() {
        val parsed = parseSnippet(
            """
            @Composable
            internal fun LiveShelfCard(
                featured: Boolean,
                bookTitle: String,
                progress: Float?,
                neverOpened: Boolean,
            ) {}
            """.trimIndent(),
        )

        assertFalse(parsed.program.hasShelfEntry())
    }

    @Test
    fun boundedReaderAcceptsUtf8BomAndExactLimitButRejectsInvalidInputs() {
        assertEquals("书架", readShelfSource("\uFEFF书架".byteInputStream(Charsets.UTF_8)))

        val exactLimit = "a".repeat(MAX_SHELF_SOURCE_BYTES)
        assertEquals(exactLimit, readShelfSource(exactLimit.byteInputStream(Charsets.UTF_8)))

        assertThrows(IOException::class.java) { readShelfSource(byteArrayOf().inputStream()) }
        assertThrows(IOException::class.java) {
            readShelfSource(byteArrayOf(0xC3.toByte()).inputStream())
        }
        assertThrows(IOException::class.java) {
            readShelfSource((exactLimit + "a").byteInputStream(Charsets.UTF_8))
        }
    }

    private fun parseSnippet(source: String) = KotlinParser.parse(source, path = "ReaderDevSourceTest.kt")
        .also { assertFalse(it.diagnostics.joinToString(), it.hasErrors) }

    private companion object {
        const val SHELF_SOURCE_PROPERTY = "readerDevPreview.shelfSource"
    }
}
