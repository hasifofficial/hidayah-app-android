plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.room)
}

// Firebase Crashlytics needs app/google-services.json (from the Firebase console; not committed).
// Without it, debug builds still work but report nothing, and release builds stop, so nothing
// reaches the Play Store without crash reporting.
val hasFirebaseConfig = file("google-services.json").exists()
if (hasFirebaseConfig) {
    apply(plugin = libs.plugins.google.services.get().pluginId)
    apply(plugin = libs.plugins.firebase.crashlytics.get().pluginId)
} else {
    logger.warn("app/google-services.json is missing: Crashlytics is off for this build.")
}

android {
    namespace = "com.hasifofficial.hidayah"
    compileSdk {
        version = release(37) { minorApiLevel = 1 }
    }

    defaultConfig {
        applicationId = "com.hasifofficial.hidayah"
        minSdk = 26
        targetSdk = 37
        versionCode = 10
        versionName = "1.2.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    androidResources {
        // Mushaf pages are already-compressed PNGs.
        noCompress += "png"
        // The Mushaf page fonts are stored deflated already.
        noCompress += "deflate"
        // Lists English, Malay and Indonesian (from res/resources.properties and the values-
        // folders) so Android 13+ offers a per-app language in Settings.
        generateLocaleConfig = true
    }
}

tasks.configureEach {
    if (name == "preReleaseBuild" && !hasFirebaseConfig) {
        doFirst { throw GradleException("Release builds need app/google-services.json for Crashlytics.") }
    }
}

room {
    // Every schema version is exported and committed, so migrations can be written and checked.
    schemaDirectory("$projectDir/schemas")
}

dependencies {
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.crashlytics)
    // Firebase pulls in Fragment 1.1, too old for registerForActivityResult (lint fails release builds).
    implementation(libs.androidx.fragment)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.process)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.viewmodel.navigation3)
    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.navigation3.ui)

    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.graphics)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.compose.foundation)
    implementation(libs.compose.material3)
    implementation(libs.compose.material3.window.size)
    implementation(libs.compose.material3.adaptive.navigation.suite)
    implementation(libs.compose.material.icons.extended)
    debugImplementation(libs.compose.ui.tooling)

    implementation(libs.kotlinx.serialization.json)

    implementation(libs.glance.appwidget)

    // Qibla in AR. Optional: the app installs and runs without Google Play Services for AR.
    implementation(libs.arcore)

    implementation(libs.room.runtime)
    ksp(libs.room.compiler)
}
