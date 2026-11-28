plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// Ditulis oleh workflow kalau pustaka suara (sherpa-onnx) dan model Piper berhasil disiapkan.
val sherpaOn = file("sherpa.enabled").exists()

fun q(s: String): String = "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"") + "\""

android {
    namespace = "com.idzam.layarai"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.idzam.layarai"
        minSdk = 30
        targetSdk = 34
        versionCode = 9
        versionName = "4.2.0"

        ndk { abiFilters += listOf("arm64-v8a") }

        // Diisi dari GitHub Secrets (opsional). Bisa juga diisi di dalam aplikasi.
        val baseUrl = System.getenv("AI_BASE_URL")?.takeIf { it.isNotBlank() } ?: "https://openrouter.ai/api/v1"
        val apiKey = System.getenv("AI_API_KEY") ?: ""
        val model = System.getenv("AI_MODEL")?.takeIf { it.isNotBlank() } ?: "google/gemini-2.5-flash"
        buildConfigField("String", "AI_BASE_URL", q(baseUrl))
        buildConfigField("String", "AI_API_KEY", q(apiKey))
        buildConfigField("String", "AI_MODEL", q(model))
    }

    buildFeatures { buildConfig = true }

    sourceSets {
        getByName("main") {
            // Dua varian NeuralVoice: asli (Piper) atau pengganti kosong kalau pustaka tidak ada.
            java.srcDir(if (sherpaOn) "src/voice-on/kotlin" else "src/voice-off/kotlin")
            if (sherpaOn && file("src/sherpa-api").exists()) java.srcDir("src/sherpa-api")
        }
    }

    androidResources {
        // Model suara tidak dikompres supaya cepat disalin.
        noCompress += listOf("onnx")
    }

    packaging {
        jniLibs {
            // Wajib: binary Stockfish harus diekstrak ke nativeLibraryDir agar bisa dieksekusi
            useLegacyPackaging = true
            keepDebugSymbols += "**/*.so"
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }

    buildTypes {
        release { isMinifyEnabled = false }
    }
}

dependencies {
    if (sherpaOn && file("libs/sherpa-classes.jar").exists()) {
        implementation(files("libs/sherpa-classes.jar"))
    }
}
