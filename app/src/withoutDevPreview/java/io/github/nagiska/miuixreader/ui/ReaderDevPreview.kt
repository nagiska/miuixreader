package io.github.nagiska.miuixreader.ui

import androidx.compose.runtime.Composable

/** Ordinary builds have neither a preview controller nor a source picker. */
@Composable
internal fun rememberReaderDevPreview(): ShelfCardPreview? = null

@Composable
internal fun rememberReaderPreviewGlassLayout(): ReaderGlassLayout = DefaultReaderGlassLayout
