plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "app.sherdil.trial"
    compileSdk = 35

    defaultConfig {
        applicationId = "app.sherdil.trial"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.0"
        testInstrumentationRunner = "app.sherdil.trial.MaterialCheck"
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
    implementation(libs.filament.android)
    implementation(libs.gltfio.android)
    testImplementation("junit:junit:4.13.2")
}

kotlin {
    jvmToolchain(17)
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}
