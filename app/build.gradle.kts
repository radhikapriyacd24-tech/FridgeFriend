plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.ksp)
}

val releaseSigning = listOf(
    providers.environmentVariable("FRIDGEFRIEND_UPLOAD_KEYSTORE_PATH").orNull,
    providers.environmentVariable("FRIDGEFRIEND_UPLOAD_STORE_PASSWORD").orNull,
    providers.environmentVariable("FRIDGEFRIEND_UPLOAD_KEY_ALIAS").orNull,
    providers.environmentVariable("FRIDGEFRIEND_UPLOAD_KEY_PASSWORD").orNull
)
val hasAnyReleaseSigningValue = releaseSigning.any { it != null }
val hasCompleteReleaseSigning = releaseSigning.all { !it.isNullOrBlank() }
if (hasAnyReleaseSigningValue && !hasCompleteReleaseSigning) {
    throw GradleException("Set all four FRIDGEFRIEND_UPLOAD_* variables to sign a release build.")
}

android {
    namespace = "com.example.fridgefriend"

    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.fridgefriend"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner =
            "androidx.test.runner.AndroidJUnitRunner"
    }

    if (hasCompleteReleaseSigning) {
        signingConfigs {
            create("releaseUpload") {
                storeFile = file(releaseSigning[0]!!)
                storePassword = releaseSigning[1]
                keyAlias = releaseSigning[2]
                keyPassword = releaseSigning[3]
            }
        }
        buildTypes {
            release {
                signingConfig = signingConfigs.getByName("releaseUpload")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        mlModelBinding = true
    }
}

dependencies {

    // Android dependencies
    implementation(libs.androidx.activity.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.core.ktx)
    implementation(libs.material)

    // Room Database
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)

    // Lifecycle
    implementation(libs.lifecycle.runtime.ktx)

    // CameraX
    implementation(libs.camera.core)
    implementation(libs.camera.camera2)
    implementation(libs.camera.lifecycle)
    implementation(libs.camera.view)

    // On-device food recognition and EXIF-safe photo rotation
    implementation(libs.exifinterface)
    implementation(libs.litert)

    // Testing
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.test.rules)

    // Expiry Notifications
    implementation(libs.work.runtime.ktx)

}
