plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.serialization")
    id("com.google.devtools.ksp")
}

android {
    namespace = "io.xtinct.fvbr1ck"
    compileSdk = 34

    defaultConfig {
        applicationId = "io.xtinct.fvbr1ck"
        minSdk = 26
        targetSdk = 34
        versionCode = 1
        versionName = "0.1.0"
        vectorDrawables { useSupportLibrary = true }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            ndk {
                // Filament ships the same JNI for all four ABIs (~50 MB total).
                // Real phones are arm64; emulators / x86 tablets drop the
                // debug build to < 30 MB.
                abiFilters += listOf("arm64-v8a")
            }
        }
        debug {
            ndk {
                // x86_64 only for emulator testing — the real-phone release
                // build still uses arm64. Cuts debug APK from 100 MB to ~25 MB.
                abiFilters += listOf("x86_64")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
        freeCompilerArgs += listOf(
            "-opt-in=kotlin.RequiresOptIn",
            "-opt-in=androidx.compose.material3.ExperimentalMaterial3Api",
            "-opt-in=androidx.compose.foundation.ExperimentalFoundationApi",
        )
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    composeOptions {
        // Kotlin 1.9.24 ships Compose compiler 1.5.14.
        kotlinCompilerExtensionVersion = "1.5.14"
    }

    packaging {
        resources {
            excludes += setOf(
                "/META-INF/{AL2.0,LGPL2.1}",
                "META-INF/LICENSE*",
                "META-INF/NOTICE*",
                "META-INF/DEPENDENCIES",
            )
        }
    }
}

dependencies {
    // Core Android + lifecycle
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.4")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.4")
    implementation("androidx.activity:activity-compose:1.9.1")

    // Jetpack Compose (BOM keeps versions aligned)
    val composeBom = platform("androidx.compose:compose-bom:2024.06.00")
    implementation(composeBom)
    androidTestImplementation(composeBom)

    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.compose.foundation:foundation")
    debugImplementation("androidx.compose.ui:ui-tooling")

    // Navigation
    implementation("androidx.navigation:navigation-compose:2.7.7")

    // Room (SwiftData equivalent on Android)
    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    ksp("androidx.room:room-compiler:2.6.1")

    // DataStore for preferences
    implementation("androidx.datastore:datastore-preferences:1.1.1")

    // ARCore — Depth API for ToF devices + camera intrinsics for
    // landmark unprojection when there's no depth. `compileOnly` so the
    // classes don't ship inside our APK; the user installs the ARCore
    // APK separately (sideloaded from https://github.com/xtinct/arcore-apk
    // or fetched on first scan). This keeps our APK under 20 MB and
    // makes the app Play-Store-free.
    compileOnly("com.google.ar:core:1.45.0")

    // CameraX feeds the ML Kit pose detector on devices without a ToF
    // sensor (and provides the shared preview surface either way).
    implementation("androidx.camera:camera-core:1.3.4")
    implementation("androidx.camera:camera-camera2:1.3.4")
    implementation("androidx.camera:camera-lifecycle:1.3.4")
    implementation("androidx.camera:camera-view:1.3.4")

    // Google ML Kit — Pose Detection (33-point BlazePose, on-device).
    // The "accurate" variant is what the source imports, so it stays
    // in the runtime classpath. Models download lazily on first use.
    implementation("com.google.mlkit:pose-detection-accurate:18.0.0-beta5")

    // Filament rendering was planned for the 3D avatar but is deferred
    // — none of the source files import Filament yet, and the 19 MB of
    // native libs balloon the APK without a visible feature. Re-add
    // `implementation("com.google.android.filament:filament-android:1.51.6")`
    // when the avatar model lands.

    // Kotlinx serialization for shared data export
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.6.3")

    // Coroutines
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")

    // Coil for async image loading in the wardrobe / swatch grid
    implementation("io.coil-kt:coil-compose:2.6.0")

    // Tests
    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.6.1")
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
}
