import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinJvmProjectExtension

plugins {
    kotlin("jvm") version "2.1.21" apply false
}

subprojects {
    group = "app.sherdil.firstnight"
    version = "0.1.0"
    apply(plugin = "org.jetbrains.kotlin.jvm")

    dependencies {
        "api"("app.sherdil:rules:0.1.0")
        "testImplementation"(kotlin("test"))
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

    dependencies {
        "api"("app.sherdil.ai:n027:0.1.0")
    }
}
