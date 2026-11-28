plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.autohelper.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.autohelper.app"
        minSdk = 26
        // BİLEREK 28: Android, targetSdk <= 28 olan uygulamaların WiFi'yi (setWifiEnabled)
        // ve Bluetooth'u (enable/disable) doğrudan açıp kapatmasına hâlâ izin veriyor.
        // Daha yeni hedeflerde bu API'ler her zaman başarısız olur. Play Store'a koyulmayacağı için sorun değil.
        targetSdk = 28
        versionCode = 2
        versionName = "1.1"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            // Kolay kurulum için release de debug anahtarıyla imzalanır (sadece kişisel kullanım).
            signingConfig = signingConfigs.getByName("debug")
        }
    }

    lint {
        disable += setOf("ExpiredTargetSdkVersion", "OldTargetApi")
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    val shizuku = "13.1.5"
    implementation("dev.rikka.shizuku:api:$shizuku")
    implementation("dev.rikka.shizuku:provider:$shizuku")
    implementation("com.google.android.gms:play-services-location:21.3.0")
}
