plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}
android {
    namespace = "com.sarthakhp.pockettools"
    compileSdk { version = release(37) { minorApiLevel = 1 } }
    defaultConfig {
        applicationId = "com.sarthakhp.pockettools"
        minSdk = 34
        targetSdk = 36
        versionCode = 1
        versionName = "0.1"
        ndk { abiFilters += "arm64-v8a" }
    }
    signingConfigs {
        create("fixed") {
            storeFile = rootProject.file("keys/pocket-tools.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
    }
    buildTypes {
        // A clone without the private key still builds, with the normal debug key.
        debug { if (rootProject.file("keys/pocket-tools.keystore").exists()) signingConfig = signingConfigs.getByName("fixed") }
    }
}
dependencies {
    implementation(project(":tools:video-shrink"))
    implementation(libs.activity.compose)
    implementation(libs.lifecycle.compose)
    implementation(libs.work)
}
