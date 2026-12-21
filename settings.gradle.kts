pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "JolpaiKeyboard"

include(":app-shell")
include(":keyboard-core")
include(":keyboard-ui")
include(":engine-platform")
include(":bangla-engine")
include(":suggestion-engine")
include(":core-data")
include(":clipboard-manager")
include(":emoji-engine")
include(":voice-input")
include(":media")
include(":theme-engine")

// On-device performance tests and Baseline Profile generation (run by hand, see benchmark/README.md).
include(":benchmark")

// The desktop keyboards' engine (the Android engines behind a small API); see desktop/README.md.
include(":desktop-engine")
project(":desktop-engine").projectDir = file("desktop/engine")

// PC-only tool: trains the next-word models (not part of the app).
include(":lm-trainer")
