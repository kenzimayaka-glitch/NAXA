pluginManagement {
    repositories { google(); mavenCentral(); gradlePluginPortal() }
    // The CI recipe can resolve the same KSP version directly when the marker is unreliable.
    if (System.getenv("NS_CI_DIRECT_KSP") == "1") {
        resolutionStrategy.eachPlugin {
            // Resolve the explicitly pinned top-level request. A subproject that
            // applies the plugin from the shared classpath need not repeat its version.
            val version = requested.version
            if (requested.id.id == "com.google.devtools.ksp" && version != null) {
                useModule("com.google.devtools.ksp:symbol-processing-gradle-plugin:$version")
            }
        }
    }
}
dependencyResolutionManagement { repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS); repositories { google(); mavenCentral() } }
rootProject.name = "ServicesAndroid"
include(":core-android", ":naxa-services")
project(":core-android").projectDir = file("../../../../packages/core-android")
project(":naxa-services").projectDir = file("..")

include(":naxa-services-beneficiary")
project(":naxa-services-beneficiary").projectDir = file("../../naxa-services-beneficiary")
