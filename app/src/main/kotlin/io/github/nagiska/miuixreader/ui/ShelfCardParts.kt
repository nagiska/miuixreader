package io.github.nagiska.miuixreader.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf

// Only the native card holds its cover, edit action and delete confirmation callback.
internal val LocalShelfCardDetails = staticCompositionLocalOf<@Composable (String, Boolean) -> Unit> {
    error("ShelfCardDetails must be inside a reader card")
}

@Composable
internal fun ShelfCardDetails(title: String, featured: Boolean) {
    LocalShelfCardDetails.current(title, featured)
}

internal interface ShelfCardPreview {
    val glassLayout: ReaderGlassLayout

    @Composable
    fun Controls()

    @Composable
    fun RenderCard(featured: Boolean, title: String, progress: Float?, neverOpened: Boolean)
}

internal val LocalShelfCardPreview = staticCompositionLocalOf<ShelfCardPreview?> { null }
