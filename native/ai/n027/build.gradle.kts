/** Commands for people and machines. They never ship inside the game. */
val tools by sourceSets.creating {
    compileClasspath += sourceSets.main.get().output
    runtimeClasspath += sourceSets.main.get().output
}
configurations[tools.implementationConfigurationName].extendsFrom(configurations["api"], configurations["implementation"])

dependencies {
    api(project(":n026"))
    // The player's language.
    api("app.sherdil:save:0.1.0")
    testImplementation(testFixtures("app.sherdil:save:0.1.0"))
}

tasks.test {
    // The arena runs print what they counted.
    testLogging.showStandardStreams = true
}

tasks.register<JavaExec>("bench") {
    group = "sherdil"
    description = "Times the whole enemy with the rules under it. The limit in milliseconds: --args=\"4\""
    classpath = tools.runtimeClasspath
    mainClass = "app.sherdil.ai.n027.tools.BenchKt"
}
