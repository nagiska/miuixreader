package io.github.nagiska.miuixreader.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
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
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** Debug opt-in only. No access to a repository, application files or navigation from the interpreter. */
@Composable
internal fun rememberReaderDevPreview(): ShelfCardPreview {
    val resolver = LocalContext.current.contentResolver
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var selected by rememberSaveable { mutableStateOf<String?>(null) }
    var selection by remember { mutableIntStateOf(0) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri?.scheme == "content") {
            selected = uri.toString()
            selection++
        }
    }
    val uri = remember(selected) { selected?.let(Uri::parse) }
    var text by remember(uri, selection) { mutableStateOf<String?>(null) }
    var version by remember(uri, selection) { mutableIntStateOf(0) }
    var status by remember(uri, selection) {
        mutableIntStateOf(if (uri == null) R.string.reader_dev_preview_off else R.string.reader_dev_preview_reading)
    }
    LaunchedEffect(uri, selection, lifecycle, resolver) {
        if (uri == null) return@LaunchedEffect
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (isActive) {
                try {
                    val next = withContext(Dispatchers.IO) {
                        resolver.openInputStream(uri)?.use(::readShelfSource) ?: throw IOException("No source stream")
                    }
                    if (next != text) {
                        text = next
                        version++
                    }
                    status = R.string.reader_dev_preview_active
                } catch (_: SecurityException) {
                    text = null
                    status = R.string.reader_dev_preview_access_lost
                    break
                } catch (_: IOException) {
                    status = R.string.reader_dev_preview_bad_file
                }
                delay(700L)
            }
        }
    }

    val source = text
    val code = if (source == null) null else rememberComposeCode(source, path = "$LIVE_SHELF_ENTRY.kt")
    LaunchedEffect(code, source) {
        if (code != null && source != null && code.source != source) code.update(source)
    }
    val badCode = code != null && (code.program?.hasShelfEntry() != true ||
        code.diagnostics.any { it.severity == Diagnostic.Severity.ERROR } || code.logs.any { it.isError })
    val registry = rememberBasicRegistry(ReaderDevCardBindings)
    val renderedCode = if (badCode) null else code
    val message = if (badCode && status == R.string.reader_dev_preview_active) {
        R.string.reader_dev_preview_code_error
    } else {
        status
    }
    return remember(renderedCode, registry, message, version, uri, picker) {
        ReaderDevPreviewImpl(
            code = renderedCode,
            registry = registry,
            status = message,
            version = version,
            hasSource = uri != null,
            onSelect = { picker.launch(arrayOf("*/*")) },
            onDisable = { selected = null },
        )
    }
}

private class ReaderDevPreviewImpl(
    private val code: ComposeCode?,
    private val registry: Registry,
    @param:StringRes private val status: Int,
    private val version: Int,
    private val hasSource: Boolean,
    private val onSelect: () -> Unit,
    private val onDisable: () -> Unit,
) : ShelfCardPreview {
    @Composable
    override fun Controls() {
        SmallTitle(text = stringResourceCompat(R.string.reader_dev_preview_title))
        Card(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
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
