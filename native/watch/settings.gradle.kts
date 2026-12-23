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

rootProject.name = "watch"
includeBuild("../rules")
includeBuild("../rules/save")
includeBuild("../actors")
includeBuild("../ai")
includeBuild("../firstnight")
