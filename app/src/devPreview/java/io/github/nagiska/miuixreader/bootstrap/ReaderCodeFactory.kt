package io.github.nagiska.miuixreader.bootstrap

import android.app.Application
import android.content.pm.ApplicationInfo
import android.util.Log
import androidx.core.app.CoreComponentFactory
import dalvik.system.InMemoryDexClassLoader
import java.net.URL
import java.util.Enumeration

/** Own dev package only. Nothing in the recovery process is ever loaded from a patch. */
class ReaderCodeFactory : CoreComponentFactory() {
    override fun instantiateClassLoader(cl: ClassLoader, aInfo: ApplicationInfo): ClassLoader {
        if (aInfo.packageName != CodePatch.PACKAGE || aInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE == 0 ||
            Application.getProcessName() != aInfo.packageName
        ) return cl

        return try {
            val slot = CodeSlot(aInfo)
            val patch = slot.load() ?: return cl
            if (!slot.mayTry(patch.id)) {
                CodeBoot.failure = "补丁未通过上次启动检查，已回退到内置代码。"
                return cl
            }
            slot.begin(patch.id)
            val loader = InMemoryDexClassLoader(patch.dex, InstalledDependencies(cl))
            for (name in listOf("ReaderApplication", "MainActivity", "ReaderActivity", "tts.NarrationService")) {
                check(loader.loadClass("$APP_NAMESPACE$name").classLoader === loader)
            }
            CodeBoot.active = CodeBoot.Session(slot, patch.id, patch.revision.take(7))
            loader
        } catch (error: Exception) {
            builtIn(cl, error)
        } catch (error: LinkageError) {
            builtIn(cl, error)
        }
    }

    private fun builtIn(loader: ClassLoader, error: Throwable): ClassLoader {
        Log.w("ReaderCodeFactory", "Rejected staged code; using installed classes", error)
        CodeBoot.failure = "补丁加载失败，已回退到内置代码。"
        return loader
    }
}

private const val APP_NAMESPACE = "io.github.nagiska.miuixreader."

/** Keep resource IDs, bootstrap, AndroidX, Compose, Readium and Glasmio in the installed loader. */
private class InstalledDependencies(private val base: ClassLoader) : ClassLoader(base.parent) {
    override fun loadClass(name: String, resolve: Boolean): Class<*> {
        if (name.startsWith(APP_NAMESPACE) && !name.startsWith("${APP_NAMESPACE}bootstrap.") &&
            name != "${APP_NAMESPACE}R" && !name.startsWith("${APP_NAMESPACE}R\$") &&
            name != "${APP_NAMESPACE}BuildConfig"
        ) throw ClassNotFoundException(name)
        return base.loadClass(name)
    }

    override fun getResource(name: String): URL? = base.getResource(name)

    override fun getResources(name: String): Enumeration<URL> = base.getResources(name)
}

internal object CodeBoot {
    data class Session(val slot: CodeSlot, val id: String, val revision: String)

    @Volatile var active: Session? = null
    @Volatile var failure: String? = null

    fun confirm() {
        val session = active ?: return
        try {
            session.slot.confirm(session.id)
        } catch (error: Exception) {
            Log.w("ReaderCodeFactory", "Could not confirm a healthy boot", error)
        }
    }
}
