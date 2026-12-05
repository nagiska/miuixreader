package io.github.nagiska.miuixreader.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text as GlassText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import io.github.nagiska.miuixreader.R
import io.github.nagiska.miuixreader.data.AppThemeMode
import io.github.nagiska.miuixreader.data.BackgroundTarget
import io.github.nagiska.miuixreader.data.BookEntity
import io.github.nagiska.miuixreader.data.BookFormat
import io.github.nagiska.miuixreader.data.MAX_LIQUID_GLASS_OPACITY
import io.github.nagiska.miuixreader.data.MIN_LIQUID_GLASS_OPACITY
import io.github.nagiska.miuixreader.data.ReaderBackgroundMode
import io.github.nagiska.miuixreader.data.ReaderPreferences
import io.github.nagiska.miuixreader.data.bookFormat
import io.github.nagiska.miuixreader.data.overallReadingProgress
import io.github.nagiska.miuixreader.ui.theme.ReaderTheme
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.glass.GlasmioToolbarActionStyle
import io.github.neoruaa.glasmio.icons.SfIcon
import io.github.neoruaa.glasmio.icons.SfSymbol
import io.github.neoruaa.glasmio.scaffold.GlasmioScaffold
import io.github.neoruaa.glasmio.ui.GlasmioIconButton
import io.github.neoruaa.glasmio.ui.GlasmioTopBar
import io.github.neoruaa.glasmio.ui.GlasmioSegmentedControl
import io.github.neoruaa.glasmio.ui.GlasmioSlider
import io.github.neoruaa.glasmio.ui.GlasmioSwitch
import kotlin.math.roundToInt
import io.github.neoruaa.glasmio.ui.GlasmioAlertButtonRole
import io.github.neoruaa.glasmio.ui.GlasmioAlertButtonSpec
import io.github.neoruaa.glasmio.ui.GlasmioAlertDialog
import java.util.Locale
import kotlinx.coroutines.delay
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Add
import top.yukonga.miuix.kmp.icon.extended.Delete
import top.yukonga.miuix.kmp.icon.extended.Edit
import top.yukonga.miuix.kmp.icon.extended.File
import top.yukonga.miuix.kmp.icon.extended.Image
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun ReaderApp(
    viewModel: LibraryViewModel,
    onImport: () -> Unit,
    onOpen: (BookEntity) -> Unit,
    onImportBookshelfBackground: () -> Unit,
    onImportReaderBackground: () -> Unit,
    onImportBookCover: (BookEntity) -> Unit,
    onEditBook: (BookEntity, String, String) -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val shelfPreview = rememberReaderDevPreview()
    var settingsVisible by rememberSaveable { mutableStateOf(false) }
    var searchVisible by rememberSaveable { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<BookEntity?>(null) }
    var pendingEdit by remember { mutableStateOf<BookEntity?>(null) }

    LaunchedEffect(state.message) {
        if (state.message != null) {
            delay(3_500)
            viewModel.clearMessage()
        }
    }
    BackHandler(enabled = settingsVisible) { settingsVisible = false }
    BackHandler(enabled = !settingsVisible && searchVisible) {
        viewModel.setQuery("")
        searchVisible = false
    }

    ReaderTheme(themeMode = state.preferences.themeMode) {
        CompositionLocalProvider(
            LocalLiquidGlassOpacity provides state.preferences.liquidGlassOpacity,
            LocalShelfCardPreview provides shelfPreview,
            LocalReaderGlassLayout provides (shelfPreview?.glassLayout ?: DefaultReaderGlassLayout),
        ) {
            GlasmioLibrarySurfaces(
                preferences = state.preferences,
                background = { surfaceColor ->
                    HomeBackground(
                        path = state.preferences.bookshelfBackgroundPath,
                        scrim = state.preferences.bookshelfBackgroundScrim,
                        surfaceColor = surfaceColor,
                    )
                },
            ) {
                Scaffold(containerColor = Color.Transparent) { _ ->
                    Box(Modifier.fillMaxSize()) {
                        if (settingsVisible) {
                            SettingsScreen(
                                preferences = state.preferences,
                                onLiquidGlassChange = viewModel::setLiquidGlassEnabled,
                                onLiquidGlassOpacityChange = viewModel::setLiquidGlassOpacity,
                                onThemeModeChange = viewModel::setThemeMode,
                                onImportBookshelfBackground = onImportBookshelfBackground,
                                onImportReaderBackground = onImportReaderBackground,
                                onClearBookshelfBackground = {
                                    viewModel.clearBackground(BackgroundTarget.BOOKSHELF)
                                },
                                onClearReaderBackground = {
                                    viewModel.clearBackground(BackgroundTarget.READER)
                                },
                                onBack = { settingsVisible = false },
                            )
                        } else {
                            BookshelfScreen(
                                state = state,
                                searchVisible = searchVisible,
                                onSearchVisibleChange = { searchVisible = it },
                                onQueryChange = viewModel::setQuery,
                                onImport = onImport,
                                onOpen = onOpen,
                                onDelete = { pendingDelete = it },
                                onEdit = { pendingEdit = it },
                                onSettings = { settingsVisible = true },
                            )
                        }
                        pendingDelete?.let { book ->
                            GlasmioAlertDialog(
                                title = stringResourceCompat(R.string.delete_book_title),
                                message = book.title,
                                onDismissRequest = { pendingDelete = null },
                                buttons = listOf(
                                    GlasmioAlertButtonSpec(
                                        label = stringResourceCompat(R.string.cancel),
                                        onClick = { pendingDelete = null },
                                        role = GlasmioAlertButtonRole.Cancel,
                                    ),
                                    GlasmioAlertButtonSpec(
                                        label = stringResourceCompat(R.string.delete),
                                        onClick = {
                                            viewModel.delete(book)
                                            pendingDelete = null
                                        },
                                        role = GlasmioAlertButtonRole.Destructive,
                                    ),
                                ),
                            )
                        }
                        pendingEdit?.let { book ->
                            BookshelfGlassSheet(
                                show = true,
                                book = book,
                                onDismiss = { pendingEdit = null },
                                onImportCover = {
                                    pendingEdit = null
                                    onImportBookCover(book)
                                },
                                onSave = { title, author ->
                                    onEditBook(book, title, author)
                                    pendingEdit = null
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeBackground(
    path: String?,
    scrim: Float,
    surfaceColor: Color,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(surfaceColor),
    ) {
        if (path != null) {
            AsyncImage(
                model = path,
                contentDescription = null,
                modifier = Modifier.matchParentSize(),
                contentScale = ContentScale.Crop,
            )
            Box(
                Modifier
                    .matchParentSize()
                    .background(Color.Black.copy(alpha = scrim.coerceIn(0f, 0.9f))),
            )
        }
    }
}

@Composable
private fun BookshelfScreen(
    state: LibraryUiState,
    searchVisible: Boolean,
    onSearchVisibleChange: (Boolean) -> Unit,
    onQueryChange: (String) -> Unit,
    onImport: () -> Unit,
    onOpen: (BookEntity) -> Unit,
    onDelete: (BookEntity) -> Unit,
    onEdit: (BookEntity) -> Unit,
    onSettings: () -> Unit,
) {
    val hasBackgroundImage = state.preferences.bookshelfBackgroundPath != null
    val featuredBook = if (state.query.trim().isEmpty()) {
        state.books.firstOrNull { it.lastOpenedAt != null }
    } else {
        null
    }
    val regularBooks = if (featuredBook == null) {
        state.books
    } else {
        state.books.filterNot { it.id == featuredBook.id }
    }
    val listState = rememberLazyListState()
    val titleCollapsed by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 48
        }
    }
    val emptyStateColor = if (hasBackgroundImage) Color.White else GlasmioTheme.colors.content
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            GlasmioShelfBar(
                titleCollapsed = titleCollapsed,
                searchVisible = searchVisible,
                query = state.query,
                onQueryChange = onQueryChange,
                onSearch = { onSearchVisibleChange(true) },
                onCloseSearch = {
                    onQueryChange("")
                    onSearchVisibleChange(false)
                },
                onImport = onImport,
                onSettings = onSettings,
            )
        },
    ) { paddingValues ->
        Box(Modifier.fillMaxSize().padding(paddingValues).imePadding()) {
            if (state.books.isEmpty()) {
                if (state.query.isBlank()) {
                    EmptyShelf(
                        onImport = onImport,
                        contentColor = emptyStateColor,
                        modifier = Modifier.align(Alignment.Center),
                    )
                } else {
                    Text(
                        text = stringResourceCompat(R.string.search_empty),
                        modifier = Modifier.align(Alignment.Center),
                        color = emptyStateColor,
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    state = listState,
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        top = 16.dp,
                        end = 16.dp,
                        bottom = 96.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    featuredBook?.let { book ->
                        item(key = book.id) {
                            BookRow(
                                book = book,
                                featured = true,
                                onClick = { onOpen(book) },
                                onDelete = { onDelete(book) },
                                onEdit = { onEdit(book) },
                            )
                        }
                    }
                    items(regularBooks, key = { it.id }) { book ->
                        BookRow(
                            book = book,
                            onClick = { onOpen(book) },
                            onDelete = { onDelete(book) },
                            onEdit = { onEdit(book) },
                        )
                    }
                }
            }
            if (state.isImporting || state.message != null) {
                Column(
                    modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (state.isImporting) {
                        ReaderGlassCard {
                            Text(
                                text = stringResourceCompat(R.string.importing),
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                            )
                        }
                    }
                    state.message?.let { message ->
                        ReaderGlassCard {
                            Text(message, modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyShelf(
    onImport: () -> Unit,
    contentColor: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(stringResourceCompat(R.string.bookshelf_empty), color = contentColor)
        Button(onClick = onImport) {
            Icon(MiuixIcons.Add, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(stringResourceCompat(R.string.import_books))
        }
    }
}

@Composable
private fun BookRow(
    book: BookEntity,
    featured: Boolean = false,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    onEdit: () -> Unit,
) {
    ReaderGlassCard(modifier = Modifier.fillMaxWidth(), onClick = onClick) {
        BookRowContent(book = book, featured = featured, onDelete = onDelete, onEdit = onEdit)
    }
}

@Composable
private fun BookshelfGlassSheet(
    show: Boolean,
    book: BookEntity?,
    onDismiss: () -> Unit,
    onImportCover: () -> Unit,
    onSave: (String, String) -> Unit,
) {
    val titleState = remember { TextFieldState() }
    val authorState = remember { TextFieldState() }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val dismissSheet = {
        keyboardController?.hide()
        focusManager.clearFocus(force = true)
        onDismiss()
    }
    LaunchedEffect(book?.id) {
        if (book != null) {
            titleState.edit { replace(0, length, book.title) }
            authorState.edit { replace(0, length, book.author) }
        }
    }
    BackHandler(enabled = show && book != null) { dismissSheet() }
    val visibility = remember { MutableTransitionState(false) }
    visibility.targetState = show && book != null
    AnimatedVisibility(visibleState = visibility, modifier = Modifier.fillMaxSize(), enter = fadeIn()) {
        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(readerPopupScrim())
                    .pointerInput(show) {
                        awaitEachGesture {
                            val down = awaitFirstDown(
                                requireUnconsumed = false,
                                pass = PointerEventPass.Initial,
                            )
                            val slop = viewConfiguration.touchSlop
                            var moved = 0f
                            var isTap = true
                            while (true) {
                                val event = awaitPointerEvent(pass = PointerEventPass.Final)
                                val change = event.changes.firstOrNull { it.id == down.id }
                                    ?: break
                                if (change.changedToUp()) {
                                    isTap = !change.isConsumed
                                    break
                                }
                                if (change.isConsumed) {
                                    isTap = false
                                    break
                                }
                                moved += change.positionChange().getDistance()
                                if (moved > slop) {
                                    isTap = false
                                    break
                                }
                            }
                            if (isTap) dismissSheet()
                        }
                    },
            )
            Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().readerPopupInsets()) {
                ReaderPopupCard(Modifier.fillMaxWidth().animateEnterExit(enter = slideInVertically { it })) {
                    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp)) {
                        Text(
                            text = stringResourceCompat(R.string.edit_book_info),
                            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                            style = MiuixTheme.textStyles.body1.copy(fontWeight = FontWeight.Medium),
                            textAlign = TextAlign.Center,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(width = 58.dp, height = 82.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MiuixTheme.colorScheme.surfaceContainerHigh),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (book?.coverPath != null) {
                                    AsyncImage(
                                        model = book.coverPath,
                                        contentDescription = null,
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Crop,
                                    )
                                } else {
                                    Icon(MiuixIcons.Image, contentDescription = null)
                                }
                            }
                            Button(
                                onClick = {
                                    keyboardController?.hide()
                                    focusManager.clearFocus(force = true)
                                    onImportCover()
                                },
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(MiuixIcons.Image, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text(stringResourceCompat(R.string.change_cover))
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        TextField(
                            state = titleState,
                            modifier = Modifier.fillMaxWidth(),
                            label = stringResourceCompat(R.string.title_label),
                        )
                        Spacer(Modifier.height(8.dp))
                        TextField(
                            state = authorState,
                            modifier = Modifier.fillMaxWidth(),
                            label = stringResourceCompat(R.string.author_label),
                        )
                        Spacer(Modifier.height(16.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            TextButton(
                                text = stringResourceCompat(R.string.cancel),
                                onClick = dismissSheet,
                                modifier = Modifier.weight(1f),
                            )
                            Button(
                                onClick = {
                                    keyboardController?.hide()
                                    focusManager.clearFocus(force = true)
                                    onSave(titleState.text.toString(), authorState.text.toString())
                                },
                                enabled = titleState.text.isNotBlank(),
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(stringResourceCompat(R.string.save))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BookRowContent(
    book: BookEntity,
    featured: Boolean,
    onDelete: () -> Unit,
    onEdit: () -> Unit,
) {
    val progress = remember(book.lastOpenedAt, book.progression, book.format) {
        book.overallReadingProgress()
    }
    val details: @Composable (String, Boolean) -> Unit = { title, featuredDetails ->
        BookRowDetails(book = book, title = title, featured = featuredDetails, onDelete = onDelete, onEdit = onEdit)
    }
    CompositionLocalProvider(LocalShelfCardDetails provides details) {
        val preview = LocalShelfCardPreview.current
        val neverOpened = book.lastOpenedAt == null
        if (preview == null) {
            LiveShelfCard(featured, book.title, progress, neverOpened)
        } else {
            preview.RenderCard(featured, book.title, progress, neverOpened)
        }
    }
}

@Composable
internal fun ShelfRecentLabel(modifier: Modifier = Modifier) {
    Text(
        text = stringResourceCompat(R.string.book_recently_read),
        color = GlasmioTheme.colors.accent,
        style = MiuixTheme.textStyles.body2.copy(fontWeight = FontWeight.Medium),
        modifier = modifier,
    )
}

@Composable
private fun BookRowDetails(
    book: BookEntity,
    title: String,
    featured: Boolean,
    onDelete: () -> Unit,
    onEdit: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().then(if (featured) Modifier else Modifier.padding(14.dp)),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BookCover(book = book, featured = featured)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(
                text = title,
                color = GlasmioTheme.colors.content,
                maxLines = if (featured) 3 else 2,
                overflow = TextOverflow.Ellipsis,
                style = if (featured) {
                    MiuixTheme.textStyles.body1.copy(fontSize = 22.sp, fontWeight = FontWeight.Bold)
                } else {
                    MiuixTheme.textStyles.body1.copy(fontWeight = FontWeight.Medium)
                },
            )
            if (book.author.isNotBlank()) {
                Text(
                    text = book.author,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = GlasmioTheme.colors.secondaryContent,
                    style = MiuixTheme.textStyles.body2,
                )
            }
            Text(
                text = "${book.bookFormat.label} · ${formatBytes(book.sizeBytes)}",
                color = GlasmioTheme.colors.secondaryContent,
                style = MiuixTheme.textStyles.body2,
                maxLines = if (featured) 1 else Int.MAX_VALUE,
                overflow = if (featured) TextOverflow.Ellipsis else TextOverflow.Clip,
            )
        }
        Column {
            IconButton(onClick = onEdit) {
                Icon(
                    MiuixIcons.Edit,
                    contentDescription = stringResourceCompat(R.string.edit_book_info),
                    tint = GlasmioTheme.colors.secondaryContent,
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    MiuixIcons.Delete,
                    contentDescription = stringResourceCompat(R.string.delete),
                    tint = GlasmioTheme.colors.secondaryContent,
                )
            }
        }
    }
}

@Composable
private fun BookCover(book: BookEntity, featured: Boolean) {
    val coverModifier = Modifier
        .size(width = if (featured) 82.dp else 58.dp, height = if (featured) 116.dp else 82.dp)
        .clip(RoundedCornerShape(8.dp))
    if (book.coverPath != null) {
        AsyncImage(
            model = book.coverPath,
            contentDescription = null,
            modifier = coverModifier,
            contentScale = ContentScale.Crop,
        )
    } else {
        Box(
            modifier = coverModifier.background(GlasmioTheme.colors.elevatedBackground),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = when (book.bookFormat) {
                        BookFormat.CBZ -> MiuixIcons.Image
                        else -> MiuixIcons.File
                    },
                    contentDescription = null,
                    tint = GlasmioTheme.colors.secondaryContent,
                )
                Text(
                    text = book.bookFormat.label,
                    color = GlasmioTheme.colors.secondaryContent,
                    style = MiuixTheme.textStyles.body2,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
    }
}

@Composable
internal fun ShelfCardProgress(
    progress: Float?,
    neverOpened: Boolean,
    showLabel: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val label = when {
        neverOpened -> stringResourceCompat(R.string.book_progress_not_started)
        progress == null -> stringResourceCompat(R.string.book_progress_unknown)
        else -> stringResourceCompat(R.string.book_progress_percent, (progress * 100).toInt())
    }
    val progressModifier = if (showLabel) modifier else modifier.semantics { stateDescription = label }
    Column(modifier = progressModifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (showLabel) {
            Text(
                text = label,
                style = MiuixTheme.textStyles.body2,
                color = GlasmioTheme.colors.secondaryContent,
            )
        }
        if (progress == null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.15f)),
            )
        } else {
            LinearProgressIndicator(progress = progress, modifier = Modifier.fillMaxWidth(), height = 6.dp)
        }
    }
}

@Composable
private fun SettingsScreen(
    preferences: ReaderPreferences,
    onLiquidGlassChange: (Boolean) -> Unit,
    onLiquidGlassOpacityChange: (Float) -> Unit,
    onThemeModeChange: (AppThemeMode) -> Unit,
    onImportBookshelfBackground: () -> Unit,
    onImportReaderBackground: () -> Unit,
    onClearBookshelfBackground: () -> Unit,
    onClearReaderBackground: () -> Unit,
    onBack: () -> Unit,
) {
    val layout = LocalReaderGlassLayout.current
    val sectionColor = if (preferences.bookshelfBackgroundPath == null) {
        GlasmioTheme.colors.content
    } else {
        Color.White
    }
    val title = stringResourceCompat(R.string.settings)
    val scrollState = rememberScrollState()
    var titleHeight by remember { mutableIntStateOf(0) }
    val showCompactTitle by remember(scrollState) {
        derivedStateOf { titleHeight > 0 && scrollState.value >= titleHeight }
    }
    GlasmioScaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom),
        edgeBlur = true,
        topBar = {
            // This layer owns only the back action and compact title, not another glass slab.
            val fallback = if (GlasmioTheme.appearance.reduceTransparency) {
                Modifier.background(GlasmioTheme.colors.groupedBackground)
            } else Modifier
            Box(
                modifier = Modifier.fillMaxWidth().then(fallback)
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top))
                    .heightIn(min = layout.settingsHeader.dp),
                contentAlignment = Alignment.Center,
            ) {
                GlasmioTopBar(
                    title = if (showCompactTitle) title else "",
                    collapseProgress = if (showCompactTitle) 1f else 0f,
                    navigationStyle = GlasmioToolbarActionStyle.Separated,
                    navigation = {
                        GlasmioIconButton(onClick = onBack, size = 44.dp) {
                            SfIcon(
                                symbol = SfSymbol.ChevronBack,
                                contentDescription = stringResourceCompat(R.string.back),
                                size = 22.dp,
                                mirrored = LocalLayoutDirection.current == LayoutDirection.Rtl,
                            )
                        }
                    },
                )
            }
        },
    ) { paddingValues ->
        Column(
            modifier = Modifier.fillMaxSize().consumeWindowInsets(paddingValues)
                .verticalScroll(scrollState).padding(paddingValues)
                .padding(horizontal = layout.settingsInset.dp),
        ) {
            // Use scrollable top padding so cards continue *under* the progressive blur.
            GlassText(
                text = title,
                modifier = Modifier.fillMaxWidth().onSizeChanged { titleHeight = it.height }
                    .padding(start = 4.dp, top = layout.settingsGap.dp, bottom = 16.dp)
                    .semantics { heading() },
                color = sectionColor,
                style = GlasmioTheme.typography.headlineLarge,
            )
            SettingsSection(stringResourceCompat(R.string.appearance), sectionColor)
            ReaderGlassCard(Modifier.fillMaxWidth()) {
                Column(
                    Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    GlassText(stringResourceCompat(R.string.theme_mode), color = GlasmioTheme.colors.content)
                    GlasmioSegmentedControl(
                        items = listOf(
                            AppThemeMode.SYSTEM to stringResourceCompat(R.string.theme_system),
                            AppThemeMode.LIGHT to stringResourceCompat(R.string.theme_light),
                            AppThemeMode.DARK to stringResourceCompat(R.string.theme_dark),
                        ),
                        selected = preferences.themeMode,
                        onSelected = onThemeModeChange,
                        modifier = Modifier.fillMaxWidth(),
                        height = 40.dp,
                    )
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            GlassText(stringResourceCompat(R.string.liquid_glass), color = GlasmioTheme.colors.content)
                            GlassText(
                                stringResourceCompat(R.string.liquid_glass_summary),
                                color = GlasmioTheme.colors.secondaryContent,
                                style = GlasmioTheme.typography.bodyMedium,
                            )
                        }
                        GlasmioSwitch(checked = preferences.liquidGlassEnabled, onCheckedChange = onLiquidGlassChange)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        GlassText(stringResourceCompat(R.string.liquid_glass_opacity), color = GlasmioTheme.colors.content)
                        GlassText("${(preferences.liquidGlassOpacity * 100).roundToInt()}%", color = GlasmioTheme.colors.secondaryContent)
                    }
                    GlasmioSlider(
                        value = preferences.liquidGlassOpacity,
                        onValueChange = { onLiquidGlassOpacityChange((it * 10).roundToInt() / 10f) },
                        valueRange = MIN_LIQUID_GLASS_OPACITY..MAX_LIQUID_GLASS_OPACITY,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            SettingsSection(stringResourceCompat(R.string.backgrounds), sectionColor)
            BackgroundPreferenceCard(
                title = stringResourceCompat(R.string.bookshelf_background),
                summary = stringResourceCompat(
                    if (preferences.bookshelfBackgroundPath == null) {
                        R.string.background_default
                    } else {
                        R.string.background_custom
                    },
                ),
                imagePath = preferences.bookshelfBackgroundPath,
                onClick = onImportBookshelfBackground,
                onClear = onClearBookshelfBackground,
            )
            Spacer(Modifier.height(12.dp))
            BackgroundPreferenceCard(
                title = stringResourceCompat(R.string.reader_background),
                summary = stringResourceCompat(
                    when (preferences.readerBackgroundMode) {
                        ReaderBackgroundMode.FOLLOW_THEME -> R.string.background_default
                        ReaderBackgroundMode.COLOR -> R.string.background_solid
                        ReaderBackgroundMode.IMAGE -> R.string.background_custom
                    },
                ),
                imagePath = preferences.readerBackgroundPath,
                onClick = onImportReaderBackground,
                onClear = onClearReaderBackground,
            )
            LocalShelfCardPreview.current?.Controls()
            ReaderCodeUpdateEntry()
            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
private fun SettingsSection(title: String, color: Color) {
    GlassText(
        title,
        modifier = Modifier.padding(start = 12.dp, top = 12.dp, bottom = 8.dp),
        color = color,
        style = GlasmioTheme.typography.titleSmall,
    )
}

@Composable
private fun BackgroundPreferenceCard(
    title: String,
    summary: String,
    imagePath: String?,
    onClick: () -> Unit,
    onClear: () -> Unit,
) {
    ReaderGlassCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (imagePath == null) {
                Box(
                    modifier = Modifier
                        .size(width = 76.dp, height = 54.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MiuixTheme.colorScheme.surfaceContainerHigh),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(MiuixIcons.Image, contentDescription = null)
                }
            } else {
                AsyncImage(
                    model = imagePath,
                    contentDescription = null,
                    modifier = Modifier.size(width = 76.dp, height = 54.dp).clip(RoundedCornerShape(8.dp)),
                    contentScale = ContentScale.Crop,
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, style = MiuixTheme.textStyles.body1.copy(fontWeight = FontWeight.Medium))
                Text(summary, style = MiuixTheme.textStyles.body2)
            }
            if (imagePath != null) {
                IconButton(onClick = onClear) {
                    Icon(MiuixIcons.Delete, contentDescription = stringResourceCompat(R.string.restore_default))
                }
            }
        }
    }
}

@Composable
internal fun stringResourceCompat(id: Int, vararg args: Any): String =
    androidx.compose.ui.res.stringResource(id, *args)

private fun formatBytes(bytes: Long): String = when {
    bytes >= 1024 * 1024 -> String.format(Locale.getDefault(), "%.1f MB", bytes / (1024f * 1024f))
    bytes >= 1024 -> String.format(Locale.getDefault(), "%.0f KB", bytes / 1024f)
    else -> "$bytes B"
}
