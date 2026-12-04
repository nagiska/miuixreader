package io.github.nagiska.miuixreader.ui

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import io.github.nagiska.miuixreader.R
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import ma7moud3ly.fast.compose.interpreter.BindingPack
import ma7moud3ly.fast.compose.interpreter.Registry
import ma7moud3ly.fast.compose.parser.Diagnostic
import ma7moud3ly.fast.compose.ui.ComposeCode
import ma7moud3ly.fast.compose.ui.FastComposeContent
import ma7moud3ly.fast.compose.ui.rememberBasicRegistry
import ma7moud3ly.fast.compose.ui.rememberComposeCode
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme

private const val PREVIEW_PREFERENCES = "reader_glass_live_preview"
private const val SOURCE_URI = "shared_source_uri"
private const val SOURCE_ASSET = "LiveShelfCard.kt"
private const val READ_GRANT = Intent.FLAG_GRANT_READ_URI_PERMISSION

private fun Context.sourcePreferences(): SharedPreferences =
    applicationContext.getSharedPreferences(PREVIEW_PREFERENCES, Context.MODE_PRIVATE)

private data class LoadedReaderSource(
    val text: String?,
    val layout: ReaderGlassLayout = DefaultReaderGlassLayout,
)

private data class ReaderSourceWatch(
    val source: LoadedReaderSource,
    val status: Int,
    val version: Int,
    val document: Uri?,
)

/** Both activities read the same URI while started. Resetting it returns to the APK's source. */
@Composable
private fun rememberReaderSourceWatch(): ReaderSourceWatch {
    val context = LocalContext.current.applicationContext
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val preferences = remember(context) { context.sourcePreferences() }
    val builtIn = remember(context) {
        val text = try {
            context.assets.open(SOURCE_ASSET).use(::readShelfSource)
        } catch (_: IOException) {
            null
        }
        LoadedReaderSource(text)
    }
    var identifier by remember(preferences) { mutableStateOf(preferences.getString(SOURCE_URI, null)) }
    DisposableEffect(preferences) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { prefs, key ->
            if (key == SOURCE_URI || key == null) identifier = prefs.getString(SOURCE_URI, null)
        }
        preferences.registerOnSharedPreferenceChangeListener(listener)
        identifier = preferences.getString(SOURCE_URI, null)
        onDispose { preferences.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    val uri = remember(identifier) { identifier?.let(Uri::parse)?.takeIf { it.scheme == "content" } }
    var loaded by remember(uri, builtIn) { mutableStateOf(builtIn) }
    var version by remember(uri) { mutableIntStateOf(0) }
    var status by remember(uri) {
        mutableIntStateOf(if (uri == null) R.string.reader_dev_preview_off else R.string.reader_dev_preview_reading)
    }
    LaunchedEffect(uri, lifecycle, builtIn) {
        if (uri == null) return@LaunchedEffect
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            var lastRead: String? = null
            while (isActive) {
                try {
                    val text = withContext(Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)?.use(::readShelfSource)
                            ?: throw IOException("No source stream")
                    }
                    if (text != lastRead) {
                        lastRead = text
                        val layout = withContext(Dispatchers.Default) { parseReaderPreviewLayout(text) }
                        if (layout == null) {
                            status = R.string.reader_dev_preview_code_error
                        } else {
                            loaded = LoadedReaderSource(text, layout)
                            version++
                            status = R.string.reader_dev_preview_active
                        }
                    }
                } catch (_: SecurityException) {
                    loaded = builtIn
                    status = R.string.reader_dev_preview_access_lost
                    break
                } catch (_: IOException) {
                    lastRead = null
                    status = R.string.reader_dev_preview_bad_file
                }
                delay(700L)
            }
        }
    }
    return ReaderSourceWatch(loaded, status, version, uri)
}

@Composable
internal fun rememberReaderPreviewGlassLayout(): ReaderGlassLayout = rememberReaderSourceWatch().source.layout

