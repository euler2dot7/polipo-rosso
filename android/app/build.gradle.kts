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

    buildTypes {
        release {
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
