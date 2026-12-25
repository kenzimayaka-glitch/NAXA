plugins {
 id("com.android.application") version "8.11.1"
 id("org.jetbrains.kotlin.android") version "2.2.21"
 id("org.jetbrains.kotlin.plugin.compose") version "2.2.21"
}
android {
 namespace="cm.naxa.tv"
 compileSdk=36
 compileOptions { sourceCompatibility=JavaVersion.VERSION_17; targetCompatibility=JavaVersion.VERSION_17 }
 defaultConfig {
  testInstrumentationRunner="androidx.test.runner.AndroidJUnitRunner"
  minSdk=26
  targetSdk=36
  val updateTest=project.providers.gradleProperty("tvQaUpdate").orNull=="true"
  versionCode=if(updateTest)2 else 1
  versionName=if(updateTest)"0.2-ci" else "0.1"
  for (key in listOf("TV_URL","TV_PUBLIC_KEY")) {
   val value=System.getenv(key).orEmpty()
   require(value.matches(Regex("[a-zA-Z0-9:/._-]*")))
   buildConfigField("String",key,"\"$value\"")
  }
 }
 buildFeatures { compose=true; buildConfig=true }
}
dependencies {
 implementation("io.github.webrtc-sdk:android:125.6422.06")
 implementation("androidx.lifecycle:lifecycle-runtime-compose:2.9.4")
 androidTestImplementation(platform("androidx.compose:compose-bom:2025.12.00"))
 androidTestImplementation("androidx.compose.ui:ui-test-junit4")
 debugImplementation("androidx.compose.ui:ui-test-manifest")
 implementation("androidx.work:work-runtime-ktx:2.10.1")
 implementation(platform("androidx.compose:compose-bom:2025.12.00"))
 implementation("androidx.compose.material3:material3")
 implementation("androidx.compose.material:material-icons-core")
 implementation("androidx.activity:activity-compose:1.12.1")
 implementation("androidx.navigation3:navigation3-ui:1.0.0")
 implementation("androidx.media3:media3-exoplayer:1.8.0")
 implementation("androidx.media3:media3-exoplayer-hls:1.8.0")
 implementation("androidx.media3:media3-ui:1.8.0")
 androidTestImplementation("androidx.test:runner:1.6.2")
 androidTestImplementation("androidx.test.ext:junit:1.2.1")
 testImplementation("junit:junit:4.13.2")
}