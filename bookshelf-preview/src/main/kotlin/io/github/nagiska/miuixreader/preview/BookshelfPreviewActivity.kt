package io.github.nagiska.miuixreader.preview

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ma7moud3ly.fast.compose.parser.Diagnostic
import ma7moud3ly.fast.compose.ui.FastComposeContent
import ma7moud3ly.fast.compose.ui.rememberBasicRegistry
import ma7moud3ly.fast.compose.ui.rememberComposeCode
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeController

private const val STATE_SOURCE_URI = "bookshelf.sourceUri"
private const val STATE_TITLE_ONLY = "bookshelf.titleOnlyExample"

/** Standalone preview: no ReaderApplication, database, or book permissions. */
class BookshelfPreviewActivity : ComponentActivity() {
    private lateinit var baseline: String
    private lateinit var titleOnlyExample: String
    private var source by mutableStateOf("")
    private var sourceStatus by mutableStateOf("")
    private var revision by mutableIntStateOf(0)
    private var document: Uri? = null
    private var useTitleOnlyExample = false
    private var watcher: Job? = null
    private val openSource = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            document = uri
            sourceStatus = "正在读取选中的预览文件…"
            watchSource()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        baseline = assets.open("ShelfSearch.kt").use(::readPreviewSource)
        titleOnlyExample = assets.open("ShelfSearchTitleOnly.kt").use(::readPreviewSource)
        useTitleOnlyExample = savedInstanceState?.getBoolean(STATE_TITLE_ONLY) ?: false
        document = savedInstanceState?.getString(STATE_SOURCE_URI)?.let(Uri::parse)
        val initialSource = exampleSource()
        source = initialSource
        sourceStatus = if (document == null) exampleStatus() else "正在恢复选中的预览文件…"
        enableEdgeToEdge()
        setContent {
            val code = rememberComposeCode(initialSource)
            val nextSource = source
            LaunchedEffect(nextSource) {
                if (code.source != nextSource) code.update(nextSource)
            }
            val registry = rememberBasicRegistry(ShelfMiuixBindings)
            val theme = remember { ThemeController(ColorSchemeMode.System) }
            MiuixTheme(controller = theme) {
                Column(
                    modifier = Modifier.fillMaxSize()
                        .background(MiuixTheme.colorScheme.surface)
                        .safeDrawingPadding()
                        .imePadding()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text("MiuixReader 书架预览", style = MiuixTheme.textStyles.body1)
                    Text("只用三本演示书，不读你的书库。", style = MiuixTheme.textStyles.body2)
                    Text("$sourceStatus · 源码更新 $revision 次", style = MiuixTheme.textStyles.body2)
                    TextButton(text = "选择实时预览文件", onClick = { openSource.launch(arrayOf("*/*")) })
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(text = "按书名或作者", onClick = {
                            showExample(titleOnly = false)
                        })
                        TextButton(text = "只搜书名", onClick = {
                            showExample(titleOnly = true)
                        })
                    }
                    if (code.diagnostics.any { it.severity == Diagnostic.Severity.ERROR }) {
                        Text("源码暂时有语法错误，保留上次能解析的画面。")
                    }
                    FastComposeContent(
                        code = code,
                        entry = "ShelfSearchPreview",
                        registry = registry,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        watchSource()
    }

    override fun onStop() {
        watcher?.cancel()
        watcher = null
        super.onStop()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(STATE_SOURCE_URI, document?.toString())
        outState.putBoolean(STATE_TITLE_ONLY, useTitleOnlyExample)
    }

    private fun showExample(titleOnly: Boolean) {
        watcher?.cancel()
        watcher = null
        document = null
        useTitleOnlyExample = titleOnly
        sourceStatus = exampleStatus()
        applySource(exampleSource())
    }

    private fun exampleSource(): String = if (useTitleOnlyExample) titleOnlyExample else baseline

    private fun exampleStatus(): String =
        if (useTitleOnlyExample) "内置示例 · 只搜书名" else "内置示例 · 按书名或作者"

    private fun watchSource() {
        watcher?.cancel()
        val uri = document ?: return
        watcher = lifecycleScope.launch {
            while (isActive) {
                try {
                    val next = withContext(Dispatchers.IO) {
                        contentResolver.openInputStream(uri)?.use(::readPreviewSource)
                            ?: throw IOException("无法打开预览文件")
                    }
                    applySource(next)
                    sourceStatus = "已读取文件 · 保存后自动刷新"
                } catch (_: IOException) {
                    sourceStatus = "暂时读不到预览文件：请检查文件是非空的 UTF-8 文本（最大 16 KB）"
                } catch (_: SecurityException) {
                    sourceStatus = "读文件授权已失效，请重新选择"
                    break
                }
                delay(700L)
            }
        }
    }

    private fun applySource(next: String) {
        if (source != next) {
            source = next
            revision++
        }
    }
}
