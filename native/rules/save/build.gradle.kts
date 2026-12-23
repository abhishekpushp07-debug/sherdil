import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    kotlin("jvm") version "2.1.21"
    `java-library`
    // Other modules run the state guard from here on the state they add to the world.
    `java-test-fixtures`
}

group = "app.sherdil"
version = "0.1.0"

dependencies {
    api("app.sherdil:rules:0.1.0")
    testFixturesApi(kotlin("test"))
    testFixturesImplementation(kotlin("reflect"))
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
    testLogging.events("passed", "failed", "skipped")
}

tasks.register<JavaExec>("freeze") {
    description = "Writes the frozen records again. N034.30 removes this."
    classpath = sourceSets.test.get().runtimeClasspath
    mainClass = "app.sherdil.save.FreezeKt"
    args(layout.projectDirectory.dir("src/test/resources"))
}
