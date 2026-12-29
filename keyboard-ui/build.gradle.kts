import java.util.Properties
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

/**
 * The built-in GIF service's key (KLIPY, https://partner.klipy.com). Never in the repository: it comes
 * from `klipy.apiKey=` in the git-ignored local.properties, or `-PklipyApiKey=`, or the
 * KLIPY_API_KEY environment variable (the release workflow's secret). Without it, GIF search
 * offers only the user's own GIPHY key.
 */
val klipyApiKey: String = providers.gradleProperty("klipyApiKey").orNull
    ?: providers.environmentVariable("KLIPY_API_KEY").orNull
    ?: rootProject.file("local.properties").takeIf { it.exists() }?.let { f ->
        Properties().apply { f.inputStream().use { load(it) } }.getProperty("klipy.apiKey")
    }
    ?: ""

android {
    namespace = "com.yeamin.jolpai.ui"
    compileSdk = 37
    defaultConfig {
        minSdk = 26
        buildConfigField("String", "KLIPY_API_KEY", "\"${klipyApiKey.trim()}\"")
    }
    // "full" (GitHub) has everything. "fdroid" leaves out what F-Droid doesn't allow: Google's ML
    // Kit (offline translation, Gemini Nano proofreading) and the in-app updater. See docs/F-DROID.md.
    flavorDimensions += "store"
    productFlavors {
        create("full") {
            dimension = "store"
            isDefault = true
        }
        create("fdroid") {
            dimension = "store"
            // Never a built-in GIF key, even if this computer has one: GIFs need the user's own.
            buildConfigField("String", "KLIPY_API_KEY", "\"\"")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

kotlin {
    compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
}

dependencies {
    implementation(project(":keyboard-core"))
    implementation(project(":clipboard-manager"))
    implementation(project(":emoji-engine"))
    implementation(project(":voice-input"))
    implementation(project(":media"))
    implementation(project(":theme-engine"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.savedstate)
    implementation(libs.androidx.customview)
    // The look of a password manager's suggestions in the bar above the keys.
    implementation(libs.androidx.autofill)
    // Offline English/Bangla translation (on-device; the Bangla pack is downloaded on request).
    "fullImplementation"(libs.mlkit.translate)
    // Deeper English proofreading with Gemini Nano on phones that have it (AICore); beta.
    "fullImplementation"(libs.mlkit.genai.proofreading)
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.material3)
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
}
