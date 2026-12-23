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

rootProject.name = "ai"
includeBuild("../rules")
includeBuild("../rules/save")
// Each phase builds on the one before it. The last one is the whole mind of the enemy.
include("n021", "n022", "n023", "n024", "n025", "n026", "n027")
