plugins {
    id("org.jetbrains.kotlin.jvm")
}

kotlin {
    jvmToolchain(17)
}

dependencies {
    implementation("app.sherdil:actors:0.1.0")
    implementation("app.sherdil.firstnight:n041:0.1.0")
    testImplementation("junit:junit:4.13.2")
}

// Generate geometry on the build host. No procedural builder runs on the handset.
tasks.register<JavaExec>("bakeValley") {
    classpath = sourceSets.main.get().runtimeClasspath
    mainClass.set("app.sherdil.game.bake.BakeValleyKt")
    val target = layout.buildDirectory.file("baked/landscape/chowki7.bin")
    val night = layout.buildDirectory.file("baked/landscape/pehli.bin")
    outputs.files(target, night)
    maxHeapSize = "2g"
    args(target.get().asFile.absolutePath, night.get().asFile.absolutePath)
}

// Artist tooling uses desktop drawing APIs. Only the generated meshes go in the APK.
kotlin.sourceSets.main {
    kotlin.srcDir("../actors/src/tools/kotlin")
}

tasks.register<JavaExec>("bakePatrol") {
    maxHeapSize = "2g"
    systemProperty("java.awt.headless", "true")
    classpath = sourceSets.main.get().runtimeClasspath
    mainClass.set("app.sherdil.game.bake.PackPatrolKt")
    val folder = layout.buildDirectory.dir("baked/patrol")
    val hero = folder.get().file("soldier.bin").asFile
    val sentry = folder.get().file("sentry.bin").asFile
    outputs.files(hero, sentry)
    args(hero.absolutePath, sentry.absolutePath)
}
