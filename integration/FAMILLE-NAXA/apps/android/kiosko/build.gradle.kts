plugins { id("com.android.application"); id("org.jetbrains.kotlin.android"); id("org.jetbrains.kotlin.plugin.compose"); id("org.jetbrains.kotlin.kapt") }
val kioskoDemo = providers.gradleProperty("kioskoDemo").orNull == "true"
android {
    val serverOrigin = providers.gradleProperty("KIOSKO_AUTH_ORIGIN").orElse("").get()
    val publicApiKey = providers.gradleProperty("KIOSKO_PUBLISHABLE_KEY").orElse("").get()
    require(serverOrigin.isEmpty() || Regex("https://[A-Za-z0-9-]+(?:[.][A-Za-z0-9-]+)+").matches(serverOrigin))
    require(publicApiKey.isEmpty() || Regex("sb_publishable_[A-Za-z0-9_-]+").matches(publicApiKey))
    sourceSets.getByName("main").java.srcDir("../../../packages/session-android/src/main/java")
    defaultConfig {
        buildConfigField("String", "SESSION_ORIGIN", "\"$serverOrigin\"")
        buildConfigField("String", "SESSION_PUBLIC_KEY", "\"$publicApiKey\"")
    }
 namespace="cm.naxa.kiosko"; compileSdk=35; defaultConfig { applicationId="cm.naxa.kiosko"; minSdk=26; targetSdk=35; versionCode=1; versionName="0.1.0"; testInstrumentationRunner="androidx.test.runner.AndroidJUnitRunner"; buildConfigField("boolean","KIOSKO_DEMO",kioskoDemo.toString()) }; compileOptions { sourceCompatibility=JavaVersion.VERSION_17; targetCompatibility=JavaVersion.VERSION_17 }; kotlinOptions { jvmTarget="17" }; buildFeatures { compose=true; buildConfig=true } }
dependencies { testImplementation("junit:junit:4.13.2"); androidTestImplementation("androidx.test.ext:junit:1.2.1"); androidTestImplementation("androidx.test:runner:1.6.2");  implementation(platform("androidx.compose:compose-bom:2024.10.01")); implementation("androidx.activity:activity-compose:1.9.3"); implementation("androidx.compose.ui:ui"); implementation("androidx.compose.material3:material3"); implementation(project(":core-android")); implementation("androidx.room:room-runtime:2.6.1"); implementation("androidx.room:room-ktx:2.6.1"); kapt("androidx.room:room-compiler:2.6.1") }
dependencies {
 androidTestImplementation(platform("androidx.compose:compose-bom:2024.10.01"))
 androidTestImplementation("androidx.compose.ui:ui-test-junit4")
 debugImplementation("androidx.compose.ui:ui-test-manifest")
}

dependencies {
    testImplementation("org.json:json:20240303")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")
}
