plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kmp)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.kotlin.compose)
}
kotlin {
    android {
        namespace = "com.sarthakhp.pockettools.ui"
        compileSdk { version = release(37) { minorApiLevel = 1 } }
        minSdk = 34
        androidResources { enable = true }
    }
    jvm()
    sourceSets {
        commonMain.dependencies {
            api(libs.compose.runtime)
            api(libs.compose.foundation)
            api(libs.compose.material3)
            api(libs.compose.icons)
            implementation(libs.compose.resources)
        }
    }
}
compose.resources { packageOfResClass = "com.sarthakhp.pockettools.ui.res" }
