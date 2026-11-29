import org.gradle.api.tasks.PathSensitivity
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
        applicationId = "io.github.nagiska.miuixreader.preview"
        minSdk = 33
        targetSdk = 37
        versionCode = 1
        versionName = "0.1.0"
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

androidComponents {
    beforeVariants(selector().withBuildType("release")) { variant ->
        variant.enable = false
    }
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_17
    }
}

// The test must evaluate the exact Kotlin snippets shipped in the APK.
val previewFixtures = layout.projectDirectory.dir("src/main/assets")
tasks.withType<Test>().configureEach {
    inputs.dir(previewFixtures).withPathSensitivity(PathSensitivity.RELATIVE)
    systemProperty("bookshelfPreview.fixturesDir", previewFixtures.asFile.absolutePath)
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
