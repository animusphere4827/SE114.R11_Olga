import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.google.services)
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
        versionCode = 1
        versionName = "1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    buildTypes {
        debug {
            buildConfigField(
                "String",
                "API_BASE_URL",
                "\"${configValue("API_BASE_URL_DEBUG", "https://olga-effrexdwfeh4gbc5.southeastasia-01.azurewebsites.net/api/")}\""
            )
        }
        release {
            optimization { enable = true }
            buildConfigField(
                "String",
                "API_BASE_URL",
                "\"${configValue("API_BASE_URL_RELEASE", "https://olga-effrexdwfeh4gbc5.southeastasia-01.azurewebsites.net/api/")}\""
            )
        }
    }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_11; targetCompatibility = JavaVersion.VERSION_11 }
    buildFeatures { buildConfig = true }
}
dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation("androidx.appcompat:appcompat:1.7.1")
    implementation("com.google.android.material:material:1.13.0")
    implementation("com.github.bumptech.glide:glide:4.16.0")

    // Google Play Services Location (F10 - Quyền vị trí & FusedLocation)
    implementation("com.google.android.gms:play-services-location:21.3.0")

    // Firebase BoM & SDK (Auth & Messaging)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
    implementation(libs.firebase.messaging)

    // Retrofit – gọi REST API
    implementation("com.squareup.retrofit2:retrofit:2.11.0")
    implementation("com.squareup.retrofit2:converter-gson:2.11.0")
    // OkHttp logging
    implementation("com.squareup.okhttp3:logging-interceptor:4.12.0")

    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
}
