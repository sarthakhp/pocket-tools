plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.compose.hotreload)
    application
}
dependencies {
    implementation(project(":tools:video-shrink"))
    implementation(compose.desktop.currentOs)
}
application { mainClass = "render.RenderKt" }
tasks.named<JavaExec>("run") { workingDir = rootDir }
