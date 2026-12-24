pluginManagement { repositories { google(); mavenCentral(); gradlePluginPortal() } }
dependencyResolutionManagement {
 repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
 repositories { google(); mavenCentral() }
}
rootProject.name="BootikNative"
include(":bootik",":core-android")
project(":bootik").projectDir=file("..")
project(":core-android").projectDir=file("../../../../packages/core-android")
