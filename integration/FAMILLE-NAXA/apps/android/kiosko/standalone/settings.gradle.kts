pluginManagement { repositories { google(); mavenCentral(); gradlePluginPortal() } }
dependencyResolutionManagement { repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS); repositories { google(); mavenCentral() } }
rootProject.name = "KioskoStandalone"
include(":kiosko", ":core-android")
project(":kiosko").projectDir = file("..")
project(":core-android").projectDir = file("../../../../packages/core-android")
