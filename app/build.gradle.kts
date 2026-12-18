plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}
android {
    namespace = "io.github.covershift.audioem"
    compileSdk = 35
    buildToolsVersion = "35.0.0"
    defaultConfig {
        applicationId = "io.github.covershift.audioem"
        minSdk = 26
        targetSdk = 34
        versionCode = 13
        versionName = "0.3.0-native-playback"
    }
    buildTypes {
        getByName("debug") { applicationIdSuffix = ".nativeplayback" }
        create("bench") {
            initWith(getByName("debug"))
            applicationIdSuffix = ".bench"
            versionNameSuffix = "-isolated-bench"
            matchingFallbacks += listOf("debug")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}
dependencies {
    implementation("androidx.activity:activity-ktx:1.9.3")
    implementation("androidx.work:work-runtime-ktx:2.9.1")
    testImplementation("junit:junit:4.13.2")
}
