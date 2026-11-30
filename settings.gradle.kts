pluginManagement { resolutionStrategy { eachPlugin { if (requested.id.id.startsWith("com.android.")) useModule("com.android.tools.build:gradle:8.9.2"); if (requested.id.id == "org.jetbrains.kotlin.multiplatform") useModule("org.jetbrains.kotlin:kotlin-gradle-plugin:2.1.21") } }; repositories { google(); mavenCentral(); gradlePluginPortal() } }
dependencyResolutionManagement { repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS); repositories { google(); mavenCentral() } }
rootProject.name = "FrenchDiag"
include(":app")

include(":haze-utils"); project(":haze-utils").projectDir = file("vendor/haze-utils")

include(":haze"); project(":haze").projectDir = file("vendor/haze")

include(":haze-glass"); project(":haze-glass").projectDir = file("vendor/haze-glass")

include(":haze-glass-material3"); project(":haze-glass-material3").projectDir = file("vendor/haze-glass-material3")

include(":haze-blur"); project(":haze-blur").projectDir = file("vendor/haze-blur")

include(":vitro"); project(":vitro").projectDir = file("vendor/vitro")
