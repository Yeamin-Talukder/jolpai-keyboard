import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// Builds for Android (the JVM) and for the desktop apps (Kotlin/Native). The sources stay in
// src/main and src/test, so the paths in the README, docs and tools still hold.
plugins {
    alias(libs.plugins.kotlin.multiplatform)
}

kotlin {
    jvm { compilerOptions { jvmTarget.set(JvmTarget.JVM_17) } }
    macosArm64()
    macosX64()
    mingwX64()
    linuxX64()
    linuxArm64()

    sourceSets {
        commonMain {
            kotlin.srcDir("src/main/kotlin")
            dependencies {
                api(project(":bangla-engine"))
                implementation(libs.kotlinx.serialization.json)
            }
        }
        jvmMain { resources.srcDir("src/main/resources") }
        jvmTest {
            kotlin.srcDir("src/test/kotlin")
            resources.srcDir("src/test/resources")
            dependencies {
                implementation(libs.junit)
                // Emoji keywords for the emoji prediction tests only.
                implementation(project(":emoji-engine"))
            }
        }
    }
}

// CI runs `./gradlew test`; on a multiplatform module the JVM tests are `jvmTest`.
if (tasks.findByName("test") == null) tasks.register("test") { dependsOn("jvmTest") }
