plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}
val dualSimTest = providers.gradleProperty("nsDualSimTest").orNull == "true"
android {
    if (dualSimTest) {
        buildTypes.getByName("debug").applicationIdSuffix = ".dualtest"
        sourceSets.getByName("debug").manifest.srcFile("src/dualTest/AndroidManifest.xml")
        sourceSets.getByName("androidTest").java.srcDir("src/dualTest/java")
        defaultConfig.testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    namespace = "cm.naxa.services.beneficiary"
    compileSdk = 35
    defaultConfig {
        applicationId = "cm.naxa.services.beneficiary"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.0"
        fun setting(name: String): String = (project.findProperty(name) as? String ?: "").replace("\\", "\\\\").replace("\"", "\\\"")
        buildConfigField("String", "AUTH_ENDPOINT", "\"" + setting("NS_AUTH_FUNCTION_URL") + "\"")
        buildConfigField("String", "ANON_KEY", "\"" + setting("NS_SUPABASE_ANON_KEY") + "\"")
        buildConfigField("String", "PROJECT_REF", "\"" + setting("NS_SUPABASE_PROJECT_REF") + "\"")
        buildConfigField("String", "FAMILY_PROJECT_REF", "\"" + setting("NS_FAMILY_SUPABASE_PROJECT_REF") + "\"")
    }
    buildFeatures { buildConfig = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}
dependencies {
    if (dualSimTest) {
        androidTestImplementation("androidx.test:runner:1.6.2")
        androidTestImplementation("androidx.test.ext:junit:1.2.1")
    }
    testImplementation("junit:junit:4.13.2")
}
