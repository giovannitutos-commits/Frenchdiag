plugins { id("com.android.library"); id("org.jetbrains.kotlin.android"); id("org.jetbrains.kotlin.plugin.compose") }
android { namespace="io.github.itshedimisawi.vitro"; compileSdk=35; defaultConfig { minSdk=23 }; buildFeatures { compose=true }; compileOptions { sourceCompatibility=JavaVersion.VERSION_17; targetCompatibility=JavaVersion.VERSION_17 }; kotlinOptions { jvmTarget="17" } }
dependencies { api(platform("androidx.compose:compose-bom:2025.08.01")); api("androidx.compose.ui:ui"); api("androidx.compose.foundation:foundation"); testImplementation("junit:junit:4.13.2") }
