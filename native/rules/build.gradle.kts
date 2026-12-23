import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    kotlin("jvm") version "2.1.21"
}

group = "app.sherdil"
version = "0.1.0"

/** Commands for people and machines. They never ship inside the game. */
val tools by sourceSets.creating {
    compileClasspath += sourceSets.main.get().output
    runtimeClasspath += sourceSets.main.get().output
}
configurations[tools.implementationConfigurationName].extendsFrom(configurations.implementation.get())
// The kill time check holds the trigger itself, so it needs the inside of the rules as the tests do.
kotlin.target.compilations.run { getByName("tools").associateWith(getByName("main")) }

dependencies {
    tools.implementationConfigurationName("com.google.code.gson:gson:2.11.0")
    testImplementation(tools.output)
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
    inputs.file("../../src/core/data/strings.ts").withPathSensitivity(PathSensitivity.RELATIVE)
    // A test that waits for a shot that never comes fails instead of hanging. Only a thread of its own can be left behind.
    systemProperty("junit.jupiter.execution.timeout.testable.method.default", "60 s")
    systemProperty("junit.jupiter.execution.timeout.thread.mode.default", "SEPARATE_THREAD")
    testLogging.events("passed", "failed", "skipped")
}

fun toolTask(name: String, about: String, main: String, setup: JavaExec.() -> Unit = {}) = tasks.register<JavaExec>(name) {
    group = "sherdil"
    description = about
    classpath = tools.runtimeClasspath
    mainClass = "app.sherdil.rules.tools.$main"
    setup()
}

toolTask("play", "Plays one scenario: --args=\"range 1-10\"", "PlayKt")

// Gradle runs this again only when the compiled rules or the expected results change, so an edit to a document skips it.
val golden = toolTask("golden", "Compares every canonical replay with its recorded fingerprint", "GoldenKt") {
    val passed = layout.buildDirectory.file("golden/passed.txt")
    inputs.file("golden.txt")
    outputs.file(passed)
    args("golden.txt", passed.get().asFile.path)
}

toolTask("goldenRecord", "Records the canonical replays again, on purpose", "GoldenKt") {
    args("golden.txt")
}

toolTask("bench", "Fails when a step of the crowd with 200 walking enemies takes 4 ms or more at p99", "BenchKt")

toolTask("killTime", "Compares hit rates and kill times with the design: --args=\"insas --vest 2 --check\"", "KillTimeKt") {
    systemProperty("repo", rootDir.resolve("../..").canonicalPath)
}

toolTask("picture", "Draws a scenario from above into build/: --args=\"range 60\"", "PictureKt") {
    systemProperty("java.awt.headless", "true")
}

toolTask("armour", "Draws the soldier's health, vest and helmet before and after two hits into build/armour.png", "ArmourPictureKt") {
    systemProperty("java.awt.headless", "true")
}

toolTask("lootPicture", "Draws things of every tier and the load into build/lootground.png", "LootPictureKt") {
    systemProperty("java.awt.headless", "true")
}

toolTask("ammoPicture", "Draws the rifle with 4 and with 6 rounds into build/", "AmmoPictureKt") {
    systemProperty("java.awt.headless", "true")
}

tasks.check {
    dependsOn(golden)
}
