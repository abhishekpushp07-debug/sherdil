import org.gradle.api.tasks.testing.logging.TestExceptionFormat

dependencies {
    api(project(":n022"))
    implementation("app.sherdil:save:0.1.0")
    testImplementation(testFixtures("app.sherdil:save:0.1.0"))
}

tasks.withType<Test> {
    maxParallelForks = 2
    testLogging.exceptionFormat = TestExceptionFormat.FULL
}
