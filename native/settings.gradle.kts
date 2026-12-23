pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "Sherdil"
include(":app", ":trial", ":terrain")

// Pinned sibling builds remain independently testable with their own JVM wrappers.
includeBuild("rules")
includeBuild("rules/save")
includeBuild("actors")
includeBuild("ai")
includeBuild("firstnight")
