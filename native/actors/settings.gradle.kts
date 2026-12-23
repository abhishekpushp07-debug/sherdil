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

rootProject.name = "actors"
includeBuild("../rules")
includeBuild("../rules/save")
includeBuild("../ai")
// The bodies know only the rules. This part tells them what the enemies' minds are up to.
include("cues")
