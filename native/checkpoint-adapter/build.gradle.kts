import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    kotlin("jvm") version "2.1.21"
    `java-library`
}

group = "app.sherdil"
version = "0.1.0"

dependencies {
    api("app.sherdil:save:0.1.0")
    testImplementation(kotlin("test"))
    testImplementation(testFixtures("app.sherdil:save:0.1.0"))
    testImplementation("app.sherdil.firstnight:n039:0.1.0")
    testImplementation("app.sherdil.firstnight:n044:0.1.0")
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
    testLogging.events("passed", "failed", "skipped")
}
