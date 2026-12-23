import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    kotlin("jvm") version "2.1.21"
}

group = "app.sherdil"
version = "0.1.0"

/** The sculptor, the picture maker and the baker. They run on a developer's machine and never ship. */
val tools by sourceSets.creating {
    compileClasspath += sourceSets.main.get().output
    runtimeClasspath += sourceSets.main.get().output
}
configurations[tools.implementationConfigurationName].extendsFrom(configurations.implementation.get(), configurations.api.get())

dependencies {
    api("app.sherdil:rules:0.1.0")
    testImplementation(tools.output)
    testImplementation(kotlin("test"))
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
    // One machine for all classes, so each mesh is sculpted once, with room for the raw clay of several at a time.
    maxHeapSize = "1500m"
    testLogging.events("passed", "failed", "skipped")
    systemProperty("repo", rootDir.resolve("../..").canonicalPath)
}

fun toolTask(name: String, about: String, main: String) = tasks.register<JavaExec>(name) {
    group = "sherdil"
    description = about
    classpath = tools.runtimeClasspath
    mainClass = "app.sherdil.actors.$main"
    systemProperty("java.awt.headless", "true")
    maxHeapSize = "2g"
}

toolTask("look", "Draws the soldier: --args=\"body turn\"", "rig.tools.LookKt")
toolTask("lookHold", "Draws the weapon holds", "hold.tools.HoldLookKt")
toolTask("lookFloor", "Draws him going down, crawling, rising and rolling", "walk.tools.FloorLookKt")
toolTask("lookFoe", "Draws the motions of a foe: --args=\"today ends\"", "foe.tools.FoeLookKt")
