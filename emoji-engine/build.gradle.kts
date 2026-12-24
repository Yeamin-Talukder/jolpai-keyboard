import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// Builds for Android (the JVM) and for the desktop apps (Kotlin/Native); sources stay in src/main.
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
            dependencies { api(project(":engine-platform")) }
        }
        jvmMain { resources.srcDir("src/main/resources") }
        jvmTest {
            kotlin.srcDir("src/test/kotlin")
            dependencies { implementation(libs.junit) }
        }
    }
}

// CI runs `./gradlew test`; on a multiplatform module the JVM tests are `jvmTest`.
if (tasks.findByName("test") == null) tasks.register("test") { dependsOn("jvmTest") }
