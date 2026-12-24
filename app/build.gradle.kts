plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "br.app.eiclaude"
    compileSdk = 37

    defaultConfig {
        applicationId = "br.app.eiclaude"
        minSdk = 31
        targetSdk = 36
        versionCode = 3
        versionName = "0.3.0"
        // Só celulares arm64.
        ndk { abiFilters += "arm64-v8a" }
    }

    // Chave própria, fora do git, para um APK novo poder atualizar o anterior. Sem ela, vale a padrão.
    val ownKey = file("debug.keystore")
    if (ownKey.exists()) signingConfigs { getByName("debug") { storeFile = ownKey } }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures { compose = true }

    // Lista português, inglês e espanhol em Configurações → Idioma do app (Android 13+).
    androidResources { generateLocaleConfig = true }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.material3)
    implementation(libs.vosk.android)
    implementation(libs.onnxruntime.android)
    testImplementation(libs.junit)
}
