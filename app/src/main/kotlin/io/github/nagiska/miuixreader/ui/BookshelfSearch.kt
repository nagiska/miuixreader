package io.github.nagiska.miuixreader.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.Text as BookshelfMessage
import top.yukonga.miuix.kmp.basic.TextButton as BookshelfButton

internal fun normalizeBookshelfQuery(query: String): String = query.trim()

internal fun matchesBookshelfSearch(title: String, author: String, query: String): Boolean {
    return query.isBlank() || title.contains(query, ignoreCase = true) || author.contains(query, ignoreCase = true)
}

/** Compiled by the reader and interpreted from the same source by the isolated preview. */
@Composable
internal fun BookshelfSearchEmpty(
    message: String,
    clearLabel: String,
    contentColor: Color,
    modifier: Modifier,
    onClear: () -> Unit,
) {
    Column(
        modifier = modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        BookshelfMessage(text = message, color = contentColor)
        BookshelfButton(text = clearLabel, onClick = onClear)
    }
}
