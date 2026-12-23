import com.android.build.api.artifact.SingleArtifact

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "app.sherdil.game"
    compileSdk = 35

    defaultConfig {
        applicationId = "app.sherdil.game"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.0"
    }

    sourceSets.getByName("main").assets.srcDir(project(":terrain").layout.buildDirectory.dir("baked"))
    sourceSets.getByName("main").java.srcDir("../features/n013/src/main/kotlin")
    sourceSets.getByName("test").java.srcDir("../features/n013/src/test/kotlin")
    sourceSets.getByName("main").java.srcDir("../features/n038/src/main/kotlin")
    sourceSets.getByName("test").java.srcDir("../features/n038/src/test/kotlin")

    buildTypes {
        getByName("debug") {
            ndk.abiFilters += setOf("arm64-v8a", "x86_64")
            // Size-limited preview builds can trim unused standard library and Filament APIs.
            if (providers.gradleProperty("sherdil.trimPreview").orNull == "true") {
                isMinifyEnabled = true
                proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            }
        }
        getByName("release") {
            ndk.abiFilters += "arm64-v8a"
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    testImplementation("junit:junit:4.13.2")
    implementation(libs.filament.android)
    implementation("app.sherdil:actors:0.1.0")
    implementation("app.sherdil.firstnight:n041:0.1.0")
}

// Replay the same N039 pilot used by N041 without shipping test drivers
// in the game or adding the rest of the firstnight test suite here.
tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinCompile>().configureEach {
    if (name.endsWith("UnitTestKotlin")) {
        source(file("../firstnight/n039/src/test/kotlin/app/sherdil/firstnight/Pilots.kt"))
        source(file("../firstnight/n041/src/test/kotlin/app/sherdil/firstnight/Ticks.kt"))
    }
}

kotlin {
    jvmToolchain(17)
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

// Audit the actual packaged variants only on request, independently of ordinary unit tests.
val auditOfflineApks = tasks.register("auditOfflineApks") { group = "verification" }
val verifyTrialFence = tasks.register("verifyTrialFence") { group = "verification" }
androidComponents.onVariants { variant ->
    val suffix = variant.name.replaceFirstChar { it.uppercase() }
    val apks = variant.artifacts.get(SingleArtifact.APK)
    val audit = tasks.register<JavaExec>("audit${suffix}OfflineApk") {
        inputs.dir(apks)
        classpath = tasks.named<Test>("test${suffix}UnitTest").get().classpath
        mainClass.set("app.sherdil.game.OfflineApkKt")
        val sdk = androidComponents.sdkComponents.sdkDirectory.get().asFile
        args(sdk.resolve("build-tools/${android.buildToolsVersion}/aapt2"), variant.applicationId.get(), apks.get().asFile)
    }
    auditOfflineApks.configure { dependsOn(audit) }

    val fence = tasks.register<JavaExec>("verify${suffix}TrialFence") {
        val trial = project(":trial").layout.buildDirectory.dir("outputs/apk/${variant.name}")
        dependsOn(":trial:assemble$suffix")
        inputs.dir(trial)
        inputs.dir(apks)
        classpath = tasks.named<Test>("test${suffix}UnitTest").get().classpath
        mainClass.set("app.sherdil.game.TrialFence")
        args(trial.get().asFile, apks.get().asFile)
    }
    verifyTrialFence.configure { dependsOn(fence) }
}

// Report resolved inputs so Studio and the command line can be compared.
tasks.register("reportNativeToolchain") {
    group = "verification"
    val agp = androidComponents.pluginVersion.toString()
    val compiler = configurations.named("kotlinCompilerClasspath").map { files ->
        files.single { it.name.startsWith("kotlin-compiler-embeddable-") }.name
    }
    val javaTask = tasks.named<JavaCompile>("compileDebugJavaWithJavac").get()
    val kotlinTask = tasks.named<org.jetbrains.kotlin.gradle.tasks.KotlinJvmCompile>("compileDebugKotlin")
    val javaTarget = javaTask.targetCompatibility
    val runtime = javaTask.javaCompiler.map { it.metadata.javaRuntimeVersion }
    val kotlinTarget = kotlinTask.flatMap { it.compilerOptions.jvmTarget }.map { it.target }
    val report = layout.buildDirectory.file("reports/native-toolchain.txt")
    doLast {
        val result = listOf(
            agp,
            "Compiler ${compiler.get()}",
            "JDK ${runtime.get()}",
            "Java target $javaTarget",
            "Kotlin target ${kotlinTarget.get()}",
        ).joinToString("\n", postfix = "\n")
        report.get().asFile.apply {
            parentFile.mkdirs()
            writeText(result)
        }
        logger.lifecycle(result)
    }
}

// Bake once per changed terrain revision, shared by both Android variants.
tasks.named("preBuild") { dependsOn(":terrain:bakeValley", ":terrain:bakePatrol") }
