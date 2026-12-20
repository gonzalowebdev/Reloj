plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// El CI pasa -Pvcode=<número de build> para que cada APK sea una versión mayor y se pueda instalar encima.
val vCode = (project.findProperty("vcode") as String?)?.toIntOrNull() ?: 1

android {
    namespace = "com.gonzalowebdev.reloj"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.gonzalowebdev.reloj"
        minSdk = 26
        targetSdk = 35
        versionCode = vCode
        versionName = "1.0.$vCode"
    }

    signingConfigs {
        create("release") {
            val ks = file("release.jks")
            if (ks.exists()) {
                storeFile = ks
                storePassword = System.getenv("KS_PASS")
                keyAlias = System.getenv("KS_ALIAS") ?: "reloj"
                keyPassword = System.getenv("KS_PASS")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.getByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
}
