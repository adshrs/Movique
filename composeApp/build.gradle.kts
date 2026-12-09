import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.io.FileInputStream
import java.util.Properties

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidKotlinMultiplatformLibrary)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.room)
    id("com.github.gmazzo.buildconfig") version "6.1.2"
}

kotlin {
    android {
        namespace = "org.example.movique.composeapp"
        compileSdk = libs.versions.android.compileSdk.get().toInt()
        minSdk = libs.versions.android.minSdk.get().toInt()
        // Compose Multiplatform resources (composeResources) need Android resources enabled.
        androidResources { enable = true }
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_11)
        }
    }
    
    listOf(
        iosArm64(),
        iosSimulatorArm64()
    ).forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = "ComposeApp"
            isStatic = true
            binaryOption("bundleId", "org.example.movique")
        }
    }
    
    sourceSets {
        androidMain.dependencies {
            implementation(libs.androidx.activity.compose)

            implementation(libs.koin.android)
            implementation(libs.koin.androidx.compose)
            implementation(libs.compose.ui.tooling.preview)

            implementation(libs.ktor.client.okhttp)

        }
        commonMain.dependencies {
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.material3)
            implementation(libs.compose.ui)
            implementation(libs.compose.components.resources)
            implementation(libs.compose.ui.tooling.preview)
            implementation(libs.androidx.lifecycle.viewmodelCompose)
            implementation(libs.androidx.lifecycle.runtimeCompose)
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.datetime)

            implementation(libs.navigation.compose)
            implementation(libs.navigationevent.compose) // used directly by the quick-actions back handler
            implementation(libs.kotlinx.serialization.json)
            api(libs.compose.material.icons.extended)

            implementation(libs.multiplatform.settings.no.arg)
            implementation(libs.multiplatform.settings.coroutines)

            api(libs.koin.core)
            implementation(libs.koin.compose)
            implementation(libs.koin.compose.viewmodel)
            implementation(libs.lifecycle.viewmodel)

            implementation(libs.bundles.ktor)

            implementation(libs.coil.compose.core)
            implementation(libs.coil.mp)
            implementation(libs.coil.network.ktor)
            implementation(libs.coil.compose)

            implementation(libs.chaintech.compose.multiplatform.media.player)

            implementation(libs.room.runtime)
            implementation(libs.sqlite.bundled)
        }
        nativeMain.dependencies {
            implementation(libs.ktor.client.darwin)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
        }
    }
}

// Room: exported schema JSON is committed so future migrations (e.g. adding cloud sync) can be verified.
room3 {
    schemaDirectory("$projectDir/schemas")
}

dependencies {
    // Room's code generator, run once per platform target.
    listOf("kspAndroid", "kspIosArm64", "kspIosSimulatorArm64").forEach { add(it, libs.room.compiler) }
}

buildConfig {
    packageName("org.example.movique")
    val localProps = Properties()
    val localPropertiesFile = rootProject.file("local.properties")
    if (localPropertiesFile.exists()) {
        localProps.load(FileInputStream(localPropertiesFile))
    }

    val tmdbApiKey = localProps.getProperty("tmdbApiKey")?.takeIf { it.isNotBlank() }
        ?: System.getenv("TMDB_API_KEY")?.takeIf { it.isNotBlank() }
        ?: throw GradleException("TMDB API key missing: add tmdbApiKey=<key> to local.properties or set the TMDB_API_KEY environment variable.")
    buildConfigField("String", "TMDB_API_KEY", "\"$tmdbApiKey\"")
}
