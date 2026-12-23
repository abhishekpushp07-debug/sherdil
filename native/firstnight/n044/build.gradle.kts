dependencies {
    api(project(":n043"))
    api("app.sherdil:save:0.1.0")
    testImplementation(testFixtures("app.sherdil:save:0.1.0"))
    testImplementation("app.sherdil:checkpoint-adapter:0.1.0")
}

// The players that n039 tests its nights with. The files stay where they are.
val pilots = objects.sourceDirectorySet("pilots", "The players of n039").apply {
    srcDir("../n039/src/test/kotlin")
    srcDir("../n041/src/test/kotlin")
    include("**/Pilots.kt", "**/Ticks.kt")
}
the<SourceSetContainer>()["test"].java.source(pilots)
