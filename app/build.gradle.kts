import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

/**
 * Release signing.
 *
 * Put `keystore.properties` next to this repository's root (it is git-ignored) with:
 *
 *     storeFile=release.jks
 *     storePassword=…
 *     keyAlias=…
 *     keyPassword=…
 *
 * or set the same values as environment variables (OPENOBD_KEYSTORE, OPENOBD_STORE_PASSWORD,
 * OPENOBD_KEY_ALIAS, OPENOBD_KEY_PASSWORD) — handy on CI. Without them the project still builds:
 * `assembleDebug` and an unsigned `bundleRelease` both work.
 */
val keystoreProperties = Properties().apply {
    val file = rootProject.file("keystore.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}

fun signingValue(property: String, environment: String): String? =
    (keystoreProperties.getProperty(property) ?: System.getenv(environment))?.trim()?.takeIf { it.isNotEmpty() }

val releaseStoreFile = signingValue("storeFile", "OPENOBD_KEYSTORE")
val hasReleaseSigning = releaseStoreFile != null &&
    signingValue("storePassword", "OPENOBD_STORE_PASSWORD") != null &&
    signingValue("keyAlias", "OPENOBD_KEY_ALIAS") != null &&
    signingValue("keyPassword", "OPENOBD_KEY_PASSWORD") != null

android {
    namespace = "com.leejimin.openobd"
    compileSdk = 35
    buildToolsVersion = "35.0.0"

    defaultConfig {
        applicationId = "com.leejimin.openobd"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"
    }

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = rootProject.file(releaseStoreFile!!)
                storePassword = signingValue("storePassword", "OPENOBD_STORE_PASSWORD")
                keyAlias = signingValue("keyAlias", "OPENOBD_KEY_ALIAS")
                keyPassword = signingValue("keyPassword", "OPENOBD_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        debug {
            isMinifyEnabled = false
        }
        release {
            isMinifyEnabled = false
            if (hasReleaseSigning) signingConfig = signingConfigs.getByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

dependencies {
    // Pure Android SDK + kotlin-stdlib. No AndroidX, no AARs.
    testImplementation("junit:junit:4.13.2")
}
