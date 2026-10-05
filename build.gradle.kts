plugins {
    id("dev.nx.gradle.project-graph") version("0.1.25")
    id("com.android.application") version("9.1.1") apply false
    id("org.jetbrains.kotlin.plugin.compose") version("2.2.10") apply false
    kotlin("jvm") version("2.2.10") apply false
    kotlin("plugin.serialization") version("2.2.10") apply false
    id("io.ktor.plugin") version("3.0.3") apply false
}

allprojects {
    apply {
        plugin("dev.nx.gradle.project-graph")
    }
}
