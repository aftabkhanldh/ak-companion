plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
}

android {
    namespace = "com.aftabkhan.akcompanion"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.aftabkhan.akcompanion"
        minSdk = 26
        targetSdk = 35
        versionCode = 3
        versionName = "1.0.0-ruak"

        vectorDrawables {
            useSupportLibrary = true
        }
    }

    signingConfigs {
        create("persistentDebug") {
            val envPath = System.getenv("RUAK_KEYSTORE_PATH")
            val envStore = envPath?.let { file(it) }?.takeIf { it.exists() }
            val fallbackStore = file("ruak-dev.jks")

            if (envStore != null) {
                storeFile = envStore
                storePassword = System.getenv("RUAK_KEYSTORE_PASSWORD") ?: "ruakdevpass"
                keyAlias = System.getenv("RUAK_KEY_ALIAS") ?: "ruak-dev"
                keyPassword = System.getenv("RUAK_KEY_PASSWORD") ?: "ruakdevpass"
            } else if (fallbackStore.exists()) {
                storeFile = fallbackStore
                storePassword = "ruakdevpass"
                keyAlias = "ruak-dev"
                keyPassword = "ruakdevpass"
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
        debug {
            isMinifyEnabled = false
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
            signingConfig = signingConfigs.getByName("persistentDebug")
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

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.10.01")
    implementation(composeBom)
    androidTestImplementation(composeBom)

    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.6")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.6")
    implementation("androidx.activity:activity-compose:1.9.3")

    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.animation:animation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")

    // Coroutines
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")

    // Local Persistence: Room + DataStore Preferences
    val roomVersion = "2.6.1"
    implementation("androidx.room:room-runtime:$roomVersion")
    implementation("androidx.room:room-ktx:$roomVersion")
    ksp("androidx.room:room-compiler:$roomVersion")
    implementation("androidx.datastore:datastore-preferences:1.1.1")

    // Secure API Key Storage & Biometric Vault Lock
    implementation("androidx.security:security-crypto:1.1.0-alpha06")
    implementation("androidx.biometric:biometric:1.1.0")

    // HTTP Client
    implementation("com.squareup.okhttp3:okhttp:4.12.0")

    debugImplementation("androidx.compose.ui:ui-tooling")
}
