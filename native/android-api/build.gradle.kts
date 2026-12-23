// Our modules are compiled for a desktop JVM, which knows functions that a phone with Android 8 does not have. Such a call
// compiles, passes every test here and crashes on the phone. This build looks for one in everything that goes into the game.
plugins {
    java
}

val sniffer: Configuration by configurations.creating
val android8: Configuration by configurations.creating
val game: Configuration by configurations.creating {
    attributes.attribute(Usage.USAGE_ATTRIBUTE, objects.named(Usage.JAVA_RUNTIME))
}
val fault: SourceSet by sourceSets.creating

dependencies {
    sniffer("org.codehaus.mojo:animal-sniffer-ant-tasks:1.24")
    android8("com.toasttab.android:gummy-bears-api-26:0.16.0@signature")
    game("app.sherdil:checkpoint-adapter:0.1.0")
    game("app.sherdil:actors:0.1.0")
    game("app.sherdil.actors:cues:0.1.0")
    for (phase in listOf("n039", "n041", "n043", "n044", "n045", "n046")) game("app.sherdil.firstnight:$phase:0.1.0")
}

/** Throws if one of [classes] calls something that Android 8 does not have. */
fun checkForAndroid8(classes: FileCollection) = ant.withGroovyBuilder {
    "taskdef"("name" to "sniff", "classname" to "org.codehaus.mojo.animal_sniffer.ant.CheckSignatureTask", "classpath" to sniffer.asPath)
    "sniff"("signature" to android8.singleFile) {
        "path" { "pathelement"("path" to classes.asPath) }
        "classpath" { "pathelement"("path" to game.asPath) }
    }
}

val androidApi by tasks.registering {
    group = "verification"
    description = "Looks for calls that Android 8 does not have"
    inputs.files(game, android8, fault.output)
    outputs.upToDateWhen { true }
    doLast {
        check(runCatching { checkForAndroid8(fault.output.classesDirs) }.isFailure) { "The check did not see a call to Math.fma" }
        val ours = game.filter { "/native/" in it.invariantSeparatorsPath }
        check(ours.count() >= 12) { "Only ${ours.count()} of our modules were found" }
        checkForAndroid8(ours)
        println("Modules without a call that Android 8 lacks: ${ours.count()}")
    }
}

tasks.check { dependsOn(androidApi) }
