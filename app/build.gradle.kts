plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.gamedex.learnset"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.gamedex.learnset"
        minSdk = 26
        targetSdk = 35
        // The only number to change for a new version. Pushing it to GitHub publishes the update.
        versionName = "2.5"
        // 2.3 becomes 20300 and 2.3.1 becomes 20301, so it always goes up with the version.
        versionCode = versionName!!.split(".").map { it.toInt() }
            .let { it[0] * 10000 + it[1] * 100 + (it.getOrNull(2) ?: 0) }
    }

    signingConfigs {
        // Named outright because GitHub's build machines look for it elsewhere and make a new key each time.
        val myKey = File(System.getProperty("user.home"), ".android/debug.keystore")
        if (myKey.exists()) getByName("debug") {
            storeFile = myKey
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            // Sideload builds need a certificate. The debug keystore signs this APK
            // so it can be installed; it is not a Play Store signing key.
            signingConfig = signingConfigs.getByName("debug")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
    }

    androidResources {
        noCompress += "db"
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.coil.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
