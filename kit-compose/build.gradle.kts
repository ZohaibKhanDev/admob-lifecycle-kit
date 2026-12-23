plugins {
    kotlin("multiplatform")
    id("com.android.library")
    kotlin("plugin.compose")
    id("org.jetbrains.compose")
    `maven-publish`
}

kotlin {
    jvmToolchain(17)
    androidTarget { publishLibraryVariants("release") }
    iosArm64()
    iosSimulatorArm64()

    sourceSets {
        commonMain.dependencies {
            api(project(":admob-lifecycle-kit"))
            implementation(compose.runtime)
            implementation(compose.foundation)
            implementation(compose.ui)
        }
        androidMain.dependencies {
            implementation("androidx.lifecycle:lifecycle-runtime-compose:2.9.2")
        }
    }
}

android {
    namespace = "dev.zohaib.adkit.compose"
    compileSdk = 36
    defaultConfig { minSdk = 23 }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
