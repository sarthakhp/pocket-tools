plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kmp)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}
kotlin {
    android {
        namespace = "com.sarthakhp.pockettools.videoshrink"
        compileSdk { version = release(37) { minorApiLevel = 1 } }
        minSdk = 34
    }
    jvm()
    sourceSets {
        commonMain.dependencies {
            api(project(":ui-kit"))
            api(project(":core"))
            implementation(libs.serialization.json)
        }
        jvmTest.dependencies { implementation(kotlin("test")) }
        androidMain.dependencies {
            implementation(libs.media3.transformer)
            implementation(libs.media3.effect)
            implementation(libs.media3.common)
            implementation(libs.media3.exoplayer)
            implementation(libs.media3.ui)
            implementation(libs.activity.compose)
            implementation(libs.work)
            implementation(libs.lifecycle.compose)
        }
    }
}
