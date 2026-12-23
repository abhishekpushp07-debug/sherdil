dependencies {
    api(project(":n025"))
    implementation("app.sherdil:save:0.1.0")
    testImplementation(testFixtures("app.sherdil:save:0.1.0"))
}

tasks.test {
    inputs.file("../../../docs/v2/AI.md").withPathSensitivity(PathSensitivity.RELATIVE)
}
