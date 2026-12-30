plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "com.kushalkj.ui.launcher"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.kushalkj.ui.launcher"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "1.0.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
}
