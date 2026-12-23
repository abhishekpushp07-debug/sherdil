dependencies {
    api(project(":n041"))
}

// The test player that n041 and n043 share.
the<SourceSetContainer>()["test"].java.srcDir("../n041/src/played/kotlin")
