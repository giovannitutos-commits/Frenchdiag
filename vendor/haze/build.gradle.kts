plugins {
 id("com.android.library")
 id("org.jetbrains.kotlin.multiplatform")
 id("org.jetbrains.kotlin.plugin.compose")
}
kotlin {
 androidTarget { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }
 sourceSets {
  commonMain { dependencies {
implementation(project.dependencies.platform("androidx.compose:compose-bom:2025.08.01"))
implementation("androidx.activity:activity-ktx:1.10.1")
implementation("com.google.guava:listenablefuture:9999.0-empty-to-avoid-conflict-with-guava")
implementation("androidx.core:core-ktx:1.16.0")
implementation("androidx.lifecycle:lifecycle-runtime-compose:2.9.2")
implementation("androidx.savedstate:savedstate:1.3.1")
api("androidx.compose.ui:ui:1.9.0")
implementation("androidx.compose.foundation:foundation:1.9.0")
implementation(project(":haze-utils"))
implementation("androidx.collection:collection-ktx:1.5.0")
implementation("androidx.lifecycle:lifecycle-runtime-compose:2.9.2")
implementation("androidx.activity:activity:1.10.1")
  } }
 }
 sourceSets.all { languageSettings.optIn("dev.chrisbanes.haze.InternalHazeApi"); languageSettings.optIn("dev.chrisbanes.haze.ExperimentalHazeApi") }
}
android {
 namespace = "dev.chrisbanes.haze"
 compileSdk = 35
 defaultConfig { minSdk = 23 }
 compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
}
