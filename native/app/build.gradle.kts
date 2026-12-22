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

    buildTypes {
        getByName("debug") {
            ndk.abiFilters += setOf("arm64-v8a", "x86_64")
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
    implementation("com.google.android.filament:filament-android:1.70.2")
}

kotlin {
    jvmToolchain(17)
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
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
