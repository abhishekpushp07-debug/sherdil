import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinJvmProjectExtension

plugins {
    kotlin("jvm") version "2.1.21" apply false
}

subprojects {
    group = "app.sherdil.ai"
    version = "0.1.0"
    apply(plugin = "org.jetbrains.kotlin.jvm")

    dependencies {
        "api"("app.sherdil:rules:0.1.0")
        "testImplementation"(kotlin("test"))
        // Every phase proves with assertNoCheating that its enemies do not know where a hidden soldier is.
        if (name != "n021") "testImplementation"(testFixtures(project(":n021")))
        "testImplementation"("com.google.code.gson:gson:2.11.0")
    }

    extensions.configure<KotlinJvmProjectExtension> {
        compilerOptions {
            jvmTarget = JvmTarget.JVM_17
            allWarningsAsErrors = true
        }
    }

    extensions.configure<JavaPluginExtension> {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    tasks.withType<Test> {
        useJUnitPlatform()
        testLogging.events("passed", "failed", "skipped")
        systemProperty("repo", rootDir.resolve("../..").canonicalPath)
    }
}
