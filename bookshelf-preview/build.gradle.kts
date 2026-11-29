import org.gradle.api.DefaultTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.api.tasks.testing.Test
import org.gradle.api.tasks.testing.logging.TestExceptionFormat
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.kotlinAndroid)
    alias(libs.plugins.composeCompiler)
}

android {
    namespace = "io.github.nagiska.miuixreader.preview"
    compileSdk = 37

    defaultConfig {
        // A separate install also avoids debug signing conflicts with the first pilot.
        applicationId = "io.github.nagiska.miuixreader.preview.shared"
        minSdk = 33
        targetSdk = 37
        versionCode = 2
        versionName = "0.2.0"
    }

    buildFeatures {
        compose = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    lint {
        abortOnError = true
        checkReleaseBuilds = false
    }
}

abstract class PackageBookshelfSource : DefaultTask() {
    @get:InputFile
    @get:PathSensitive(PathSensitivity.NAME_ONLY)
    abstract val sourceFile: RegularFileProperty

    @get:OutputDirectory
    abstract val outputDirectory: DirectoryProperty

    @TaskAction
    fun copySource() {
        sourceFile.get().asFile.copyTo(outputDirectory.file("BookshelfSearch.kt").get().asFile, overwrite = true)
    }
}

val readerSearchSource = rootProject.layout.projectDirectory.file(
    "app/src/main/kotlin/io/github/nagiska/miuixreader/ui/BookshelfSearch.kt",
)
val packageBookshelfSource = tasks.register<PackageBookshelfSource>("packageBookshelfSearchSource") {
    sourceFile.set(readerSearchSource)
}

androidComponents {
    beforeVariants(selector().withBuildType("release")) { variant ->
        variant.enable = false
    }
    onVariants(selector().withBuildType("debug")) { variant ->
        checkNotNull(variant.sources.assets).addGeneratedSourceDirectory(
            packageBookshelfSource,
            PackageBookshelfSource::outputDirectory,
        )
    }
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_17
    }
}

// Test the exact reader source and fake driver that the preview APK combines.
val previewDriver = layout.projectDirectory.file("src/main/assets/ShelfSearch.kt")
tasks.withType<Test>().configureEach {
    inputs.files(readerSearchSource, previewDriver).withPathSensitivity(PathSensitivity.NAME_ONLY)
    systemProperty("bookshelfPreview.readerSearchSource", readerSearchSource.asFile.absolutePath)
    systemProperty("bookshelfPreview.driver", previewDriver.asFile.absolutePath)
    testLogging.exceptionFormat = TestExceptionFormat.FULL
}

dependencies {
    implementation(libs.androidx.activity)
    implementation(libs.bundles.androidx.lifecycle)
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:${libs.versions.lifecycle.get()}")
    implementation(libs.kotlinx.coroutines)
    implementation(libs.bundles.miuix)

    implementation("io.github.fast-compose:fast-compose:0.3.0")

    testImplementation(libs.junit)
}
