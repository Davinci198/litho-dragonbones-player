plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.kapt")
}

android {
    namespace = "com.davinci.lithodragonbones"
    compileSdk = 34

    buildFeatures {
        buildConfig = true
    }

    defaultConfig {
        applicationId = "com.davinci.lithodragonbones"
        minSdk = 26
        targetSdk = 34
        versionCode = 1
        versionName = "1.0.0"

        // KEEP ALL 4 ABIs from the DragonBones prebuilt AAR (no abiFilters).
        // The hybrid demo targets phone + emulator (x86/x86_64) too.
        ndk {
            // Intentionally empty: include arm64-v8a, armeabi-v7a, x86, x86_64
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
        debug {
            isDebuggable = true
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_1_8
        targetCompatibility = JavaVersion.VERSION_1_8
    }
    kotlinOptions {
        jvmTarget = "1.8"
    }

    // Reference the NDK version this project builds against (informational).
    // SDK has NDK 27.0.12077973 installed.
    ndkVersion = "27.0.12077973"
}

dependencies {
    // --- AndroidX ---
    implementation("androidx.appcompat:appcompat:1.6.1")
    implementation("androidx.core:core-ktx:1.12.0")

    // --- Litho (Facebook) : background layout + prefetch, recycled views ---
    implementation("com.facebook.litho:litho-core:0.48.0")
    implementation("com.facebook.litho:litho-widget:0.48.0")
    implementation("com.facebook.soloader:soloader:0.10.5")
    // Litho specs carry @Nullsafe annotations; the processor needs the enum on
    // the (processor) compile classpath to process @MountSpec/@LayoutSpec.
    implementation("com.facebook.infer.annotation:infer-annotation:0.18.0")
    // Litho codegen (sections / layout specs) via KAPT annotation processing.
    // KAPT discovers ComponentsProcessor via ServiceLoader (the jar registers it),
    // so no KSP used and no litho.useKsp arg. Kapt block uses
    // correctErrorTypes + includeCompileClasspath=false.
    kapt("com.facebook.litho:litho-processor:0.48.0")

    // --- DragonBones prebuilt AAR (kept in app/libs/) : GPU native renders ---
    implementation(files("libs/dragonbones-release.aar"))
}

kapt {
    correctErrorTypes = true
    includeCompileClasspath = false
}