package io.github.nagiska.miuixreader.ui

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.ZeroCornerSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.nagiska.miuixreader.data.DEFAULT_LIQUID_GLASS_OPACITY
import io.github.neoruaa.glasmio.core.GlassAppearance
import io.github.neoruaa.glasmio.core.GlassDimensions
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.glass.GlassSurface
import io.github.neoruaa.glasmio.ui.GlasmioCard

internal val LocalLiquidGlassOpacity = staticCompositionLocalOf {
    DEFAULT_LIQUID_GLASS_OPACITY
}

@Composable
internal fun ReaderGlasmioTheme(
    isDark: Boolean,
    liquidGlassEnabled: Boolean,
    adaptiveColorScheme: Boolean = false,
    content: @Composable () -> Unit,
) {
    GlasmioTheme(
        isDark = isDark,
        dimensions = GlassDimensions(regularCornerRadius = LocalReaderGlassLayout.current.corner.dp),
        appearance = GlassAppearance(
            liquidGlassEnabled = liquidGlassEnabled,
            reduceTransparency = !liquidGlassEnabled,
            adaptiveColorScheme = liquidGlassEnabled && adaptiveColorScheme,
        ),
        content = content,
    )
}

@Composable
private fun readerPanelShape(): CornerBasedShape {
    val radius = CornerSize(LocalReaderGlassLayout.current.corner.dp)
    return GlasmioTheme.shapes.medium.copy(radius, radius, radius, radius)
}

@Composable
internal fun readerSheetShape(): Shape = readerPanelShape().copy(
    bottomEnd = ZeroCornerSize,
    bottomStart = ZeroCornerSize,
)

/** Material only: callers keep their original layout, input and navigation callbacks. */
@Composable
internal fun ReaderGlassPanel(
    modifier: Modifier = Modifier,
    shape: Shape = readerPanelShape(),
    frostRadius: Dp = LocalReaderGlassLayout.current.frost.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    GlassSurface(
        modifier = modifier,
        shape = shape,
        navigationSurfaceColor = GlasmioTheme.colors.elevatedBackground.takeIf {
            GlasmioTheme.appearance.reduceTransparency
        },
        navigationSurfaceAlphaMultiplier = 1.25f * LocalLiquidGlassOpacity.current,
        frostRadius = frostRadius,
        contentAlignment = Alignment.TopStart,
        onClick = onClick,
        content = content,
    )
}

@Composable
internal fun ReaderGlassCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    if (GlasmioTheme.appearance.reduceTransparency) {
        GlasmioCard(modifier = modifier, onClick = onClick, content = content)
    } else {
        ReaderGlassPanel(modifier = modifier, onClick = onClick, content = content)
    }
}
