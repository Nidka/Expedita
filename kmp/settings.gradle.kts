rootProject.name = "expedita"
enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

pluginManagement {
    repositories {
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositories {
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        mavenCentral()
    }
}

// El Android SDK es opcional: sin él solo se configuran jvm/wasmJs/iOS.
val hasAndroidSdk: Boolean = run {
    val env = System.getenv("ANDROID_HOME") ?: System.getenv("ANDROID_SDK_ROOT")
    val local = file("local.properties").takeIf { it.exists() }?.let { f ->
        java.util.Properties().also { p -> f.inputStream().use(p::load) }.getProperty("sdk.dir")
    }
    !env.isNullOrBlank() || !local.isNullOrBlank()
}
gradle.extra["hasAndroidSdk"] = hasAndroidSdk
println("Expedita: Android SDK ${if (hasAndroidSdk) "detectado" else "no detectado (se omite Android)"}")

include(":shared")
include(":composeApp")
if (hasAndroidSdk) include(":androidApp")
