pluginManagement { repositories { google(); mavenCentral(); gradlePluginPortal() } }
dependencyResolutionManagement { repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS); repositories { google(); mavenCentral() } }
rootProject.name = "ServicesAndroid"
include(":core-android", ":naxa-services")
project(":core-android").projectDir = file("../../../../packages/core-android")
project(":naxa-services").projectDir = file("..")
