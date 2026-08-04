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
    // Litho codegen (sections / layout specs) via KAPT.
    // litho-processor is pre-patched with its ComponentsProcessor registered in
    // META-INF/services so KAPT discovers it (the upstream jar ships that file
    // as comment-only). Uses ServiceLoader discovery instead of KSP (Litho
    // has no KSP provider) — see app/libs/litho-processor-patched.jar.
    kapt(files("libs/litho-processor-patched.jar"))
    // litho-processor's own transitive deps, pulled onto the KAPT processor path.
    kapt("com.facebook.litho:litho-annotations:0.48.0")
    kapt("com.squareup:javapoet:1.13.0")
    kapt("com.google.guava:guava:27.0.1-android")
    kapt("com.google.code.findbugs:jsr305:3.0.1")
    kapt("androidx.annotation:annotation:1.0.0")

    // --- DragonBones prebuilt AAR (kept in app/libs/) : GPU native renders ---
    implementation(files("libs/dragonbones-release.aar"))
}

kapt {
    correctErrorTypes = true
    // Force Litho's ComponentsProcessor even though its jar ships without a
    // ServiceLoader registration (the META-INF/services file is comment-only).
    arguments {
        arg("litho.useKsp", "false")
    }
}