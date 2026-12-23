plugins {
    id("com.android.application")
    kotlin("android")
    kotlin("plugin.compose")
}

android {
    namespace = "dev.zohaib.demo"
    compileSdk = 36
    defaultConfig {
        applicationId = "dev.zohaib.demo"
        minSdk = 23
        targetSdk = 36
        versionCode = 3
        versionName = "2.0.0"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures { compose = true }
}

kotlin { jvmToolchain(17) }

dependencies {
    implementation(project(":demo-shared"))
    implementation("androidx.activity:activity-compose:1.10.1")
}
