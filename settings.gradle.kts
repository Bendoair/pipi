pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    // PREFER_PROJECT lets the Kotlin/Wasm plugin register Node/Yarn/Binaryen Ivy repos.
    repositoriesMode.set(RepositoriesMode.PREFER_PROJECT)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "pipi"

include(":shared")
project(":shared").projectDir = file("packages/shared")

include(":dashboard-api")
project(":dashboard-api").projectDir = file("packages/dashboard-api")

include(":server")
project(":server").projectDir = file("apps/server")

include(":dashboard")
project(":dashboard").projectDir = file("apps/dashboard")

include(":android")
project(":android").projectDir = file("apps/android")
