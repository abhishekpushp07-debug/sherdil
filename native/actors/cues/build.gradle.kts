import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    kotlin("jvm")
    `java-library`
}

group = "app.sherdil.actors"
version = "0.1.0"

/** Pictures of the real enemies. They run on a developer's machine and never ship. */
val tools by sourceSets.creating {
    compileClasspath += sourceSets.main.get().output
    runtimeClasspath += sourceSets.main.get().output
}
configurations[tools.implementationConfigurationName].extendsFrom(configurations.implementation.get(), configurations.api.get())

dependencies {
    api(project(":"))
    api("app.sherdil.ai:n026:0.1.0")
    tools.implementationConfigurationName(rootProject.extensions.getByType<SourceSetContainer>()["tools"].output)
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
    testLogging.events("passed", "failed", "skipped")
}

tasks.register<JavaExec>("lookRealFoe") {
    group = "sherdil"
    description = "Draws foes as the real rules move them: --args=\"warn-front warn-side\""
    classpath = tools.runtimeClasspath
    mainClass = "app.sherdil.actors.cues.tools.FoeLookKt"
    systemProperty("java.awt.headless", "true")
    maxHeapSize = "2g"
}
