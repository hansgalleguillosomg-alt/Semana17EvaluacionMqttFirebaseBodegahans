plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.google.services)
}

android {
    namespace = "com.example.comercializadoraangel"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.comercializadoraangel"
        minSdk = 30
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            optimization {
                enable = false
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation(libs.activity.ktx)
    implementation(libs.appcompat)
    implementation(libs.constraintlayout)
    implementation(libs.material)
    implementation(libs.recyclerview)
    // CU-07: lector de códigos de barras con la cámara (ZXing)
    implementation(libs.zxing.embedded)

    // Unidad III: Firebase Realtime Database (BoM controla la versión de cada librería Firebase)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.database)
    // Unidad III: cliente MQTT Paho (Java puro, sin el servicio Android obsoleto)
    implementation(libs.paho.mqtt)

    testImplementation(libs.junit)
    androidTestImplementation(libs.espresso.core)
    androidTestImplementation(libs.ext.junit)
}