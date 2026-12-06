plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    // id("com.google.gms.google-services") — added with real google-services.json
}

android {
    namespace = "pk.farmapp"
    compileSdk = 34

    // Fixed release signing (auto-update, user request 2026-12-05): every
    // GitHub build must sign with the SAME key, otherwise the user has to
    // uninstall before each update. The keystore lives in GitHub Secrets
    // (KEYSTORE_BASE64) and is decoded by the workflow into KEYSTORE_FILE.
    // When the env vars are absent (local builds), debug keeps its default
    // debug signing — nothing changes locally.
    val keystoreFile = System.getenv("KEYSTORE_FILE")
    val keystorePassword = System.getenv("KEYSTORE_PASSWORD")
    val keyAlias = System.getenv("KEY_ALIAS")
    val keyPassword = System.getenv("KEY_PASSWORD")
    signingConfigs {
        create("release") {
            if (keystoreFile != null) {
                storeFile = file(keystoreFile)
                storePassword = keystorePassword
                this.keyAlias = keyAlias
                this.keyPassword = keyPassword
            }
        }
    }

    defaultConfig {
        applicationId = "pk.farmapp"
        minSdk = 24
        targetSdk = 34
        // Workflow passes -PversionCode=<GitHub run number> so the installed
        // build's VERSION_CODE matches the release it came from; the in-app
        // updater compares against the latest release's versionCode.
        versionCode = (project.findProperty("versionCode") as String?)?.toIntOrNull() ?: 12
        versionName = "1.2.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        debug {
            // Signed with the fixed release key when the workflow provides
            // it, so updates install over the old app (no uninstall).
            if (keystoreFile != null) signingConfig = signingConfigs.getByName("release")
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.14"
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.06.00")
    implementation(composeBom)
    androidTestImplementation(composeBom)

    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-compose:1.9.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("io.coil-kt:coil-compose:2.7.0")
    // Photo crop (profile / sabzi / farm photos): CanHub Android-Image-Cropper.
    implementation("com.github.CanHub:Android-Image-Cropper:4.3.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.2")
    implementation("androidx.security:security-crypto:1.1.0-alpha06")
    // Fingerprint / face unlock on the PIN screen (v6 BiometricHelper).
    implementation("androidx.biometric:biometric:1.1.0")
    // Firebase (added with real google-services.json):
    // implementation(platform("com.google.firebase:firebase-bom:33.1.2"))
    // implementation("com.google.firebase:firebase-auth-ktx")
    // implementation("com.google.firebase:firebase-firestore-ktx")
    // implementation("com.google.firebase:firebase-storage-ktx")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    // In-app map (osmdroid / OpenStreetMap 6.1.20 — free, no API key, no
    // billing; repo archived Nov 2024, so no future updates are expected).
    implementation("org.osmdroid:osmdroid-android:6.1.20")
    testImplementation("junit:junit:4.13.2")
    // SQLCipher (encrypted local DB) — added when Room schema is finalised
    // implementation("net.zetetic:sqlcipher-android:4.5.4")

    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
