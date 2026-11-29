package io.github.nagiska.miuixreader.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.nagiska.miuixreader.R
import io.github.nagiska.miuixreader.data.AppThemeMode
import io.github.nagiska.miuixreader.data.ReaderPreferences
import io.github.neoruaa.glasmio.core.GlassAppearance
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.glass.GlasmioBackdropHost
import io.github.neoruaa.glasmio.glass.GlassSurface
import io.github.neoruaa.glasmio.ui.GlasmioCard
import io.github.neoruaa.glasmio.ui.GlasmioIconButton
import io.github.neoruaa.glasmio.ui.GlasmioSearchBar
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Add
import top.yukonga.miuix.kmp.icon.extended.Search
import top.yukonga.miuix.kmp.icon.extended.Settings

/** Limits the theme and the sampled glass layer to the bookshelf, not settings or the reader. */
@Composable
internal fun GlasmioBookshelf(
    preferences: ReaderPreferences,
    background: @Composable (Color) -> Unit,
    content: @Composable () -> Unit,
) {
    val dark = when (preferences.themeMode) {
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
    }
    GlasmioTheme(
        isDark = dark,
        appearance = GlassAppearance(
            liquidGlassEnabled = preferences.liquidGlassEnabled,
            reduceTransparency = !preferences.liquidGlassEnabled,
            adaptiveColorScheme = preferences.liquidGlassEnabled && preferences.bookshelfBackgroundPath != null,
        ),
    ) {
        GlasmioBackdropHost(
            modifier = Modifier.fillMaxSize(),
            sampledContent = { background(GlasmioTheme.colors.groupedBackground) },
            overlayContent = { content() },
        )
    }
}

@Composable
internal fun GlasmioShelfBar(
    titleCollapsed: Boolean,
    searchVisible: Boolean,
    query: String,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    onCloseSearch: () -> Unit,
    onImport: () -> Unit,
    onSettings: () -> Unit,
) {
    Box(
        modifier = Modifier.fillMaxWidth()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top))
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .height(52.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (searchVisible) {
            ShelfSearchField(query, onQueryChange, onCloseSearch)
        } else {
            GlassSurface(
                modifier = Modifier.fillMaxSize(),
                shape = GlasmioTheme.shapes.medium,
                navigationSurfaceAlphaMultiplier = 1.25f * LocalLiquidGlassOpacity.current,
            ) {
                Row(
                    modifier = Modifier.fillMaxSize().padding(end = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = if (titleCollapsed) Alignment.Center else Alignment.CenterStart,
                    ) {
                        Text(
                            text = stringResourceCompat(R.string.bookshelf_title),
                            color = GlasmioTheme.colors.content,
                            style = GlasmioTheme.typography.titleLarge,
                            fontSize = if (titleCollapsed) 16.sp else 22.sp,
                            fontWeight = if (titleCollapsed) FontWeight.Medium else FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                    ShelfAction(MiuixIcons.Search, R.string.search, onSearch)
                    ShelfAction(MiuixIcons.Add, R.string.import_books, onImport)
                    ShelfAction(MiuixIcons.Settings, R.string.settings, onSettings)
                }
            }
        }
    }
}

@Composable
private fun ShelfAction(icon: ImageVector, label: Int, onClick: () -> Unit) {
    // The bar already draws the sampled material; the buttons don't record it again.
    GlasmioIconButton(onClick = onClick, sampleBackdrop = false, size = 44.dp) {
        Icon(icon, contentDescription = stringResourceCompat(label), tint = GlasmioTheme.colors.content)
    }
}

@Composable
private fun ShelfSearchField(query: String, onQueryChange: (String) -> Unit, onClose: () -> Unit) {
    var field by remember { mutableStateOf(TextFieldValue(query, TextRange(query.length))) }
    val keyboard = LocalSoftwareKeyboardController.current
    val focus = LocalFocusManager.current
    GlasmioSearchBar(
        query = field,
        onQueryChange = { next ->
            val textChanged = field.text != next.text
            field = next
            if (textChanged) onQueryChange(next.text)
        },
        active = true,
        onActiveChange = {},
        onClose = onClose,
        placeholder = stringResourceCompat(R.string.search_hint),
        closeContentDescription = stringResourceCompat(R.string.close),
        modifier = Modifier.fillMaxWidth(),
    )
    LaunchedEffect(Unit) { keyboard?.show() }
    DisposableEffect(focus, keyboard) {
        onDispose {
            keyboard?.hide()
            focus.clearFocus(force = true)
        }
    }
}

@Composable
internal fun GlasmioBookSurface(onClick: () -> Unit, content: @Composable () -> Unit) {
    if (GlasmioTheme.appearance.reduceTransparency) {
        GlasmioCard(modifier = Modifier.fillMaxWidth(), onClick = onClick) { content() }
    } else {
        GlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = GlasmioTheme.shapes.medium,
            navigationSurfaceAlphaMultiplier = 1.25f * LocalLiquidGlassOpacity.current,
            contentAlignment = Alignment.TopStart,
            onClick = onClick,
        ) { content() }
    }
}
