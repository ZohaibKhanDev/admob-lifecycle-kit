plugins {
    kotlin("multiplatform")
    id("com.android.library")
    `maven-publish`
}

kotlin {
    jvmToolchain(17)
    androidTarget { publishLibraryVariants("release") }
    iosX64()
    iosArm64()
    iosSimulatorArm64()

    sourceSets {
        commonMain.dependencies {
            api("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.11.0")
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
        androidMain.dependencies {
            api("com.google.android.gms:play-services-ads:24.5.0")
            api("com.google.android.ump:user-messaging-platform:3.2.0")
            api("androidx.activity:activity-ktx:1.10.1")
            api("androidx.lifecycle:lifecycle-process:2.9.2")
            implementation("androidx.startup:startup-runtime:1.2.0")
        }
    }
}

android {
    namespace = "dev.zohaib.adkit"
    compileSdk = 36
    defaultConfig {
        minSdk = 23
        consumerProguardFiles("consumer-rules.pro")
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
