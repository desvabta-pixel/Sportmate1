plugins {
    alias(libs.plugins.android.application)
    id("com.google.gms.google-services")
}

android {
    namespace = "com.example.sportmate"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.sportmate"
        minSdk = 26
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
    implementation(libs.appcompat)
    implementation(libs.constraintlayout)
    implementation(libs.material)

    // Firebase: versi library dikelola oleh Firebase BoM
    implementation(platform("com.google.firebase:firebase-bom:35.2.0"))
    implementation("com.google.firebase:firebase-auth")
    implementation("com.google.firebase:firebase-firestore")

    // Upload media chat ke Cloudinary
    implementation("com.squareup.okhttp3:okhttp:4.12.0")

    // Untuk menampilkan foto yang dikirim di chat
    implementation("com.github.bumptech.glide:glide:4.16.0")
}
