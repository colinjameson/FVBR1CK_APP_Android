// Top-level build file for FVBR1CK Atelier (Android).
// No plugins applied here — modules apply what they need.

plugins {
    id("com.android.application") version "8.5.2" apply false
    id("org.jetbrains.kotlin.android") version "1.9.24" apply false
    // The dedicated Compose plugin (`org.jetbrains.kotlin.plugin.compose`)
    // is a Kotlin 2.0 feature. On Kotlin 1.9.x Compose is configured via
    // `composeOptions { kotlinCompilerExtensionVersion }` in the android block.
    id("org.jetbrains.kotlin.plugin.serialization") version "1.9.24" apply false
    id("com.google.devtools.ksp") version "1.9.24-1.0.20" apply false
}
