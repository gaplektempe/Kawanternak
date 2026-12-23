plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
}

android {
    namespace = "id.kawanternak.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "id.kawanternak.app"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }
    }

    // Export schema JSONs into app/schemas/ for Frozen Core migration verification
    sourceSets {
        getByName("androidTest").assets.srcDir("$projectDir/schemas")
    }

    signingConfigs {
        create("release") {
            val keystorePath = System.getenv("KEYSTORE_FILE")
            if (!keystorePath.isNullOrBlank() && file(keystorePath).exists()) {
                storeFile = file(keystorePath)
                storePassword = System.getenv("KEYSTORE_PASSWORD")
                keyAlias = System.getenv("KEY_ALIAS")
                keyPassword = System.getenv("KEY_PASSWORD")
            }
        }
    }

    flavorDimensions += "edition"
    productFlavors {
        create("pribadi") {
            dimension = "edition"
            // Pisahkan ID agar APK pribadi tidak bentrok dengan rilis Play Store bila dipasang bersamaan.
            // Hapus applicationIdSuffix jika Anda hanya memakai satu paket.
            applicationIdSuffix = ".pribadi"
            versionNameSuffix = "-pribadi"
            buildConfigField("boolean", "ENABLE_ADS", "false")
            buildConfigField("String", "ADMOB_BANNER_ID", "\"\"")
            buildConfigField("String", "ADMOB_NATIVE_ID", "\"\"")
            buildConfigField("String", "ADMOB_REWARDED_ID", "\"\"")
            resValue("string", "app_name_variant", "Kawan Ternak (Pribadi)")
        }
        create("publik") {
            dimension = "edition"
            buildConfigField("boolean", "ENABLE_ADS", "true")
            // WAJIB pakai Google Test Ad Unit ID selama tahap pengembangan!
            // Ganti lewat GitHub Secrets / env var saat rilis produksi ke Google Play.
            val bannerId = System.getenv("ADMOB_BANNER_ID")
                ?: "ca-app-pub-3940256099942544/9214589741"
            val nativeId = System.getenv("ADMOB_NATIVE_ID")
                ?: "ca-app-pub-3940256099942544/2247696110"
            val rewardedId = System.getenv("ADMOB_REWARDED_ID")
                ?: "ca-app-pub-3940256099942544/5224354917"
            val appId = System.getenv("ADMOB_APP_ID")
                ?: "ca-app-pub-3940256099942544~3347511713"
            buildConfigField("String", "ADMOB_BANNER_ID", "\"$bannerId\"")
            buildConfigField("String", "ADMOB_NATIVE_ID", "\"$nativeId\"")
            buildConfigField("String", "ADMOB_REWARDED_ID", "\"$rewardedId\"")
            manifestPlaceholders["admobAppId"] = appId
            resValue("string", "app_name_variant", "Kawan Ternak")
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            val ks = signingConfigs.getByName("release")
            if (ks.storeFile != null) {
                signingConfig = ks
            }
        }
        debug {
            isDebuggable = true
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
        buildConfig = true
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
    arg("room.incremental", "true")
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
    debugImplementation(libs.androidx.ui.tooling)

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    implementation(libs.androidx.datastore.preferences)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.okhttp)

    implementation(libs.androidx.camera.core)
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.androidx.camera.view)
    implementation(libs.mlkit.barcode.scanning)

    // SDK Iklan HANYA masuk ke flavor publik — flavor pribadi 100% bebas SDK iklan!
    "publikImplementation"(libs.google.play.services.ads)
    // Ekspos Guava/ListenableFuture ke compile classpath flavor publik untuk CameraX
    "publikImplementation"("com.google.guava:guava:31.1-android")

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(libs.androidx.room.testing)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.runner)
}
