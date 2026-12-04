package io.github.nagiska.miuixreader.ui

import android.content.Intent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import io.github.nagiska.miuixreader.bootstrap.CodeBoot
import io.github.nagiska.miuixreader.bootstrap.CodeUpdateActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton

@Composable
internal fun ReaderCodeUpdateEntry() {
    val context = LocalContext.current
    ReaderGlassCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text(CodeBoot.active?.let { "已加载应用代码补丁 ${it.revision}" }
                ?: CodeBoot.failure ?: "应用代码：内置版本")
            TextButton(text = "应用代码热更", onClick = {
                context.startActivity(Intent(context, CodeUpdateActivity::class.java))
            })
        }
    }
}

@Composable
internal fun ReaderCodeBootCheckpoint() {
    val active = CodeBoot.active
    LaunchedEffect(active) {
        if (active != null) {
            withFrameNanos { }
            delay(1500)
            withContext(Dispatchers.IO) { CodeBoot.confirm() }
        }
    }
}
