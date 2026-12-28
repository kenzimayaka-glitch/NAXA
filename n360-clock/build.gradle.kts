import java.security.MessageDigest

plugins {
    id("com.android.application") version "8.13.2"
    id("org.jetbrains.kotlin.android") version "2.2.21"
    id("org.jetbrains.kotlin.plugin.compose") version "2.2.21"
}
android {
    namespace = "cm.naxa.naxa360"
    compileSdk = 36
    defaultConfig {
        val projectRef = providers.gradleProperty("NAXA360_ORG_PROJECT").orElse("").get()
        val publicKey = providers.gradleProperty("NAXA360_ORG_PUBLIC").orElse("").get()
        val site = providers.gradleProperty("NAXA360_ORG_SITE").orElse("").get()
        if (projectRef.isNotEmpty() || publicKey.isNotEmpty() || site.isNotEmpty()) {
            require(projectRef.matches(Regex("[a-z0-9]{20}")) &&
                publicKey.matches(Regex("sb_publishable_[A-Za-z0-9_-]{16,180}")) &&
                (site.isEmpty() || site.matches(Regex("[a-f0-9]{8}(-[a-f0-9]{4}){3}-[a-f0-9]{12}")))) { "Invalid organisation configuration" }
        }
        buildConfigField("String", "ORG_PROJECT", "\"" + projectRef + "\"")
        buildConfigField("String", "ORG_PUBLIC", "\"" + publicKey + "\"")
        buildConfigField("String", "ORG_SITE", "\"" + site + "\"")
        val apiOrigin = providers.gradleProperty("NAXA360_API_ORIGIN").orElse("").get()
        require(apiOrigin.isEmpty() || Regex("https://[A-Za-z0-9.-]+(:[0-9]{1,5})?").matches(apiOrigin))
        buildConfigField("String", "API_ORIGIN", "\"" + apiOrigin + "\"")
        
        applicationId = "cm.naxa.naxa360.nativeqa"
        minSdk = 26
        targetSdk = 35
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        versionCode = 10
        versionName = "0.9.1"
    }
    buildFeatures { compose = true; buildConfig = true }
    sourceSets.getByName("test").java.srcDir("qualification")
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}
dependencies {
    implementation("androidx.navigation3:navigation3-runtime:1.0.0")
    implementation("androidx.navigation3:navigation3-ui:1.0.0")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test:runner:1.6.2")
    androidTestImplementation(platform("androidx.compose:compose-bom:2025.12.00"))
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
    implementation(platform("androidx.compose:compose-bom:2025.12.00"))
    implementation("androidx.activity:activity-compose:1.12.1")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
}

// Fail closed when the release graph no longer matches the reviewed inventory.
val verifyReleaseComponents by tasks.registering {
    val inventory = file("src/release/assets/licenses/components.tsv")
    val runtime = configurations.named("releaseRuntimeClasspath")
    inputs.file(inventory)
    doLast {
        val rows = inventory.readLines().drop(1).map { it.split('\t') }
        check(rows.size == 109 && rows.all { it.size == 9 && it[3] == "Apache-2.0" })
        val selected = runtime.get().incoming.resolutionResult.allComponents
            .mapNotNull { it.id as? org.gradle.api.artifacts.component.ModuleComponentIdentifier }
            .map { it.group + ":" + it.module + ":" + it.version }.toSet()
        check(selected == rows.map { it[0] }.toSet()) { "Unreviewed release component" }
        val artifacts = runtime.get().resolvedConfiguration.resolvedArtifacts
        val checksums = artifacts.map { artifact ->
            val hash = MessageDigest.getInstance("SHA-256").digest(artifact.file.readBytes())
                .joinToString("") { "%02x".format(it) }
            artifact.moduleVersion.id.toString() to hash
        }.toSet()
        val expected = rows.filter { it[6].length == 64 }.map { it[0] to it[6] }.toSet()
        check(checksums == expected && checksums.size == 74) { "Unreviewed release artifact" }
    }
}
tasks.matching { it.name == "preReleaseBuild" }.configureEach { dependsOn(verifyReleaseComponents) }
