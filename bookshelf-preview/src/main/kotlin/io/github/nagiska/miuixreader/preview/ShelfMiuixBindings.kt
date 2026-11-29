package io.github.nagiska.miuixreader.preview

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ma7moud3ly.fast.compose.interpreter.BindingPack
import ma7moud3ly.fast.compose.interpreter.Registry
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** Only these native Miuix controls are exposed to the scripted shelf. They don't access app data. */
internal object ShelfMiuixBindings : BindingPack {
    override fun install(registry: Registry) = with(registry) {
        // Imports are ignored in single-source previews; match the canonical file's aliases.
        composable("BookshelfMessage(text, color)") { args ->
            Text(text = args.string("text"), color = args.color("color"))
        }
        composable("BookshelfButton(text, onClick)") { args ->
            TextButton(text = args.string("text"), onClick = args.action("onClick"))
        }
        composable("ShelfField(value, hint, onValueChange)") { args ->
            TextField(
                value = args.string("value"),
                onValueChange = args.action1("onValueChange"),
                label = args.string("hint"),
                useLabelAsPlaceholder = true,
                singleLine = true,
                cornerRadius = CardDefaults.CornerRadius,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        composable("ShelfAction(text, onClick)") { args ->
            TextButton(text = args.string("text"), onClick = args.action("onClick"))
        }
        composable("ShelfStatus(text)") { args ->
            Text(text = args.string("text"), color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
        }
        composable("ShelfBook(title, author)") { args ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(text = args.string("title"), style = MiuixTheme.textStyles.body1)
                    Text(text = args.string("author"), style = MiuixTheme.textStyles.body2)
                }
            }
        }
    }
}
