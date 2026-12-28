plugins { id("com.android.application"); id("org.jetbrains.kotlin.android"); id("org.jetbrains.kotlin.plugin.compose"); id("org.jetbrains.kotlin.kapt") }
android { namespace="cm.naxa.campus237"; compileSdk=35; defaultConfig { applicationId="cm.naxa.campus237"; minSdk=26; targetSdk=35; versionCode=1; versionName="0.1.0"; testInstrumentationRunner="androidx.test.runner.AndroidJUnitRunner" }; compileOptions { sourceCompatibility=JavaVersion.VERSION_17; targetCompatibility=JavaVersion.VERSION_17 }; kotlinOptions { jvmTarget="17" }; buildFeatures { compose=true; buildConfig=true } }
dependencies { implementation(platform("androidx.compose:compose-bom:2024.10.01")); implementation("androidx.activity:activity-compose:1.9.3"); implementation("androidx.compose.ui:ui"); implementation("androidx.compose.material3:material3"); implementation(project(":core-android")); implementation("androidx.room:room-runtime:2.6.1"); implementation("androidx.room:room-ktx:2.6.1"); kapt("androidx.room:room-compiler:2.6.1") }
// Shared BOOTIK-derived metadata outbox; source compiled only into the two active apps.
android.sourceSets.getByName("main").java.srcDir(rootProject.file("packages/duo-android/src/main/java"))
android.sourceSets.getByName("test").java.srcDir(rootProject.file("packages/duo-android/src/test/java"))
dependencies { testImplementation("junit:junit:4.13.2") }

android.sourceSets.getByName("androidTest").java.srcDir(rootProject.file("packages/duo-android/src/androidTest/java"))
dependencies { androidTestImplementation("androidx.test.ext:junit:1.2.1"); androidTestImplementation("androidx.test:runner:1.6.2") }

// Interactive UI qualification on the existing disposable Android emulator.
dependencies { androidTestImplementation(platform("androidx.compose:compose-bom:2024.10.01")); androidTestImplementation("androidx.compose.ui:ui-test-junit4"); debugImplementation("androidx.compose.ui:ui-test-manifest") }

// Public, fixed production origins. The app never takes a login destination from an Intent.
val schoolProperties = listOf("NAXA_EDU_SUPABASE_URL","NAXA_EDU_PUBLISHABLE_KEY","NAXA_EDU_PORTAL_URL")
    .associateWith { providers.gradleProperty(it).orElse(providers.environmentVariable(it)).orNull.orEmpty() }
val configured = schoolProperties.values.all { it.isNotBlank() }
if (configured) {
    schoolProperties.forEach { (name, value) ->
        val format = if (name.endsWith("_KEY")) Regex("sb_publishable_[A-Za-z0-9_-]{12,256}")
            else Regex("https://[a-zA-Z0-9.-]+")
        require(value.matches(format)) { "Invalid public NAXA Edu configuration: $name" }
    }
}
android.defaultConfig {
    resourceConfigurations += listOf("fr","en","ar","ff")
    schoolProperties.forEach { (name, value) ->
        buildConfigField("String", name, "\"" + (if (configured) value else "") + "\"")
    }
}

// Keep debug fixtures and their upgrade sequence independent of the signed channel.
androidComponents.onVariants(androidComponents.selector().withBuildType("release")) { variant ->
    variant.outputs.forEach { output ->
        output.versionCode.set(21)
        output.versionName.set("0.7.1")
    }
}

// Bundled Latin text recognition works offline without downloading a model on first use.
dependencies { implementation("com.google.mlkit:text-recognition:16.0.1") }

dependencies { androidTestImplementation("androidx.test.uiautomator:uiautomator:2.3.0") }
