import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.plugin.mpp.NativeBuildType
import org.jetbrains.kotlin.gradle.tasks.FatFrameworkTask

// The engine of the desktop keyboards: the Android keyboard's Bangla engines behind a small API,
// built as JolpaiKit.framework for the Swift app in desktop/macos and as JolpaiEngine.dll for the
// C++ app in desktop/windows and libJolpaiEngine.so for desktop/linux (Gradle tasks
// linkReleaseSharedMingwX64, linkReleaseSharedLinuxX64 and linkReleaseSharedLinuxArm64, which work
// on any computer).
// The JVM target is only for the tests, which run on the same code.
plugins {
    alias(libs.plugins.kotlin.multiplatform)
}

kotlin {
    jvm { compilerOptions { jvmTarget.set(JvmTarget.JVM_17) } }
    listOf(macosArm64(), macosX64()).forEach { target ->
        target.binaries.framework {
            baseName = "JolpaiKit"
            isStatic = true
        }
    }
    mingwX64 { binaries.sharedLib { baseName = "JolpaiEngine" } }
    listOf(linuxX64(), linuxArm64()).forEach { target ->
        target.binaries.sharedLib {
            baseName = "JolpaiEngine"
            // Only the libraries it uses: Fedora has no libcrypt.so.1, which Kotlin/Native links by default.
            linkerOpts("--as-needed", "-soname", "libJolpaiEngine.so")
        }
    }

    sourceSets {
        // The C functions of the engine library, the same on Windows and Linux.
        mingwMain { kotlin.srcDir("src/cApiMain/kotlin") }
        linuxMain { kotlin.srcDir("src/cApiMain/kotlin") }
        commonMain.dependencies {
            api(project(":suggestion-engine"))
        }
        jvmTest.dependencies { implementation(libs.junit) }
    }
}

// One framework for Apple silicon and Intel Macs: build/fat-framework/release/JolpaiKit.framework
tasks.register<FatFrameworkTask>("macosFatFramework") {
    group = "build"
    description = "Builds JolpaiKit.framework for both Apple silicon and Intel Macs."
    baseName = "JolpaiKit"
    destinationDirProperty.set(layout.buildDirectory.dir("fat-framework/release"))
    from(
        kotlin.macosArm64().binaries.getFramework(NativeBuildType.RELEASE),
        kotlin.macosX64().binaries.getFramework(NativeBuildType.RELEASE),
    )
}

// CI runs `./gradlew test`; on a multiplatform module the JVM tests are `jvmTest`.
if (tasks.findByName("test") == null) tasks.register("test") { dependsOn("jvmTest") }
