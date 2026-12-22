tasks.test {
    inputs.dir("../../../design2").withPathSensitivity(PathSensitivity.RELATIVE)
    inputs.file("../../../docs/v2/SENSES.md").withPathSensitivity(PathSensitivity.RELATIVE)
}
