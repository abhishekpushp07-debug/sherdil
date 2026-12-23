dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        mavenCentral()
    }
}

rootProject.name = "android-api"
includeBuild("../rules")
includeBuild("../rules/save")
includeBuild("../checkpoint-adapter")
includeBuild("../actors")
includeBuild("../ai")
includeBuild("../firstnight")
