tasks.register<JavaExec>("spy") {
    classpath = sourceSets.test.get().runtimeClasspath
    mainClass = "app.sherdil.firstnight.Spy"
}
