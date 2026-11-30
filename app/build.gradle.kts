plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}
android {
    namespace = "br.com.frenchdiag"
    compileSdk = 35
    defaultConfig {
        applicationId = "br.com.frenchdiag"
        minSdk = 23
        targetSdk = 35
        versionCode = 118
        versionName = "3.2.28"
        testInstrumentationRunner = "br.com.frenchdiag.RuntimeCheck"
    }
    buildFeatures { compose = true; buildConfig = true }
    testOptions {
        unitTests.isIncludeAndroidResources = true
        unitTests.all {
            it.maxHeapSize = "1g"
            it.systemProperty("catalogDir", file("src/main/assets/psa").absolutePath)
            it.systemProperty("screenshotDir", file("build/screenshots").absolutePath)
            it.systemProperty("robolectric.dependency.repo.url", "https://repo.maven.apache.org/maven2")
            it.jvmArgs("--add-opens=java.base/java.lang=ALL-UNNAMED", "--add-opens=java.base/java.util=ALL-UNNAMED", "--add-opens=java.base/java.io=ALL-UNNAMED")
        }
    }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
    val previewKey = rootProject.file("signing/preview.keystore")
    if (previewKey.exists()) {
        signingConfigs.create("preview") {
            storeFile = previewKey
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
    }
    // Chave privada opcional (CI via secrets). Sem as variáveis, mantém a assinatura atual para instalar por cima.
    val privateStore = System.getenv("FD_KEYSTORE_FILE")?.let { file(it) }?.takeIf { it.exists() }
    if (privateStore != null) {
        signingConfigs.create("private") {
            storeFile = privateStore
            storePassword = System.getenv("FD_KEYSTORE_PASSWORD")
            keyAlias = System.getenv("FD_KEY_ALIAS")
            keyPassword = System.getenv("FD_KEY_PASSWORD")
        }
    }
    buildTypes {
        debug { if (previewKey.exists()) signingConfig = signingConfigs.getByName("preview") }
        release { isMinifyEnabled = false; isDebuggable = false; if (privateStore != null) signingConfig = signingConfigs.getByName("private") else if (previewKey.exists()) signingConfig = signingConfigs.getByName("preview") }
    }
}
dependencies {
    implementation(project(":vitro"))
    implementation(project(":haze-glass-material3"))
    implementation(project(":haze-blur"))
    implementation("androidx.car.app:app:1.7.0")
    implementation("androidx.car.app:app-projected:1.7.0")
    testImplementation("androidx.car.app:app-testing:1.7.0")
    implementation(platform("androidx.compose:compose-bom:2025.08.01"))
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.9.2")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.9.2")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3:1.4.0-alpha18")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.core:core-ktx:1.16.0")
    debugImplementation("androidx.compose.ui:ui-tooling")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
    testImplementation("org.robolectric:robolectric:4.14.1")
    testImplementation("androidx.compose.ui:ui-test-junit4")
}
