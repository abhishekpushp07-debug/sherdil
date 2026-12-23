dependencies {
    api(project(":n025"))
}

tasks.test {
    inputs.file("../../../docs/v2/AI.md").withPathSensitivity(PathSensitivity.RELATIVE)
}
