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
        versionCode = 2
        versionName = "0.2.0"
        // Só celulares arm64, como o S25 FE.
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
