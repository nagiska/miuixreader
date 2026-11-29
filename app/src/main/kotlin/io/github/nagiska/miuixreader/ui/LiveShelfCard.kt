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
import androidx.compose.ui.unit.dp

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
            ShelfCardProgress(progress = progress, neverOpened = false)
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
                    modifier = Modifier.align(Alignment.BottomCenter),
                )
            }
        }
    }
}
