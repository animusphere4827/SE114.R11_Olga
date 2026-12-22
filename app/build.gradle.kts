import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
}

val localProps = Properties().apply {
    val f = rootProject.file("local.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}
fun configValue(key: String, default: String): String =
    localProps.getProperty(key) ?: System.getenv(key) ?: default

android {
    namespace = "com.example.ophelia_phamrsolone"
    compileSdk = 37
    defaultConfig {
        applicationId = "com.example.ophelia_phamrsolone"
        minSdk = 24
        targetSdk = 35
        val menuName = configValue("MENU_RESTAURANT_NAME", "Kryptchi Seoul")
        buildConfigField("String", "MENU_RESTAURANT_NAME", "\"" + menuName.replace("\\", "\\\\").replace("\"", "\\\"") + "\"")
        buildConfigField("long", "MENU_RESTAURANT_ID", "${configValue("MENU_RESTAURANT_ID", "0").toLong()}L")
        versionCode = 1
        versionName = "1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    buildTypes {
        debug {
            buildConfigField(
                "String",
                "API_BASE_URL",
                "\"${configValue("API_BASE_URL_DEBUG", "https://backend-production-0284fe1d.up.railway.app/api/")}\""
            )
        }
        release {
            optimization { enable = true }
            buildConfigField(
                "String",
                "API_BASE_URL",
                "\"${configValue("API_BASE_URL_RELEASE", "https://backend-production-0284fe1d.up.railway.app/api/")}\""
            )
        }
    }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_11; targetCompatibility = JavaVersion.VERSION_11 }
    buildFeatures {
        buildConfig = true
        compose = true
    }
}
dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation("androidx.appcompat:appcompat:1.7.1")
    implementation("com.github.bumptech.glide:glide:4.16.0")

    // Jetpack Compose UI
    val composeBom = platform("androidx.compose:compose-bom:2026.09.00")
    implementation(composeBom)
    androidTestImplementation(composeBom)
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui-tooling-preview")
    debugImplementation("androidx.compose.ui:ui-tooling")
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-test-manifest")

    // Google Play Services Location (F10 - Quyền vị trí & FusedLocation)
    implementation("com.google.android.gms:play-services-location:21.3.0")

    // Retrofit – gọi REST API
    implementation("com.squareup.retrofit2:retrofit:2.11.0")
    implementation("com.squareup.retrofit2:converter-gson:2.11.0")
    // OkHttp logging
    implementation("com.squareup.okhttp3:logging-interceptor:4.12.0")

    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
}
