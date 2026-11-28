plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.dagger)
    alias(libs.plugins.kotlin.android)
}

android {
    namespace = "com.example.arioonefactor"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.example.arioonefactor"
        minSdk = 24
        targetSdk = 36
        versionCode = 6
        versionName = "1.5.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        val marketApplicationId = "ir.mservices.market"
        val marketBindAddress = "ir.mservices.market.InAppBillingService.BIND"
        manifestPlaceholders.apply {
            this["marketApplicationId"] = marketApplicationId
            this["marketBindAddress"] = marketBindAddress
            this["marketPermission"] = "${marketApplicationId}.BILLING"
        }
        buildConfigField(
            "String",
            "IAB_PUBLIC_KEY",
            "\"MIGfMA0GCSqGSIb3DQEBAQUAA4GNADCBiQKBgQCPtoyxS07q3gE7K3RlTzv0+0wCvLa0TVmcppgkqBHYH1FWOVKEL+tGbjyi/S0Q8txK79o5op1e3T7C9Rnkf1Mr+Aq5wkxaxlKNXgegl8tRJ8PTevGs+uCbhcu2yQ/wQW5bJD+bgPVRNIH+lya9Nz0eSh/PtPqvSk2+XByBkLQwuQIDAQAB\""
        )
    }

    buildFeatures {
        buildConfig = true
    }

    // An explicit CI path is cached; never put a private signing key into the repository.
    signingConfigs.getByName("debug") {
        System.getenv("SOWDA_DEBUG_KEYSTORE")?.let { path ->
            storeFile = file(path)
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
    }

    // Standalone release identity protects installs signed with the unavailable original key.
    signingConfigs.create("stitchRelease") {
        System.getenv("SOWDA_RELEASE_KEYSTORE")?.let { path ->
            storeFile = file(path)
            storePassword = System.getenv("SOWDA_RELEASE_STORE_PASSWORD")
            keyAlias = "sowda-stitch-release"
            keyPassword = System.getenv("SOWDA_RELEASE_STORE_PASSWORD")
        }
    }

    buildTypes {
        debug {
            // Install the test build alongside the user's real accounting app; never require uninstalling it.
            applicationIdSuffix = ".preview3"
            versionNameSuffix = "-preview"
            resValue("string", "app_name", "سودا — آزمایشی ۳")
        }
        release {
            applicationIdSuffix = ".stitch"
            resValue("string", "app_name", "سودا — استیچ")
            isDebuggable = false
            signingConfig = signingConfigs.getByName("stitchRelease")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
    }
    kotlinOptions {
        jvmTarget = "11"
    }

}

dependencies {
    implementation("com.journeyapps:zxing-android-embedded:4.3.0")
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.animation.core)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.runtime)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.compose.material.icons.core)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.navigation.compse)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.hilt.android)
    implementation(libs.hilt.navigation.compose)
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    implementation(libs.coil.compose)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.myket.billing.client)
    implementation(libs.bytebeats.compose)
    implementation(libs.introshowcaseview)
    implementation(libs.persiancalendar)
    implementation(libs.androidx.security.crypto)
    implementation(libs.haze)
    implementation(libs.haze.materials)
    implementation(libs.escpos.thermalprinter.android)
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
    ksp(libs.hilt.compiler)
    ksp(libs.room.compiler)
}
// Persist Room schemas so future upgrades can be reviewed and migration-tested.
ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}
