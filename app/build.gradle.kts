import java.util.Properties
import org.gradle.api.DefaultTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.api.tasks.testing.Test
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.kotlinAndroid)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.ksp)
    alias(libs.plugins.room)
}

val localProperties = Properties().apply {
    val localFile = rootProject.file("local.properties")
    if (localFile.exists()) localFile.inputStream().use(::load)
}

fun secret(name: String): String? =
    providers.environmentVariable(name).orNull ?: localProperties.getProperty(name)

val ciStorePath = secret("CI_KEYSTORE_PATH")
val ciStorePassword = secret("CI_KEYSTORE_PASSWORD")
val ciKeyAlias = secret("CI_KEY_ALIAS")
val ciKeyPassword = secret("CI_KEY_PASSWORD")
val ciStoreFile = ciStorePath?.let { file(it) }?.takeIf { it.isFile }
val hasCiSigning = listOf(ciStoreFile, ciStorePassword, ciKeyAlias, ciKeyPassword).all { it != null }
val readerDevPreview = providers.gradleProperty("readerDevPreview").orNull == "true"

abstract class PackageLiveShelfCardSource : DefaultTask() {
    @get:InputFile
    @get:PathSensitive(PathSensitivity.NAME_ONLY)
    abstract val sourceFile: RegularFileProperty

    @get:OutputDirectory
    abstract val outputDirectory: DirectoryProperty

    @TaskAction
    fun copySource() {
        sourceFile.get().asFile.copyTo(
            outputDirectory.file("LiveShelfCard.kt").get().asFile,
            overwrite = true,
        )
    }
}

val liveShelfCardSource = rootProject.layout.projectDirectory.file(
    "app/src/main/kotlin/io/github/nagiska/miuixreader/ui/LiveShelfCard.kt",
)
val packageLiveShelfCardSource = if (readerDevPreview) {
    tasks.register<PackageLiveShelfCardSource>("packageLiveShelfCardSource") {
        sourceFile.set(liveShelfCardSource)
    }
} else {
    null
}

android {
    namespace = "io.github.nagiska.miuixreader"
    compileSdk { version = release(37) { minorApiLevel = 1 } }

    defaultConfig {
        applicationId = "io.github.nagiska.miuixreader"
        minSdk = 33
        targetSdk = 37
        versionCode = 1
        versionName = "0.1.0"
    }

    if (hasCiSigning) {
        signingConfigs {
            create("ci") {
                storeFile = requireNotNull(ciStoreFile)
                storePassword = ciStorePassword
                keyAlias = ciKeyAlias
                keyPassword = ciKeyPassword
                enableV2Signing = true
                enableV3Signing = true
            }
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = if (readerDevPreview) ".preview.glasmio.live.edges" else ".debug"
            versionNameSuffix = if (readerDevPreview) "-dev-preview" else "-debug"
            if (hasCiSigning && !readerDevPreview) signingConfig = signingConfigs.getByName("ci")
        }
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    sourceSets {
        getByName("debug").java.srcDir(
            if (readerDevPreview) "src/devPreview/java" else "src/withoutDevPreview/java",
        )
        getByName("release").java.srcDir("src/withoutDevPreview/java")
        if (readerDevPreview) {
            getByName("debug").res.srcDir("src/devPreview/res")
            getByName("debug").manifest.srcFile("src/devPreview/AndroidManifest.xml")
        }
    }

    buildFeatures {
        compose = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
        isCoreLibraryDesugaringEnabled = true
    }

    packaging {
        resources {
            excludes += setOf(
                "META-INF/AL2.0",
                "META-INF/LGPL2.1",
                "META-INF/DEPENDENCIES",
                "META-INF/LICENSE.md",
                "META-INF/NOTICE.md",
            )
        }
    }

    lint {
        abortOnError = true
        checkReleaseBuilds = false
    }
}

room {
    schemaDirectory("$projectDir/schemas")
}

if (readerDevPreview) {
    android.sourceSets.getByName("testDebug").java.srcDir("src/testDevPreview/java")
    androidComponents {
        onVariants(selector().withBuildType("debug")) { variant ->
            checkNotNull(variant.sources.assets).addGeneratedSourceDirectory(
                checkNotNull(packageLiveShelfCardSource),
                PackageLiveShelfCardSource::outputDirectory,
            )
        }
    }
    tasks.withType<Test>().configureEach {
        if (name.contains("testDebug", ignoreCase = true)) {
            inputs.file(liveShelfCardSource).withPathSensitivity(PathSensitivity.NAME_ONLY)
            systemProperty("readerDevPreview.shelfSource", liveShelfCardSource.asFile.absolutePath)
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_17
    }
}

dependencies {
    coreLibraryDesugaring(libs.desugar.jdk)

    implementation(libs.androidx.activity)
    implementation(libs.androidx.core)
    implementation(libs.androidx.datastore)
    implementation(libs.androidx.fragment)
    implementation(libs.bundles.androidx.lifecycle)
    implementation(libs.bundles.room)
    ksp(libs.androidx.room.compiler)

    implementation(libs.kotlinx.coroutines)

    implementation(libs.bundles.miuix)
    implementation(libs.glasmio.scaffold)
    implementation(libs.glasmio.ui)
    implementation(libs.bundles.readium)
    implementation(libs.coil.compose)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    if (readerDevPreview) {
        debugImplementation("io.github.fast-compose:fast-compose:0.3.0")
    }
}
