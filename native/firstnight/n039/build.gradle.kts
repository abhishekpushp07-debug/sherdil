/** Commands for people and machines. They never ship inside the game. */
val tools by sourceSets.creating {
    compileClasspath += sourceSets.main.get().output
    runtimeClasspath += sourceSets.main.get().output
}
configurations[tools.implementationConfigurationName].extendsFrom(configurations["api"], configurations["implementation"])

dependencies {
    "testImplementation"(tools.output)
    "testImplementation"(testFixtures("app.sherdil:save:0.1.0"))
}

fun goldenTask(name: String, about: String, setup: JavaExec.() -> Unit) = tasks.register<JavaExec>(name) {
    group = "sherdil"
    description = about
    classpath = tools.runtimeClasspath
    mainClass = "app.sherdil.firstnight.tools.GoldenKt"
    setup()
}

/** The lead records it after each joint round, so it can be missing on a branch. */
val recorded = rootProject.file("golden.txt")

val golden = goldenTask("golden", "Compares the canonical night with its recorded fingerprint") {
    val passed = layout.buildDirectory.file("golden/passed.txt")
    onlyIf("golden.txt has been recorded") { recorded.exists() }
    inputs.files(recorded)
    outputs.file(passed)
    args(recorded.path, passed.get().asFile.path)
}

goldenTask("goldenRecord", "Records the canonical night again, on purpose") {
    args(recorded.path)
}

tasks.named("check") {
    dependsOn(golden)
}
