dependencies {
    api(project(":n025"))
    implementation("app.sherdil:save:0.1.0")
    testImplementation(testFixtures("app.sherdil:save:0.1.0"))
}

/** Commands for people and machines, and the scenes they share with the tests. They never ship inside the game. */
val tools by sourceSets.creating {
    compileClasspath += sourceSets.main.get().output
    runtimeClasspath += sourceSets.main.get().output
}
configurations[tools.implementationConfigurationName].extendsFrom(configurations["api"], configurations["implementation"])
dependencies { testImplementation(tools.output) }

tasks.test {
    inputs.file("../../../docs/v2/AI.md").withPathSensitivity(PathSensitivity.RELATIVE)
}

tasks.register<JavaExec>("arena") {
    group = "sherdil"
    description = "Stages one measured scene: --args=\"izzat\", \"morale\", \"surrender\", \"break\", \"measure\" or \"tie\", and then \"replay\""
    classpath = tools.runtimeClasspath
    mainClass = "app.sherdil.ai.n026.tools.ArenaKt"
    systemProperty("java.awt.headless", true)
}
