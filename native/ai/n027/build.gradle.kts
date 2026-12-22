dependencies {
    api(project(":n026"))
}

tasks.test {
    // The arena runs print what they counted.
    testLogging.showStandardStreams = true
}
