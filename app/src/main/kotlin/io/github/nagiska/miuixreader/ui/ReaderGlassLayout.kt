package io.github.nagiska.miuixreader.ui

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf

@Immutable
internal data class ReaderGlassLayout(
    val settingsHeader: Int,
    val settingsInset: Int,
    val settingsGap: Int,
    val corner: Int,
    val frost: Int,
    val sheetFrost: Int,
    val sheetInset: Int,
    val sheetBottom: Int,
) {
    companion object {
        fun parse(values: Any?): ReaderGlassLayout? {
            val list = values as? List<*> ?: return null
            val limits = listOf(48..80, 8..32, 4..32, 8..40, 4..36, 4..40, 0..32, 8..48)
            if (list.size != limits.size) return null
            val ints = list.mapIndexed { index, value ->
                (value as? Int)?.takeIf { it in limits[index] } ?: return null
            }
            return ReaderGlassLayout(ints[0], ints[1], ints[2], ints[3], ints[4], ints[5], ints[6], ints[7])
        }
    }
}

internal val DefaultReaderGlassLayout = requireNotNull(ReaderGlassLayout.parse(readerGlassLayoutValues()))
internal val LocalReaderGlassLayout = staticCompositionLocalOf { DefaultReaderGlassLayout }
