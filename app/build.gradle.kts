plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

// Versi aplikasi bisa diisi dari CI: -PversionName=0.1.0 -PversionCode=5
val appVersionName = (findProperty("versionName") as String?) ?: "0.0.1-dev"
val appVersionCode = (findProperty("versionCode") as String?)?.toInt() ?: 1

// Kunci tanda tangan rilis diambil dari variabel lingkungan (GitHub Secrets).
val releaseStoreFile = System.getenv("SIGNING_STORE_FILE")
val hasReleaseSigning = !releaseStoreFile.isNullOrBlank() && file(releaseStoreFile).exists()

android {
    namespace = "com.miftahulkhoiri.catatantoko"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.miftahulkhoiri.catatantoko"
        minSdk = 26
        targetSdk = 36
        versionCode = appVersionCode
        versionName = appVersionName
    }

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = file(releaseStoreFile!!)
                val sandi = System.getenv("SIGNING_STORE_PASSWORD")
                storePassword = sandi
                // Keystore PKCS12 memakai satu sandi untuk store dan kunci,
                // jadi secret KEY_PASSWORD tidak diperlukan.
                keyAlias = System.getenv("SIGNING_KEY_ALIAS")?.trim()?.takeIf { it.isNotEmpty() } ?: "catatantoko"
                keyPassword = sandi
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            // Tanpa keystore rilis, APK tetap ditandatangani dengan kunci debug
            // supaya tetap bisa dipasang di HP untuk uji coba.
            signingConfig = if (hasReleaseSigning) {
                signingConfigs.getByName("release")
            } else {
                signingConfigs.getByName("debug")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    testOptions {
        unitTests.isIncludeAndroidResources = true
    }
    buildFeatures {
        compose = true
    }
}

kotlin {
    jvmToolchain(17)
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.extended)
    implementation(libs.androidx.navigation.compose)

    implementation(libs.androidx.biometric)
    implementation(libs.androidx.fragment.ktx)

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    debugImplementation(libs.androidx.ui.tooling)
    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
}
