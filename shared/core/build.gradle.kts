import java.time.Duration

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kmp.library)
    alias(libs.plugins.kotlinx.serialization)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.kover)
    alias(libs.plugins.mokkery)
    alias(libs.plugins.metro)
}

val buildAndroid = project.findProperty("target") == "android" || project.findProperty("target") == null
val buildJvm = project.findProperty("target") == "jvm" || project.findProperty("target") == null
val buildIos = project.findProperty("target") == "ios" || project.findProperty("target") == null

kotlin {

    if (buildAndroid) {
        android {
            namespace = "io.github.smithjustinn.core"
            compileSdk {
                version =
                    release(
                        libs.versions.android.compileSdk
                            .get()
                            .toInt(),
                    ) {
                        minorApiLevel =
                            libs.versions.android.compileSdkMinor
                                .get()
                                .toInt()
                    }
            }
            minSdk =
                libs.versions.android.minSdk
                    .get()
                    .toInt()
            // Required for Compose Multiplatform resources to be properly merged on Android
            androidResources.enable = true
        }
    }

    if (buildJvm) {
        jvm()
    }

    if (buildIos) {
        iosArm64()
        iosSimulatorArm64()
    }

    sourceSets {
        commonMain.dependencies {
            api(libs.kotlinx.coroutines.core)
            api(libs.kotlinx.collections.immutable)
            api(libs.kotlinx.serialization.json)
            implementation(libs.kotlinx.datetime)
            api(libs.kermit)
            api(libs.decompose)
            implementation(libs.compose.runtime)
            implementation(libs.compose.resources)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.bundles.testing)
        }
    }
}

tasks.withType<Test> {
    timeout.set(Duration.ofSeconds(120))
    // -PbalanceReport=<file> makes BalanceReportTest play its full grid and write the report there.
    providers.gradleProperty("balanceReport").orNull?.let { path ->
        systemProperty("balanceReport", rootDir.resolve(path).path)
        timeout.set(Duration.ofMinutes(10))
        outputs.upToDateWhen { false }
    }
}

compose.resources {
    packageOfResClass = "io.github.smithjustinn.resources"
    publicResClass = true
}
