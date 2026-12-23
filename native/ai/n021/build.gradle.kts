plugins {
    // assertNoCheating lives here, so every phase above can hold its own rules to it.
    `java-test-fixtures`
}

dependencies {
    implementation("app.sherdil:save:0.1.0")
    testFixturesApi(kotlin("test"))
    testImplementation(testFixtures("app.sherdil:save:0.1.0"))
}

/** Commands for people and machines. They never ship inside the game. */
val tools by sourceSets.creating {
    compileClasspath += sourceSets.main.get().output
    runtimeClasspath += sourceSets.main.get().output
}
configurations[tools.implementationConfigurationName].extendsFrom(configurations["api"], configurations["implementation"])

tasks.test {
    inputs.dir("../../../design2").withPathSensitivity(PathSensitivity.RELATIVE)
    inputs.file("../../../docs/v2/SENSES.md").withPathSensitivity(PathSensitivity.RELATIVE)
}

tasks.register<JavaExec>("arena") {
    group = "sherdil"
    description = "Stages one measured scene: --args=\"senses\""
    classpath = tools.runtimeClasspath
    mainClass = "app.sherdil.ai.senses.tools.ArenaKt"
    systemProperty("java.awt.headless", true)
}
