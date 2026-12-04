package io.github.nagiska.miuixreader.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import io.github.nagiska.miuixreader.R
import io.github.nagiska.miuixreader.data.AppThemeMode
import io.github.nagiska.miuixreader.data.ReaderPreferences
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.glass.GlasmioBackdropHost
import io.github.neoruaa.glasmio.ui.GlasmioIconButton
import io.github.neoruaa.glasmio.ui.GlasmioSearchBar
import io.github.neoruaa.glasmio.ui.GlasmioTopBar
import io.github.neoruaa.glasmio.ui.GlasmioTopBarStyle
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Add
import top.yukonga.miuix.kmp.icon.extended.Search
import top.yukonga.miuix.kmp.icon.extended.Settings

/** Only the wallpaper is sampled; every card, bar and modal stays in the overlay layer. */
@Composable
internal fun GlasmioLibrarySurfaces(
    preferences: ReaderPreferences,
    background: @Composable (Color) -> Unit,
    content: @Composable () -> Unit,
) {
    val dark = when (preferences.themeMode) {
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
    }
    ReaderGlasmioTheme(
        isDark = dark,
        liquidGlassEnabled = preferences.liquidGlassEnabled,
        adaptiveColorScheme = preferences.bookshelfBackgroundPath != null,
    ) {
        val baseColor = GlasmioTheme.colors.groupedBackground
        if (preferences.bookshelfBackgroundPath == null) {
            GlasmioBackdropHost(sampledColor = baseColor, modifier = Modifier.fillMaxSize()) { content() }
        } else {
            GlasmioBackdropHost(
                modifier = Modifier.fillMaxSize(),
                sampledContent = { background(baseColor) },
                overlayContent = { content() },
            )
        }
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
    val edge = Modifier.fillMaxWidth()
        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top))
        .padding(vertical = 8.dp)
    if (searchVisible) {
        Box(edge.padding(horizontal = 16.dp).height(52.dp), contentAlignment = Alignment.Center) {
            ShelfSearchField(query, onQueryChange, onCloseSearch)
        }
    } else {
        // This toolbar's action group owns its material. A second full-width glass
        // shell would clip the group's press animation and draw glass over its buttons.
        GlasmioTopBar(
            title = stringResourceCompat(R.string.bookshelf_title),
            modifier = edge,
            style = if (titleCollapsed) GlasmioTopBarStyle.Default else GlasmioTopBarStyle.CompactLargeTitle,
            actions = {
                ShelfAction(MiuixIcons.Search, R.string.search, onSearch)
                ShelfAction(MiuixIcons.Add, R.string.import_books, onImport)
                ShelfAction(MiuixIcons.Settings, R.string.settings, onSettings)
            },
        )
    }
}

@Composable
private fun ShelfAction(icon: ImageVector, label: Int, onClick: () -> Unit) {
    GlasmioIconButton(onClick = onClick, size = 44.dp) {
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
