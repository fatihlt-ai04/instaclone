plugins {
    id("com.android.application")
    kotlin("android")
    id("org.jetbrains.kotlin.plugin.serialization") version "2.2.21"

    id("kotlin-kapt")
}

android {
    namespace = "com.levent.instaclone"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.levent.instaclone"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
    }

    buildFeatures {
        viewBinding = true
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

    // --- Supabase ---
    implementation(platform("io.github.jan-tennert.supabase:bom:3.2.6"))
    implementation("io.github.jan-tennert.supabase:auth-kt")
    implementation("io.github.jan-tennert.supabase:postgrest-kt")
    implementation("io.github.jan-tennert.supabase:storage-kt")
    implementation("io.github.jan-tennert.supabase:realtime-kt")

    implementation("org.jetbrains.kotlinx:kotlinx-datetime:0.4.1")
// --- Glide ---
    implementation("com.github.bumptech.glide:glide:4.16.0")
    kapt("com.github.bumptech.glide:compiler:4.16.0")

    // --- Ktor ---
    implementation("io.ktor:ktor-client-core:3.0.0")
    implementation("io.ktor:ktor-client-android:3.0.0")
    implementation("io.ktor:ktor-client-content-negotiation:3.0.0")
    implementation("io.ktor:ktor-serialization-kotlinx-json:3.0.0")
    implementation("io.ktor:ktor-client-logging:3.0.0")
    implementation("io.ktor:ktor-client-auth:3.0.0")
    implementation("io.ktor:ktor-client-resources:3.0.0")

    // --- Coroutines ---
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.7.3")

    // --- AndroidX ---
    implementation("androidx.core:core-ktx:1.12.0")
    implementation("androidx.appcompat:appcompat:1.6.1")
    implementation("com.google.android.material:material:1.11.0")

    // --- Lifecycle ---
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.6.2")
    implementation("androidx.lifecycle:lifecycle-livedata-ktx:2.6.2")
    implementation(libs.androidx.activity)
    implementation(libs.androidx.constraintlayout)



    implementation("com.github.ZEGOCLOUD:zego_uikit_prebuilt_call_android:3.9.10")
    

// Not: Eğer 'im.zego.express' varsa onu silebilirsin, bu paket her şeyi içerir.     
    implementation("com.google.android.exoplayer:exoplayer:2.19.1") // veya güncel versiyon
    implementation("com.google.android.exoplayer:exoplayer-ui:2.19.1") // PlayerView için bu gerekli!
{


    }


}
