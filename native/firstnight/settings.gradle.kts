pluginManagement {
    repositories {
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        mavenCentral()
    }
}

rootProject.name = "firstnight"
includeBuild("../rules")
includeBuild("../rules/save")
includeBuild("../ai")
includeBuild("../actors")
// Only tests of n043 and n044 use this one. Its own tests use the nights of this build.
includeBuild("../checkpoint-adapter")
include("n039", "n041", "n043", "n044", "n045", "n046")
