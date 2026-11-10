plugins {
    kotlin("jvm")
    kotlin("plugin.serialization")
    application
}

group = "pipi"
version = "0.1.0"

application {
    mainClass.set("pipi.server.ApplicationKt")
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(17))
    }
}

kotlin {
    jvmToolchain(17)
}

dependencies {
    val ktor = platform("io.ktor:ktor-bom:3.0.3")
    implementation(ktor)
    testImplementation(ktor)

    implementation(project(":shared"))
    implementation(project(":dashboard-api"))
    implementation("io.ktor:ktor-server-core")
    implementation("io.ktor:ktor-server-cio")
    implementation("io.ktor:ktor-server-content-negotiation")
    implementation("io.ktor:ktor-serialization-kotlinx-json")
    implementation("ch.qos.logback:logback-classic:1.5.12")

    testImplementation(kotlin("test"))
    testImplementation("io.ktor:ktor-server-test-host")
}

val dashboardDist = project(":dashboard").layout.buildDirectory.dir("dist/wasmJs/productionExecutable")

val copyDashboard by tasks.registering(Copy::class) {
    dependsOn(":dashboard:wasmJsBrowserDistribution")
    from(dashboardDist)
    into(layout.buildDirectory.dir("generated/dashboardResources/dashboard"))
}

sourceSets {
    main {
        resources.srcDir(layout.buildDirectory.dir("generated/dashboardResources"))
    }
}

tasks.named("processResources") {
    dependsOn(copyDashboard)
}

tasks.named("run") {
    dependsOn(copyDashboard)
}

tasks.test {
    useJUnitPlatform()
    dependsOn(copyDashboard)
}
