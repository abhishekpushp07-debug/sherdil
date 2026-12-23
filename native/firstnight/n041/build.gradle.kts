dependencies {
    api(project(":n039"))
}

// The test player that n041 and n043 share.
the<SourceSetContainer>()["test"].java.srcDir("src/played/kotlin")
