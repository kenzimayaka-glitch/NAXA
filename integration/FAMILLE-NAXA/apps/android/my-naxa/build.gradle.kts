plugins {
    id("com.android.application") version "8.6.1"
    id("org.jetbrains.kotlin.android") version "2.0.20"
    id("org.jetbrains.kotlin.plugin.compose") version "2.0.20"
}
android {

    val serverOrigin = providers.gradleProperty("MY_NAXA_AUTH_ORIGIN").orElse("").get()
    val publicApiKey = providers.gradleProperty("MY_NAXA_PUBLISHABLE_KEY").orElse("").get()
    require(serverOrigin.isEmpty() || Regex("https://[A-Za-z0-9-]+(?:[.][A-Za-z0-9-]+)+").matches(serverOrigin))
    require(publicApiKey.isEmpty() || Regex("sb_publishable_[A-Za-z0-9_-]+").matches(publicApiKey))
    sourceSets.getByName("main").java.srcDir("../../../packages/session-android/src/main/java")
    defaultConfig {
        buildConfigField("String", "SESSION_ORIGIN", "\"$serverOrigin\"")
        buildConfigField("String", "SESSION_PUBLIC_KEY", "\"$publicApiKey\"")
    }
    namespace = "cm.naxa.mynaxa"
    compileSdk = 35
    defaultConfig {
        applicationId = "cm.naxa.mynaxa.nativeqa"
        minSdk = 26
        targetSdk = 35
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        versionCode = 1
        versionName = "0.1.0"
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
    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test:runner:1.6.2")
    androidTestImplementation(platform("androidx.compose:compose-bom:2024.10.01"))
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
    implementation(platform("androidx.compose:compose-bom:2024.10.01"))
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
}

dependencies {
    testImplementation("org.json:json:20240303")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")
}
