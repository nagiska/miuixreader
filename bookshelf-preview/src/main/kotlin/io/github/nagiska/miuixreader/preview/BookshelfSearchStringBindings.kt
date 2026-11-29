package io.github.nagiska.miuixreader.preview

import ma7moud3ly.fast.compose.interpreter.BindingPack
import ma7moud3ly.fast.compose.interpreter.Registry

/** Fast Compose's built-in String.contains ignores ignoreCase. Bind only the two-argument String overload. */
internal object BookshelfSearchStringBindings : BindingPack {
    override fun install(registry: Registry) = with(registry) {
        member<String>("contains(other: String, ignoreCase: Boolean)") { text, args ->
            text.contains(args.string("other"), ignoreCase = args.boolean("ignoreCase", default = false))
        }
    }
}
