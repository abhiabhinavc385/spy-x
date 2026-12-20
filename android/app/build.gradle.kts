plugins { id("com.android.application"); id("org.jetbrains.kotlin.android") }
android { namespace = "com.spyx.defence"; compileSdk = 35
    defaultConfig { applicationId = "com.spyx.defence"; minSdk = 26; targetSdk = 35; versionCode = 1; versionName = "1.0"
        buildConfigField("String", "API_BASE_URL", "\"https://YOUR-HTTPS-SERVER\"")
        buildConfigField("String", "API_TOKEN", "\"REPLACE_WITH_DEMO_TOKEN\"")
    }
    buildFeatures { buildConfig = true }
}
dependencies { implementation("androidx.core:core-ktx:1.15.0"); implementation("androidx.appcompat:appcompat:1.7.0") }
