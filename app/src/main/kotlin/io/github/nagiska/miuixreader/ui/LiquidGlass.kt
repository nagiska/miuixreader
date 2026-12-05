package io.github.nagiska.miuixreader.ui

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.nagiska.miuixreader.data.DEFAULT_LIQUID_GLASS_OPACITY
import io.github.neoruaa.glasmio.core.GlassAppearance
import io.github.neoruaa.glasmio.core.GlassDimensions
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.glass.GlassSurface
import io.github.neoruaa.glasmio.glass.NavigationGlassMaterial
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
private fun readerPanelShape(extraRadius: Int = 0): CornerBasedShape {
    val radius = CornerSize((LocalReaderGlassLayout.current.corner + extraRadius).dp)
    return GlasmioTheme.shapes.medium.copy(radius, radius, radius, radius)
}

/** Apply the inset outside the material so the rounded edge follows the keyboard as a unit. */
@Composable
internal fun Modifier.readerPopupInsets(): Modifier =
    windowInsetsPadding(WindowInsets.safeDrawing.union(WindowInsets.ime))
        .padding(horizontal = LocalReaderGlassLayout.current.sheetInset.dp, vertical = 12.dp)

/** Match the standard Glasmio modal dim layer, independently of the sheet glass. */
@Composable
internal fun readerPopupScrim(): Color =
    Color.Black.copy(alpha = if (GlasmioTheme.colors.isDark) 0.48f else 0.20f)

@Composable
internal fun ReaderPopupCard(
    modifier: Modifier = Modifier,
    solidColor: Color = GlasmioTheme.colors.elevatedBackground,
    content: @Composable BoxScope.() -> Unit,
) {
    val appearance = GlasmioTheme.appearance
    val layout = LocalReaderGlassLayout.current
    GlassSurface(
        modifier = modifier,
        shape = readerPanelShape(extraRadius = 6),
        material = NavigationGlassMaterial.RegularLarge,
        navigationSurfaceColor = solidColor.takeIf { appearance.reduceTransparency },
        navigationSurfaceAlphaMultiplier = if (appearance.reduceTransparency) 1f else 1.25f * LocalLiquidGlassOpacity.current,
        // Use the library's short-modal recipe at the default; keep explicit live frost overrides.
        frostRadius = layout.sheetFrost.takeIf { it != DefaultReaderGlassLayout.sheetFrost }?.dp,
        contentAlignment = Alignment.TopStart,
        content = content,
    )
}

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
