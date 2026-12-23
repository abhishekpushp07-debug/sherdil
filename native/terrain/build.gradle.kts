plugins {
    id("org.jetbrains.kotlin.jvm")
}

kotlin {
    jvmToolchain(17)
}

dependencies {
    testImplementation("junit:junit:4.13.2")
}

// Generate geometry on the build host. No procedural builder runs on the handset.
tasks.register<JavaExec>("bakeValley") {
    classpath = sourceSets.main.get().runtimeClasspath
    mainClass.set("app.sherdil.game.bake.BakeValleyKt")
    val target = layout.buildDirectory.file("baked/landscape/chowki7.bin")
    outputs.file(target)
    args(target.get().asFile.absolutePath)
}
