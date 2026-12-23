dependencies {
    api(project(":n045"))
}

// The players that n039 and n044 test their nights with. The files stay where they are.
val pilots = objects.sourceDirectorySet("pilots", "The players of n039 and n044").apply {
    srcDir("../n039/src/test/kotlin")
    srcDir("../n041/src/test/kotlin")
    srcDir("../n044/src/test/kotlin")
    include("**/Pilots.kt", "**/Ticks.kt", "**/firstnight/Shelf.kt")
}
the<SourceSetContainer>()["test"].java.source(pilots)
