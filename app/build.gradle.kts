plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.virex.browser"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.virex.browser"
        minSdk = 24
        targetSdk = 34
        versionCode = 2
        versionName = "1.1.0-beta"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            // Ký bằng debug keystore để assembleRelease cài được ngay (chưa phải khóa phát hành thật)
            signingConfig = signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { viewBinding = true }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("com.google.android.material:material:1.12.0")
    implementation("androidx.recyclerview:recyclerview:1.3.2")
    implementation("androidx.webkit:webkit:1.11.0")
}
