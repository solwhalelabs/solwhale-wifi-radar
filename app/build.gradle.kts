plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.solwhalelabs.wifiradar"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.solwhalelabs.wifiradar"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "1.0.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    val playKeystoreFile = System.getenv("PLAY_KEYSTORE_FILE")
    val playKeystorePassword = System.getenv("PLAY_KEYSTORE_PASSWORD")
    val playKeyAlias = System.getenv("PLAY_KEY_ALIAS")
    val playKeyPassword = System.getenv("PLAY_KEY_PASSWORD")
    val hasPlaySigning = !playKeystoreFile.isNullOrBlank() &&
        !playKeystorePassword.isNullOrBlank() &&
        !playKeyAlias.isNullOrBlank() &&
        !playKeyPassword.isNullOrBlank()

    signingConfigs {
        if (hasPlaySigning) {
            create("release") {
                storeFile = file(playKeystoreFile!!)
                storePassword = playKeystorePassword
                keyAlias = playKeyAlias
                keyPassword = playKeyPassword
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            if (hasPlaySigning) {
                signingConfig = signingConfigs.getByName("release")
            }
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
    }

    testOptions {
        unitTests.isIncludeAndroidResources = false
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.10.01"))
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.browser:browser:1.8.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")

    testImplementation("junit:junit:4.13.2")
}
