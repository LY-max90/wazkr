plugins { id("com.android.application") }

android {
    namespace = "ly.max90.wazkr"
    compileSdk = 35

    defaultConfig {
        applicationId = "ly.max90.wazkr.next"
        minSdk = 23
        targetSdk = 35
        versionCode = 21
        versionName = "1.3.8"
    }

    signingConfigs {
        create("stableDebug") {
            storeFile = file("../signing/debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
    }

    buildTypes {
        getByName("debug") {
            signingConfig = signingConfigs.getByName("stableDebug")
        }
    }
}
