import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// The few things the shared engines need from each platform: reading their bundled data files,
// thread locks and the clock. Android (the JVM) and the desktop apps (Kotlin/Native) each
// implement them; everything else in the engines is plain Kotlin.
plugins {
    alias(libs.plugins.kotlin.multiplatform)
}

kotlin {
    // EngineLock is an expect/actual class (still marked Beta in Kotlin).
    compilerOptions { freeCompilerArgs.add("-Xexpect-actual-classes") }
    jvm { compilerOptions { jvmTarget.set(JvmTarget.JVM_17) } }
    macosArm64()
    macosX64()
    mingwX64()
    linuxX64()
    linuxArm64()

    sourceSets {
        // macOS and Linux open files the same way.
        appleMain { kotlin.srcDir("src/posixMain/kotlin") }
        linuxMain { kotlin.srcDir("src/posixMain/kotlin") }
        jvmTest.dependencies { implementation(libs.junit) }
    }
}

// CI runs `./gradlew test`; on a multiplatform module the JVM tests are `jvmTest`.
if (tasks.findByName("test") == null) tasks.register("test") { dependsOn("jvmTest") }
