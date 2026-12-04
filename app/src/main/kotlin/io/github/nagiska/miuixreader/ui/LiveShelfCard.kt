package io.github.nagiska.miuixreader.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** Compiled into ordinary builds and packaged verbatim in the opt-in live build. */
internal fun readerGlassLayoutValues(): List<Int> = listOf(
    56, // settings header height (dp)
    16, // settings horizontal inset (dp)
    12, // space after the settings header (dp)
    26, // glass corner radius (dp)
    20, // toolbar and card frost radius (dp)
    24, // reading sheet frost radius (dp)
    12, // reading sheet horizontal inset (dp)
    16, // reading sheet bottom content padding (dp), in addition to navigation insets
)

/** Shared by the compiled bookshelf and the opt-in development preview. */
@Composable
internal fun LiveShelfCard(
    featured: Boolean,
    title: String,
    progress: Float?,
    neverOpened: Boolean,
) {
    if (featured) {
        Column(modifier = Modifier.fillMaxWidth().padding(18.dp)) {
            ShelfRecentLabel(modifier = Modifier.padding(bottom = 12.dp))
            ShelfCardDetails(title = title, featured = true)
            Spacer(Modifier.height(14.dp))
            ShelfCardProgress(
                progress = progress,
                neverOpened = false,
                modifier = shelfProgressFill(Modifier, progress),
            )
        }
    } else {
        Box(modifier = Modifier.fillMaxWidth()) {
            ShelfCardDetails(title = title, featured = false)
            // Don't include the bar in the card's measured height.
            Box(modifier = Modifier.matchParentSize().padding(horizontal = 14.dp, vertical = 4.dp)) {
                ShelfCardProgress(
                    progress = progress,
                    neverOpened = neverOpened,
                    showLabel = false,
                    modifier = shelfProgressFill(Modifier.align(Alignment.BottomCenter), progress),
                )
            }
        }
    }
}

private fun shelfProgressFill(modifier: Modifier, progress: Float?): Modifier {
    if (progress == null) return modifier
    return modifier.drawWithContent {
        drawContent()
        // Match the native indicator's 6 dp bar and minimum rounded fill width.
        val barHeight = 6.dp.roundToPx().toFloat()
        if (size.width >= barHeight && size.height >= barHeight) {
            val fillWidth = barHeight + (size.width - barHeight) * progress
            drawRoundRect(
                color = Color(0xFFE53935),
                topLeft = Offset(0f, size.height - barHeight),
                size = Size(fillWidth, barHeight),
                cornerRadius = CornerRadius(barHeight / 2f),
            )
        }
    }
}
