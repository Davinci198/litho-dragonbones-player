plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.kapt")
}

android {
    namespace = "com.davinci.lithodragonbones"
    compileSdk = 34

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
    // Litho codegen (sections / layout specs) via KAPT annotation processing.
    // The processor is forced explicitly via kapt.javacOptions (-processor);
    // the upstream jar's META-INF/services file is comment-only so ServiceLoader
    // discovery would otherwise skip it. Litho has no KSP provider, so KAPT is the
    // correct (and only) codegen path here.
    kapt("com.facebook.litho:litho-processor:0.48.0")

    // --- DragonBones prebuilt AAR (kept in app/libs/) : GPU native renders ---
    implementation(files("libs/dragonbones-release.aar"))
}

kapt {
    correctErrorTypes = true
    arguments {
        arg("litho.useKsp", "false")
    }
    // Force the (correctly present) Litho ComponentsProcessor even though the
    // jar does not register it in META-INF/services. This bypasses ServiceLoader
    // so KAPT invokes it and generates all *Component / *Spec.create() code.
    javacOptions {
        option("-processor", "com.facebook.litho.specmodels.processor.ComponentsProcessor")
    }
}