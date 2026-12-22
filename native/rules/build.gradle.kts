import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    kotlin("jvm") version "2.1.21"
}

group = "app.sherdil"
version = "0.1.0"

dependencies {
    testImplementation(kotlin("test"))
    testImplementation("com.google.code.gson:gson:2.11.0")
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_17
        allWarningsAsErrors = true
    }
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

tasks.test {
    useJUnitPlatform()
    systemProperty("repo", rootDir.resolve("../..").canonicalPath)
    inputs.dir("../../design2").withPathSensitivity(PathSensitivity.RELATIVE)
    inputs.file("../../docs/v2/ORDER.md").withPathSensitivity(PathSensitivity.RELATIVE)
    testLogging.events("passed", "failed", "skipped")
}
