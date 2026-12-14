import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    id("com.google.gms.google-services")
}

val localProperties = Properties()
val localPropertiesFile = rootProject.file("local.properties")

if (localPropertiesFile.exists()) {
    localProperties.load(localPropertiesFile.inputStream())
}

val riotApiKey: String = localProperties.getProperty("RIOT_API_KEY") ?: ""

android {
    namespace = "com.example.gamingteamfinder"
    compileSdk {
        version = release(37)
    }


    defaultConfig {
        applicationId = "com.example.gamingteamfinder"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        buildConfigField("String", "RIOT_API_KEY", "\"$riotApiKey\"")
    }


    buildTypes {

        getByName("debug") {
            buildConfigField(
                "String",
                "OTP_BACKEND_BASE_URL",
                "\"https://gtf-otp-backend.vercel.app\""
            )
        }

        getByName("release") {
            optimization {
                enable = false
            }

            buildConfigField(
                "String",
                "OTP_BACKEND_BASE_URL",
                "\"https://gtf-otp-backend.vercel.app\""
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
        isCoreLibraryDesugaringEnabled = true
    }

    buildFeatures {
        buildConfig = true
    }
}

dependencies {

    implementation("androidx.core:core-splashscreen:1.2.0")
    implementation(platform("com.google.firebase:firebase-bom:34.19.0"))
    implementation("com.google.firebase:firebase-auth")
    implementation("com.google.firebase:firebase-firestore")
    implementation("com.google.firebase:firebase-storage")


    // Firebase App Check
    implementation("com.google.firebase:firebase-appcheck")

    // Android Studio Emulator and debug builds
    debugImplementation("com.google.firebase:firebase-appcheck-debug")

    // Production Android builds
    releaseImplementation("com.google.firebase:firebase-appcheck-playintegrity")

    implementation("androidx.activity:activity-ktx:1.9.3")
    implementation("com.github.bumptech.glide:glide:4.16.0")
    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs:2.1.5")

    implementation(libs.activity.ktx)
    implementation(libs.appcompat)
    implementation(libs.constraintlayout)
    implementation(libs.material)
    implementation(libs.play.services.auth)
    // Google sign-in (Credential Manager)
    implementation(libs.credentials)
    implementation(libs.credentials.play.services.auth)
    implementation(libs.googleid)
    testImplementation(libs.junit)

    androidTestImplementation(libs.espresso.core)
    androidTestImplementation(libs.ext.junit)
}