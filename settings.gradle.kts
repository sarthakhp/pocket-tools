pluginManagement { repositories { google(); mavenCentral(); gradlePluginPortal() } }
dependencyResolutionManagement { repositories { google(); mavenCentral() } }
rootProject.name = "pocket-tools"
include(":app", ":ui-kit", ":core", ":tools:video-shrink", ":render")
