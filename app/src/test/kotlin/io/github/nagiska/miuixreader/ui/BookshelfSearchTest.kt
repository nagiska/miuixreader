package io.github.nagiska.miuixreader.ui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BookshelfSearchTest {
    @Test
    fun matchesTitleOrAuthorWithoutChangingCaseOrWhitespaceSemantics() {
        fun matches(query: String): Boolean = matchesBookshelfSearch("Orbit", "林岚", normalizeBookshelfQuery(query))
        assertTrue(matches("  oRB  "))
        assertTrue(matches("\t林岚 "))
        assertTrue(matches("   "))
        assertFalse(matches("星河"))
        assertTrue(matches("ORBıT")) // Kotlin ignoreCase handles dotless i without lowercasing the whole string.
    }
}
