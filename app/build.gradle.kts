import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

// VERSION is the single version source (x.y.z); the version code derives from it.
val appVersion: String = rootProject.file("VERSION").readText().trim()
val appVersionCode: Int = appVersion.split(".").map(String::toInt)
    .let { (major, minor, patch) -> major * 10_000 + minor * 100 + patch }

// The release key lives outside the repository. Without it the release APK is left unsigned.
val signingFile: File = file("${System.getProperty("user.home")}/.config/openspin/signing.properties")

android {
    namespace = "io.github.corentingc.openspin"
    compileSdk = 37

    defaultConfig {
        applicationId = "io.github.corentingc.openspin"
        minSdk = 28
        targetSdk = 37
        versionCode = appVersionCode
        versionName = appVersion
    }

    if (signingFile.exists()) {
        val signing = Properties().apply { signingFile.inputStream().use(::load) }
        signingConfigs.create("release") {
            storeFile = file(signing.getProperty("storeFile"))
            storePassword = signing.getProperty("password")
            keyAlias = signing.getProperty("keyAlias")
            keyPassword = signing.getProperty("password")
        }
    }

    buildTypes {
        debug { applicationIdSuffix = ".debug" }
        // Not minified: crash reports from the community stay readable.
        release { signingConfig = signingConfigs.findByName("release") }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures { compose = true }
    lint { warningsAsErrors = true; disable += setOf("GradleDependency", "NewerVersionAvailable", "AndroidGradlePluginVersion") }
}

dependencies {
    implementation(project(":protocol"))
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.material3)
    testImplementation(libs.junit)
}
