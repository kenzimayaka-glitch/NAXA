plugins {
 id("com.android.application") version "8.11.1"
 id("org.jetbrains.kotlin.android") version "2.2.21"
 id("org.jetbrains.kotlin.plugin.compose") version "2.2.21"
}
android {
 namespace="cm.naxa.logistics"
 compileSdk=36
 compileOptions { sourceCompatibility=JavaVersion.VERSION_17; targetCompatibility=JavaVersion.VERSION_17 }
 defaultConfig {
  minSdk=26
  targetSdk=36
  versionCode=16
  testInstrumentationRunner="androidx.test.runner.AndroidJUnitRunner"
  versionName="0.16"

 }
 buildFeatures { compose=true; buildConfig=true }
}
dependencies {
 implementation("androidx.work:work-runtime:2.10.1")
 androidTestImplementation(platform("androidx.compose:compose-bom:2025.12.00"))
 androidTestImplementation("androidx.compose.ui:ui-test-junit4")
 androidTestImplementation("androidx.test.ext:junit:1.2.1")
 androidTestImplementation("androidx.test:runner:1.6.2")
 implementation(platform("androidx.compose:compose-bom:2025.12.00"))
 implementation("androidx.compose.material3:material3")
 implementation("androidx.activity:activity-compose:1.12.1")
 implementation("androidx.navigation3:navigation3-ui:1.0.0")
 testImplementation("junit:junit:4.13.2")
}