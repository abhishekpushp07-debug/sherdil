dependencies {
    api(project(":n021"))
    implementation("app.sherdil:save:0.1.0")
    testImplementation(testFixtures(project(":n021")))
    testImplementation(testFixtures("app.sherdil:save:0.1.0"))
}

tasks.test {
    inputs.dir("../../../design2").withPathSensitivity(PathSensitivity.RELATIVE)
    inputs.dir("src/main").withPathSensitivity(PathSensitivity.RELATIVE)
    inputs.file("../../../docs/v2/AI.md").withPathSensitivity(PathSensitivity.RELATIVE)
}
