import org.gradle.api.tasks.testing.logging.TestExceptionFormat

dependencies {
    api(project(":n022"))
}

tasks.withType<Test> {
    maxParallelForks = 2
    testLogging.exceptionFormat = TestExceptionFormat.FULL
}
