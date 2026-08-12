plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt.android)
    alias(libs.plugins.kotlin.serialization)
}

import java.util.Properties

android {
    namespace = "com.smartbiz.app"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.smartbiz.app"
        minSdk = 26
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        val localPropertiesFile = rootProject.file("local.properties")
        val appLocalPropertiesFile = file("local.properties")
        val localProperties = Properties()
        if (localPropertiesFile.exists()) {
            localProperties.load(localPropertiesFile.inputStream())
        }
        if (appLocalPropertiesFile.exists()) {
            localProperties.load(appLocalPropertiesFile.inputStream())
        }
        
        val supabaseUrl = localProperties.getProperty("SUPABASE_URL") ?: ""
        val supabaseKey = localProperties.getProperty("SUPABASE_ANON_KEY") ?: ""
        val geminiKey = localProperties.getProperty("GEMINI_API_KEY") ?: ""
        val razorpayKey = localProperties.getProperty("RAZORPAY_KEY_ID") ?: "rzp_test_TN9fGkzG8XaXwv"
        val razorpaySecret = localProperties.getProperty("RAZORPAY_KEY_SECRET") ?: "7U1lvHrQTe1GSaxCiKdLzH12"

        buildConfigField("String", "SUPABASE_URL", "\"$supabaseUrl\"")
        buildConfigField("String", "SUPABASE_ANON_KEY", "\"$supabaseKey\"")
        buildConfigField("String", "GEMINI_API_KEY", "\"$geminiKey\"")
        buildConfigField("String", "RAZORPAY_KEY_ID", "\"$razorpayKey\"")
        buildConfigField("String", "RAZORPAY_KEY_SECRET", "\"$razorpaySecret\"")
    }

    buildTypes {
        release {
            isMinifyEnabled = false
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
    kotlinOptions {
        jvmTarget = "17"
    }
    
    buildFeatures {
        compose = true
        buildConfig = true
    }
    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.8"
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    
    // Navigation
    implementation(libs.androidx.navigation.compose)
    
    // ViewModel
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    
    // Hilt
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.androidx.hilt.navigation.compose)
    
    // Coil (Image loading)
    implementation(libs.coil.compose)
    
    // Lottie (Animations)
    implementation(libs.lottie.compose)
    
    // DataStore
    implementation(libs.androidx.datastore.preferences)
    
    // Room
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)
    
    // Serialization
    implementation(libs.kotlinx.serialization.json)

    // Supabase
    implementation(libs.supabase.postgrest.kt)
    implementation(libs.supabase.gotrue.kt)
    implementation(libs.supabase.realtime.kt)
    
    // Ktor Client for Supabase
    implementation(libs.ktor.client.android)
    implementation(libs.ktor.client.logging)
    
    // Google Gemini Generative AI
    implementation(libs.google.generativeai)
    
    // Barcode Scanning
    implementation(libs.zxing.android.embedded)
    
    // Razorpay Payment Gateway SDK
    implementation("com.razorpay:checkout:1.6.38")
}
