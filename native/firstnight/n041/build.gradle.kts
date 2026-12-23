dependencies {
    api(project(":n039"))
    testImplementation(testFixtures("app.sherdil:save:0.1.0"))
}

// The players that n039 tests its nights with. The file stays there.
val pilots = objects.sourceDirectorySet("pilots", "The players of n039").apply {
    srcDir("../n039/src/test/kotlin")
    include("**/Pilots.kt")
}

the<SourceSetContainer>()["test"].java {
    // The test player that n041 and n043 share.
    srcDir("src/played/kotlin")
    source(pilots)
}