/** Debug opt-in only. The interpreter cannot access the user's repository or navigation. */
@Composable
internal fun rememberReaderDevPreview(): ShelfCardPreview {
    val context = LocalContext.current.applicationContext
    val preferences = remember(context) { context.sourcePreferences() }
    val watch = rememberReaderSourceWatch()
    var grantFailed by remember { mutableStateOf(false) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri?.scheme == "content") {
            try {
                context.contentResolver.takePersistableUriPermission(uri, READ_GRANT)
                val previous = preferences.getString(SOURCE_URI, null)?.let(Uri::parse)
                preferences.edit().putString(SOURCE_URI, uri.toString()).apply()
                if (previous != null && previous != uri) releasePreviewGrant(context, previous)
                grantFailed = false
            } catch (_: SecurityException) {
                grantFailed = true
            }
        }
    }
    val source = watch.source.text
    val code = if (source == null) null else rememberComposeCode(source, path = SOURCE_ASSET)
    LaunchedEffect(code, source) {
        if (code != null && source != null && code.source != source) code.update(source)
    }
    val badCode = code != null && (code.program?.hasShelfEntry() != true ||
        code.diagnostics.any { it.severity == Diagnostic.Severity.ERROR } || code.logs.any { it.isError })
    val registry = rememberBasicRegistry(ReaderDevCardBindings)
    val renderedCode = if (badCode) null else code
    val message = when {
        grantFailed -> R.string.reader_dev_preview_access_lost
        badCode -> R.string.reader_dev_preview_code_error
        else -> watch.status
    }
    return remember(renderedCode, registry, watch, message, picker, preferences, context) {
        ReaderDevPreviewImpl(
            code = renderedCode,
            registry = registry,
            glassLayout = watch.source.layout,
            status = message,
            version = watch.version,
            hasSource = watch.document != null,
            onSelect = { picker.launch(arrayOf("*/*")) },
            onDisable = {
                preferences.edit().remove(SOURCE_URI).apply()
                watch.document?.let { releasePreviewGrant(context, it) }
                grantFailed = false
            },
        )
    }
}

private fun releasePreviewGrant(context: Context, uri: Uri) {
    try {
        context.contentResolver.releasePersistableUriPermission(uri, READ_GRANT)
    } catch (_: SecurityException) {
        // It may already have been revoked by the provider.
    }
}

private class ReaderDevPreviewImpl(
    private val code: ComposeCode?,
    private val registry: Registry,
    override val glassLayout: ReaderGlassLayout,
    @param:StringRes private val status: Int,
    private val version: Int,
    private val hasSource: Boolean,
    private val onSelect: () -> Unit,
    private val onDisable: () -> Unit,
) : ShelfCardPreview {
    @Composable
    override fun Controls() {
        SmallTitle(text = stringResourceCompat(R.string.reader_dev_preview_title))
        ReaderGlassCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text(stringResourceCompat(R.string.reader_dev_preview_summary), style = MiuixTheme.textStyles.body2)
                val statusText = if (status == R.string.reader_dev_preview_active) {
                    stringResourceCompat(status, version)
                } else {
                    stringResourceCompat(status)
                }
                Text(statusText, style = MiuixTheme.textStyles.body2, modifier = Modifier.padding(vertical = 8.dp))
                TextButton(text = stringResourceCompat(R.string.reader_dev_preview_pick), onClick = onSelect)
                if (hasSource) {
                    TextButton(text = stringResourceCompat(R.string.reader_dev_preview_disable), onClick = onDisable)
                }
            }
        }
    }

    @Composable
    override fun RenderCard(featured: Boolean, title: String, progress: Float?, neverOpened: Boolean) {
        if (code == null) {
            LiveShelfCard(featured, title, progress, neverOpened)
        } else {
            FastComposeContent(
                code = code,
                entry = LIVE_SHELF_ENTRY,
                registry = registry,
                arguments = listOf(featured, title, progress, neverOpened),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/** Only basic Compose plus these three native book card pieces, not the full preview registry. */
private object ReaderDevCardBindings : BindingPack {
    override fun install(registry: Registry) = with(registry) {
        composable("ShelfRecentLabel(modifier)") { args -> ShelfRecentLabel(args.modifier()) }
        composable("ShelfCardDetails(title, featured)") { args ->
            ShelfCardDetails(title = args.string("title"), featured = args.boolean("featured", default = false))
        }
        composable("ShelfCardProgress(progress, neverOpened, showLabel, modifier)") { args ->
            ShelfCardProgress(
                progress = (args["progress"] as? Number)?.toFloat()?.takeIf { it.isFinite() }?.coerceIn(0f, 1f),
                neverOpened = args.boolean("neverOpened", default = false),
                showLabel = args.boolean("showLabel", default = true),
                modifier = args.modifier(),
            )
        }
    }
}
