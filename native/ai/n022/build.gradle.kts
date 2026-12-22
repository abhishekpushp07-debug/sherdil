dependencies {
    api(project(":n021"))
}

tasks.test {
    inputs.dir("../../../design2").withPathSensitivity(PathSensitivity.RELATIVE)
    inputs.dir("src/main").withPathSensitivity(PathSensitivity.RELATIVE)
    inputs.file("../../../docs/v2/AI.md").withPathSensitivity(PathSensitivity.RELATIVE)
}
