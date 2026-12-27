pluginManagement { repositories { google(); mavenCentral(); gradlePluginPortal() } }
dependencyResolutionManagement { repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS); repositories { google(); mavenCentral() } }
rootProject.name = "FamilleNAXA"
include(":naxa-services-beneficiary")
project(":naxa-services-beneficiary").projectDir = file("apps/android/naxa-services-beneficiary")
