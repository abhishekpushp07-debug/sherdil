dependencies {
    api(project(":n045"))
    testImplementation("app.sherdil.actors:cues:0.1.0")
    testImplementation(testFixtures("app.sherdil:save:0.1.0"))
}

// The players that n039 and n044 test their nights with. The files stay where they are.
val pilots = objects.sourceDirectorySet("pilots", "The players of n039 and n044").apply {
    srcDir("../n039/src/test/kotlin")
    srcDir("../n041/src/test/kotlin")
    srcDir("../n044/src/test/kotlin")
    include("**/Pilots.kt", "**/Ticks.kt", "**/firstnight/Shelf.kt")
}
val tests = the<SourceSetContainer>()["test"]
tests.java.source(pilots)

tasks.register<JavaExec>("phoneTape") {
    group = "sherdil"
    description = "Writes a won night and its report to build/phone, for a phone to play and compare"
    classpath = tests.runtimeClasspath
    mainClass = "app.sherdil.firstnight.replay.PhoneTapeKt"
    args(layout.buildDirectory.dir("phone").get().asFile.path)
}
