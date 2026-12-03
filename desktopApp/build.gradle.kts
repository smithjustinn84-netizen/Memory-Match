// Development-only desktop harness (Compose Hot Reload, hotMcpServer, quick UI preview).
// Not packaged or supported for end users.
plugins {
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.kotlin.jvm)
}

dependencies {
    implementation(project(":sharedUI"))
}

compose.desktop {
    application {
        mainClass = "MainKt"
    }
}
