import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
}

// GitHub Actions supplies the same debug-certificate keystore used for v1.0.0 (via secrets), so
// published builds stay upgrade-compatible. Local builds fall back to the machine's debug key.
val ciKeystorePath = System.getenv("SHOUJI_KEYSTORE_FILE")
val useCiKeystore = !ciKeystorePath.isNullOrBlank() && file(ciKeystorePath).exists()

android {
    namespace = "com.shouji.notes"
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }
    buildToolsVersion = "37.0.0"
    ndkVersion = "29.0.14206865"

    defaultConfig {
        applicationId = "com.shouji.notes"
        // GlassUI's Android blur pipeline is native to Android 13+ (API 33).
        minSdk = 33
        targetSdk = 37
        versionCode = 5
        versionName = "1.3.0"
        ndk {
            // Phones are arm64; MuMu and most desktop emulators run x86_64.
            abiFilters += listOf("arm64-v8a", "x86_64")
        }
    }

    externalNativeBuild {
        cmake {
            path = file("src/main/cpp/CMakeLists.txt")
            version = "3.22.1"
        }
    }

    signingConfigs {
        if (useCiKeystore) {
            create("release") {
                storeFile = file(ciKeystorePath!!)
                storePassword = System.getenv("SHOUJI_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("SHOUJI_KEY_ALIAS") ?: "androiddebugkey"
                keyPassword = System.getenv("SHOUJI_KEY_PASSWORD") ?: System.getenv("SHOUJI_KEYSTORE_PASSWORD")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            signingConfig = if (useCiKeystore) {
                signingConfigs.getByName("release")
            } else {
                signingConfigs.getByName("debug")
            }
        }
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_21)
    }
}

dependencies {
    implementation("androidx.activity:activity-compose:1.13.1")
    implementation("androidx.core:core-ktx:1.19.1")
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.11.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.11.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.11.0")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.13.0")

    implementation("org.jetbrains.compose.ui:ui:1.13.0")
    implementation("org.jetbrains.compose.foundation:foundation:1.13.0")
    implementation("androidx.compose.material3:material3:1.5.0")

    implementation("top.yukonga.miuix.kmp:miuix-glass-android:0.9.5-07186eb-SNAPSHOT")
    implementation("top.yukonga.miuix.kmp:miuix-blur-android:0.9.5-07186eb-SNAPSHOT")
    implementation("top.yukonga.miuix.kmp:miuix-material-android:0.9.5-07186eb-SNAPSHOT")
    implementation("top.yukonga.miuix.kmp:miuix-ui-android:0.9.5-07186eb-SNAPSHOT")

    testImplementation(kotlin("test-junit"))
    testImplementation("junit:junit:4.13.2")
}
