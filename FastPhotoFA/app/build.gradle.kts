plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}
android {
    namespace = "ir.fastphoto.fa"
    compileSdk = 35
    defaultConfig {
        applicationId = "ir.fastphoto.fa"
        minSdk = 23
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
    }
}
