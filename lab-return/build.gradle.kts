plugins {
    id("org.jetbrains.kotlin.plugin.compose") version "2.2.21"
    id("com.android.library") version "8.11.2"
    id("org.jetbrains.kotlin.android") version "2.2.21"
}
android {
    buildFeatures { compose=true }
    namespace="org.example.sessionlab"
    compileSdk=36
    defaultConfig {
        minSdk=26
        testApplicationId="org.example.sessionlab.test"
        testInstrumentationRunner="androidx.test.runner.AndroidJUnitRunner"
    }
    testOptions.targetSdk=35
    compileOptions {
        sourceCompatibility=JavaVersion.VERSION_17
        targetCompatibility=JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget="17" }
}
dependencies {
    implementation(platform("androidx.compose:compose-bom:2025.11.01"))
    implementation("androidx.activity:activity-compose:1.12.0")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui")
    androidTestImplementation(platform("androidx.compose:compose-bom:2025.11.01"))
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test:runner:1.6.2")
}
