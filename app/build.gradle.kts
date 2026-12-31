plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
}

val signingPath = System.getenv("LYDICREST_KEYSTORE_PATH")
val signingStorePassword = System.getenv("LYDICREST_STORE_PASSWORD")
val signingKeyAlias = System.getenv("LYDICREST_KEY_ALIAS")
val signingKeyPassword = System.getenv("LYDICREST_KEY_PASSWORD")
val signingValues = listOf(signingPath, signingStorePassword, signingKeyAlias, signingKeyPassword)
val stableSigningConfigured = signingValues.all { !it.isNullOrBlank() }
if (System.getenv("LYDICREST_REQUIRE_STABLE_SIGNING") == "true" && !stableSigningConfigured) {
    throw GradleException("This build requires the stable Lydicrest signing key")
}
if (signingValues.any { !it.isNullOrBlank() } && !stableSigningConfigured) {
    throw GradleException("Stable signing requires all four LYDICREST signing environment variables")
}

android {
    namespace = "com.lydicrest.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.lydicrest.app"
        minSdk = 26
        targetSdk = 36
        versionCode = 19
        versionName = "1.0.0-rc3"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        if (stableSigningConfigured) {
            create("stable") {
                storeFile = file(signingPath!!)
                storePassword = signingStorePassword
                keyAlias = signingKeyAlias
                keyPassword = signingKeyPassword
            }
        }
    }

    buildTypes {
        getByName("debug") {
            if (stableSigningConfigured) signingConfig = signingConfigs.getByName("stable")
        }
        release {
            isMinifyEnabled = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            if (stableSigningConfigured) signingConfig = signingConfigs.getByName("stable")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2025.12.00")
    implementation(composeBom)
    implementation("androidx.compose.animation:animation")
    implementation("androidx.activity:activity-compose:1.11.0")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui-tooling-preview")
    debugImplementation("androidx.compose.ui:ui-tooling")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.9.4")
    implementation("androidx.room:room-runtime:2.8.5")
    implementation("androidx.room:room-ktx:2.8.5")
    ksp("androidx.room:room-compiler:2.8.5")
    testImplementation("junit:junit:4.13.2")
    androidTestImplementation(composeBom)
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    androidTestImplementation("androidx.test:runner:1.6.2")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}
