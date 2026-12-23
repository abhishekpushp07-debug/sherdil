import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    kotlin("jvm") version "2.1.21"
}

group = "app.sherdil"
version = "0.1.0"

dependencies {
    implementation("app.sherdil:rules:0.1.0")
    implementation("app.sherdil:actors:0.1.0")
    implementation("app.sherdil.actors:cues:0.1.0")
    implementation("app.sherdil.ai:n027:0.1.0")
    implementation("app.sherdil.firstnight:n039:0.1.0")
    testImplementation(kotlin("test"))
}

// The other builds do not publish their developer tools, so this one compiles the same files.
kotlin.sourceSets.main {
    kotlin.srcDirs("../actors/src/tools/kotlin", "../ai/n026/src/tools/kotlin")
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_17
    }
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

tasks.test {
    useJUnitPlatform()
    testLogging.events("passed", "failed", "skipped")
    systemProperty("java.awt.headless", "true")
    maxHeapSize = "2g"
}

tasks.register<JavaExec>("film") {
    group = "sherdil"
    description = "Films a scene: --args=\"breaking close 0 12 /some/folder\""
    classpath = sourceSets.main.get().runtimeClasspath
    mainClass = "app.sherdil.watch.FilmKt"
    systemProperty("java.awt.headless", "true")
    maxHeapSize = "4g"
}
