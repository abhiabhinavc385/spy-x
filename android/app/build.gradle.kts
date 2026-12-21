plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.spyx.defence"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.spyx.defence"
        minSdk = 26
        targetSdk = 35
        versionCode = 2
        versionName = "2.0"

        // Demo placeholders only. Never commit a production credential to a public repository.
        buildConfigField("String", "API_BASE_URL", "\"https://YOUR-HTTPS-SERVER\"")
        buildConfigField("String", "API_TOKEN", "\"REPLACE_WITH_DEMO_TOKEN\"")
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        buildConfig = true
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.appcompat:appcompat:1.7.0")
}
