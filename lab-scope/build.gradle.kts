plugins {
    id("com.android.library") version "8.11.2"
    id("org.jetbrains.kotlin.android") version "2.2.21"
}
android {
    namespace="org.example.partitionlab"
    compileSdk=36
    defaultConfig {
        minSdk=26
        testApplicationId="org.example.partitionlab.test"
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
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test:runner:1.6.2")
}
