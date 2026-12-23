dependencies {
    api(project(":n024"))
    implementation("app.sherdil:save:0.1.0")
    testImplementation(testFixtures("app.sherdil:save:0.1.0"))
}

tasks.test {
    inputs.dir("../../../design2").withPathSensitivity(PathSensitivity.RELATIVE)
    // The arena runs print what they counted.
    testLogging.showStandardStreams = true
}
