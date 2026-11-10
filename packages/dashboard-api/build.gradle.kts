plugins {
    kotlin("multiplatform")
    kotlin("plugin.serialization")
}

group = "pipi"
version = "0.1.0"

kotlin {
    jvmToolchain(17)

    jvm()

    @OptIn(org.jetbrains.kotlin.gradle.ExperimentalWasmDsl::class)
    wasmJs {
        browser()
    }

    sourceSets {
        commonMain.dependencies {
            implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.9.0")
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
    }
}
