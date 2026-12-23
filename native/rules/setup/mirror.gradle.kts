// Copy to ~/.gradle/init.d when Maven Central answers 429 to a shared address. It is Google's official mirror of Central.
fun RepositoryHandler.mirror() = all {
    if (this is MavenArtifactRepository && url.host == "repo.maven.apache.org") {
        setUrl("https://maven-central.storage-download.googleapis.com/maven2/")
    }
}
settingsEvaluated {
    pluginManagement.repositories.mirror()
    dependencyResolutionManagement.repositories.mirror()
}
