dependencies {
    api(project(":n024"))
}

tasks.test {
    inputs.dir("../../../design2").withPathSensitivity(PathSensitivity.RELATIVE)
}
