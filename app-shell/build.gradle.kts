import java.util.Properties
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

/**
 * Release signing: create `keystore.properties` in the project root (it is git-ignored) with
 * storeFile=…, storePassword=…, keyAlias=…, keyPassword=… . Without it, release builds are unsigned.
 */
val keystoreFile = rootProject.file("keystore.properties")
val keystore = Properties().apply { if (keystoreFile.exists()) keystoreFile.inputStream().use { load(it) } }

/** Building the F-Droid version (`:app-shell:assembleFdroidRelease`). */
val fdroidBuild = gradle.startParameter.taskNames.any { it.contains("fdroid", ignoreCase = true) }

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

android {
    namespace = "com.yeamin.jolpai"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.yeamin.jolpai"
        minSdk = 26
        targetSdk = 37
        versionCode = 32
        versionName = "0.18.0"
    }

    // "full" (GitHub) has everything. "fdroid" leaves out what F-Droid doesn't allow: Google's ML
    // Kit (offline translation, Gemini Nano proofreading) and the in-app updater. See docs/F-DROID.md.
    flavorDimensions += "store"
    productFlavors {
        create("full") {
            dimension = "store"
            isDefault = true
            proguardFile("proguard-mlkit.pro")
        }
        create("fdroid") { dimension = "store" }
    }

    signingConfigs {
        if (keystoreFile.exists()) {
            create("release") {
                storeFile = rootProject.file(keystore.getProperty("storeFile"))
                storePassword = keystore.getProperty("storePassword")
                keyAlias = keystore.getProperty("keyAlias")
                keyPassword = keystore.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        // ./gradlew :app-shell:assembleFullDebug -PsideBySide installs next to the real Jolpai (own app
        // id and name), for trying changes on a phone that already has the store-signed app.
        debug {
            if (project.hasProperty("sideBySide")) {
                applicationIdSuffix = ".dev"
                versionNameSuffix = "-dev"
                resValue("string", "app_name", "Jolpai Dev")
            }
        }
        release {
            // -PsideBySide: the optimised build next to the real app too, to judge real-world speed.
            if (project.hasProperty("sideBySide")) {
                applicationIdSuffix = ".dev"
                versionNameSuffix = "-dev"
                resValue("string", "app_name", "Jolpai Dev")
            }
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            // Day to day, release builds are signed with this PC's debug key so they update the
            // test phone's install in place and keep its data. Builds for publishing use the
            // store key only when asked: ./gradlew :app-shell:assembleFullRelease -PstoreKey
            // (needs keystore.properties). Android refuses an update signed with a different
            // key, so never install a store-signed APK over a debug-signed one without a backup.
            val useStoreKey = keystoreFile.exists() && project.hasProperty("storeKey")
            signingConfig = when {
                useStoreKey -> signingConfigs.getByName("release")
                fdroidBuild -> null // F-Droid signs it
                else -> signingConfigs.getByName("debug")
            }
        }
        // Jolpai Dev: ./gradlew :app-shell:assembleFullDev. The release build under its own app id and
        // name, plus an on-phone performance recorder and dashboard (src/dev). Installs beside the
        // real Jolpai. Not published: it records timings, memory and crashes on the tester's phone.
        create("dev") {
            initWith(getByName("release"))
            applicationIdSuffix = ".dev"
            versionNameSuffix = "-dev"
            resValue("string", "app_name", "Jolpai Dev")
            resValue("string", "ime_name", "Jolpai Dev") // its name in Android's keyboard list
            isProfileable = true
            proguardFile("proguard-dev.pro")
            matchingFallbacks += "release"
        }
        // For the on-device performance tests in :benchmark (never published). Same code, shrinking
        // and signing as release, so the numbers are what users get and the APK installs over the
        // phone's app without losing its data; profileable lets Perfetto read its trace sections.
        create("benchmarkRelease") {
            initWith(getByName("release"))
            isProfileable = true
            matchingFallbacks += "release"
        }
        // Same as release without R8, so the generated Baseline Profile keeps real class names
        // (R8 rewrites the profile for the shrunk release build).
        create("nonMinifiedRelease") {
            initWith(getByName("release"))
            isMinifyEnabled = false
            isShrinkResources = false
            isProfileable = true
            matchingFallbacks += "release"
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
        resValues = true // the side-by-side build's app name
    }

    // F-Droid refuses APKs with Google's encrypted list of libraries in the signing block.
    dependenciesInfo { includeInApk = false }

    // Store the native libraries compressed in the APK: translation's engine goes from 15.6 to about
    // 6 MB in the file you download. The phone unpacks them at install (a little more storage
    // afterwards, nothing slower while typing).
    packaging {
        jniLibs { useLegacyPackaging = true }
    }

    // One APK per processor type: offline translation's native library is ~16 MB per type, so a
    // single APK for all four was 74 MB. Phones (arm64) install app-shell-full-arm64-v8a-release.apk.
    // A Play App Bundle splits by processor on its own.
    // The F-Droid build has no translation library, so it is one small APK for every phone.
    splits {
        abi {
            isEnable = !fdroidBuild
            reset()
            include("arm64-v8a", "armeabi-v7a", "x86_64", "x86")
            isUniversalApk = false
        }
    }
}

kotlin {
    compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
}

// The tester and benchmark builds are only made from the full version.
androidComponents {
    beforeVariants(selector().withFlavor("store" to "fdroid")) {
        it.enable = it.buildType == "debug" || it.buildType == "release"
    }
}

// A test checks that "What's new" has an entry for this version. Passed in as a property, so a
// version bump alone makes the tests run again instead of coming from Gradle's cache.
tasks.withType<Test>().configureEach {
    systemProperty("jolpai.versionName", android.defaultConfig.versionName.orEmpty())
}

dependencies {
    implementation(project(":keyboard-core"))
    implementation(project(":keyboard-ui"))
    implementation(project(":core-data"))
    implementation(project(":clipboard-manager"))
    implementation(project(":voice-input"))
    implementation(project(":media"))
    implementation(libs.kotlinx.serialization.json)
    testImplementation(libs.junit)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.material3)
    implementation(libs.compose.ui.tooling.preview)
    debugImplementation(libs.compose.ui.tooling)
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    // Installs the bundled Baseline Profile (src/main/baselineProfiles) on first launch when the
    // APK didn't come from Play, so hot code is compiled ahead of time for sideloads too.
    implementation(libs.androidx.profileinstaller)
}
