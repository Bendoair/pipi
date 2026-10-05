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

rootProject.name = "pipi"

include(":shared")
project(":shared").projectDir = file("packages/shared")

include(":server")
project(":server").projectDir = file("apps/server")

include(":android")
project(":android").projectDir = file("apps/android")
