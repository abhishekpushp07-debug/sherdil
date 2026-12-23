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
include("n039", "n041", "n043", "n044", "n045", "n046")
