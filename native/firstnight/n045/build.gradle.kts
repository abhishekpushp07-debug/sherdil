/** Commands for people. They never ship inside the game. */
val tools by sourceSets.creating {
    compileClasspath += sourceSets.main.get().output
    runtimeClasspath += sourceSets.main.get().output
}
configurations[tools.implementationConfigurationName].extendsFrom(configurations["api"], configurations["implementation"])

dependencies {
    api(project(":n044"))
}

// The players that n039 tests its nights with, and the careful one of n044. The files stay where they are.
val pilots = objects.sourceDirectorySet("pilots", "The players of n039 and n044").apply {
    srcDir("../n039/src/test/kotlin")
    srcDir("../n041/src/test/kotlin")
    srcDir("../n044/src/test/kotlin")
    include("**/Pilots.kt", "**/Ticks.kt", "**/Shelf.kt")
}
for (name in listOf("test", "tools")) the<SourceSetContainer>()[name].java.source(pilots)

tasks.register<JavaExec>("defeats") {
    group = "sherdil"
    description = "Plays nights with one player and says of each defeat why, whether the advice would have saved him, and whether he can still win"
    classpath = tools.runtimeClasspath
    mainClass = "app.sherdil.firstnight.pacing.DefeatsKt"
    fun given(name: String, usual: String) = providers.gradleProperty(name).getOrElse(usual)
    args(given("pilot", "hut"), given("from", "1"), given("to", "10"), given("level", "jawan"))
}
