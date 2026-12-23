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

rootProject.name = "checkpoint-adapter"
includeBuild("../rules")
includeBuild("../rules/save")
// Only the tests use these two. They save what the enemy and the mission really remember.
includeBuild("../ai")
includeBuild("../firstnight")
