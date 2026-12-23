dependencies {
    api(project(":n023"))
    implementation("app.sherdil:save:0.1.0")
    testImplementation(testFixtures(project(":n021")))
    testImplementation(testFixtures("app.sherdil:save:0.1.0"))
}
