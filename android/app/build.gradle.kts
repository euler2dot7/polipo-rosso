// SPDX-License-Identifier: GPL-3.0-or-later
// No libraries at run time: the app is plain Android + Kotlin, so it stays small and builds on F-Droid.
plugins {
    id("com.android.application")
}

android {
    namespace = "it.euler2dot7.polipo"
    compileSdk = 36

    defaultConfig {
        applicationId = "it.euler2dot7.polipo"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
    }

    // the piano, the voice and the font are in web/assets, shared with the web version and not copied
    sourceSets.getByName("main").assets.srcDirs("../../web/assets")

    // Release signing never comes from the repository: either from the environment (GitHub secrets, or a local
    // shell) or, for the Google Play upload key, from ~/.gradle/gradle.properties (RELEASE_STORE_FILE, ...).
    fun secret(env: String, property: String): String? =
        System.getenv(env) ?: providers.gradleProperty(property).orNull
    val keystore = secret("ANDROID_KEYSTORE", "RELEASE_STORE_FILE")
    if (keystore != null) {
        signingConfigs.create("release") {
            storeFile = file(keystore)
            storePassword = secret("ANDROID_KEYSTORE_PASSWORD", "RELEASE_STORE_PASSWORD")
            keyAlias = secret("ANDROID_KEY_ALIAS", "RELEASE_KEY_ALIAS")
            keyPassword = secret("ANDROID_KEY_PASSWORD", "RELEASE_KEY_PASSWORD")
        }
    }

    buildTypes {
        release {
            if (keystore != null) signingConfig = signingConfigs.getByName("release")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    dependenciesInfo {                 // F-Droid: no signing blob of Google in the APK
        includeInApk = false
        includeInBundle = false
    }
}

dependencies {
    testImplementation("junit:junit:4.13.2")
}
