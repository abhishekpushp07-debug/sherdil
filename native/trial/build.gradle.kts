plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

val trialBuildId = providers.gradleProperty("trialBuildId").orNull
require(trialBuildId == null || trialBuildId.matches(Regex("[0-9a-f]{40}"))) {
    "trialBuildId must be a full lowercase source commit SHA"
}

android {
    namespace = "app.sherdil.trial"
    compileSdk = 35

    buildFeatures {
        buildConfig = true
    }

    defaultConfig {
        applicationId = "app.sherdil.trial"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.0"
        buildConfigField("String", "TRIAL_BUILD_ID", "\"${trialBuildId ?: "local"}\"")
        testInstrumentationRunner = "app.sherdil.trial.MaterialCheck"
    }

    buildTypes {
        getByName("debug") {
            ndk.abiFilters += setOf("arm64-v8a", "x86_64")
        }
        getByName("release") {
            ndk.abiFilters += "arm64-v8a"
        }
        create("localRelease") {
            initWith(getByName("release"))
            applicationIdSuffix = ".local"
            ndk.abiFilters += "x86_64"
            signingConfig = signingConfigs.getByName("debug")
            isDebuggable = false
            isMinifyEnabled = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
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
