package io.github.nagiska.miuixreader.bootstrap

import android.app.AlertDialog
import android.os.Bundle
import android.os.Process
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.lifecycleScope
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Installed management UI, independent of the app code provided by a patch. */
open class CodeUpdateActivity : ComponentActivity() {
    protected open val recoveryOnly = false
    private lateinit var status: TextView
    private lateinit var apply: Button
    private lateinit var choose: Button
    private lateinit var clear: Button
    private var busy = false

    private val picker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri?.scheme == "content") changeSlot {
            val revision = contentResolver.openInputStream(uri)?.use(CodeSlot(applicationInfo)::stage)
                ?: throw IOException("Cannot open selected file")
            "补丁 $revision 的签名和宿主校验通过。重新打开后生效。"
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (packageName != CodePatch.PACKAGE) {
            finish()
            return
        }
        title = if (recoveryOnly) "MiuixReader 补丁恢复" else "MiuixReader 代码热更"
        val padding = (24 * resources.displayMetrics.density).toInt()
        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(padding, padding, padding, padding)
        }
        setContentView(ScrollView(this).apply { addView(column) })
        column.addView(TextView(this).apply {
            text = title
            textSize = 24f
        })
        status = TextView(this).apply {
            setPadding(0, padding / 2, 0, padding / 2)
            text = when {
                recoveryOnly -> "恢复入口不会运行补丁。只清除补丁，不清除书籍、设置或进度。"
                CodeBoot.active != null -> "当前代码：${CodeBoot.active?.revision}"
                else -> CodeBoot.failure ?: "当前使用宿主内置代码。只打开由本机为这个开发包签发的补丁。"
            }
        }
        column.addView(status)
        choose = button(column, "选择签名补丁") { picker.launch(arrayOf("*/*")) }
        apply = button(column, "退出应用，重新打开后生效") { confirmRestart() }
        clear = button(column, "恢复内置代码") {
            AlertDialog.Builder(this)
                .setMessage("只清除开发补丁，不触碰书库和阅读进度。")
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(android.R.string.ok) { _, _ ->
                    changeSlot {
                        CodeSlot(applicationInfo).clear()
                        if (recoveryOnly) "已清除补丁。如果主应用仍在运行，先退出主应用再打开。"
                        else "已清除补丁，退出并重新打开后使用内置代码。"
                    }
                }
                .show()
        }
        button(column, "返回") { finish() }
        if (recoveryOnly) {
            choose.visibility = View.GONE
            apply.visibility = View.GONE
        }
    }

    private fun button(parent: LinearLayout, label: String, action: () -> Unit): Button = Button(this).also {
        it.text = label
        it.setOnClickListener { action() }
        parent.addView(it)
    }

    private fun changeSlot(operation: () -> String) {
        if (busy) return
        busy = true
        choose.isEnabled = false
        clear.isEnabled = false
        apply.isEnabled = false
        status.text = "正在校验……"
        lifecycleScope.launch {
            try {
                status.text = withContext(Dispatchers.IO) { operation() }
            } catch (error: IllegalArgumentException) {
                status.text = "没有应用补丁：${error.message}"
            } catch (_: IOException) {
                status.text = "没有应用补丁：无法读写所选文件。"
            } catch (_: SecurityException) {
                status.text = "没有应用补丁：文件授权无效。"
            } catch (_: java.security.GeneralSecurityException) {
                status.text = "没有应用补丁：签名校验失败。"
            } finally {
                busy = false
                choose.isEnabled = true
                clear.isEnabled = true
                apply.isEnabled = true
            }
        }
    }

    private fun confirmRestart() {
        AlertDialog.Builder(this)
            .setMessage("请先退出正在阅读的页面。应用会关闭；点原来的图标重新打开，不需要重新安装。")
            .setNegativeButton(android.R.string.cancel, null)
            .setPositiveButton(android.R.string.ok) { _, _ ->
                finishAffinity()
                Process.killProcess(Process.myPid())
            }
            .show()
    }
}

/** The second launcher icon is an independent process and can clear a broken patch. */
class CodeRecoveryActivity : CodeUpdateActivity() {
    override val recoveryOnly = true
}
