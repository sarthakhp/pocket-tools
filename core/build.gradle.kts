plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kmp)
}
kotlin {
    android {
        namespace = "com.sarthakhp.pockettools.core"
        compileSdk { version = release(37) { minorApiLevel = 1 } }
        minSdk = 34
    }
    jvm()
    sourceSets {
        commonMain.dependencies { api(libs.coroutines) }
    }
}
