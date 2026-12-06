import java.util.Properties

plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.kotlinMultiplatform)
}

// Misma búsqueda que :composeApp (env, propiedad de Gradle, kmp/local.properties).
val localProps = Properties().also { p ->
    rootProject.file("local.properties").takeIf { it.exists() }?.inputStream()?.use(p::load)
}

fun configuracion(nombre: String): String =
    (System.getenv(nombre) ?: providers.gradleProperty(nombre).orNull ?: localProps.getProperty(nombre) ?: "").trim()

// Host del dominio público (para el intent-filter de https://<host>/avance/<token>).
// Sin dominio configurado se usa un host inexistente: el filtro queda inerte.
val hostPublico: String = configuracion("EXPEDITA_URL_PUBLICA")
    .removePrefix("https://").removePrefix("http://")
    .substringBefore('/').ifBlank { "enlaces.expedita.invalid" }

kotlin {
    androidTarget()
    sourceSets {
        androidMain.dependencies {
            implementation(project(":composeApp"))
            implementation(project(":shared"))
            implementation(libs.androidx.activity.compose)
        }
    }
}

android {
    namespace = "pe.expedita.android"
    compileSdk = 36
    defaultConfig {
        applicationId = "pe.expedita"
        minSdk = 26
        targetSdk = 36
        versionCode = configuracion("EXPEDITA_VERSION_CODE").toIntOrNull() ?: 1
        versionName = configuracion("EXPEDITA_VERSION_NAME").ifBlank { "0.1.0" }
        manifestPlaceholders["hostPublico"] = hostPublico
    }

    // Firma de release: solo si hay variables de entorno (nada de secretos en el repo).
    //   EXPEDITA_KEYSTORE (ruta al .jks), EXPEDITA_KEYSTORE_PASSWORD, EXPEDITA_KEY_ALIAS, EXPEDITA_KEY_PASSWORD
    val rutaKeystore = System.getenv("EXPEDITA_KEYSTORE").orEmpty()
    signingConfigs {
        if (rutaKeystore.isNotBlank()) {
            create("release") {
                storeFile = file(rutaKeystore)
                storePassword = System.getenv("EXPEDITA_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("EXPEDITA_KEY_ALIAS")
                keyPassword = System.getenv("EXPEDITA_KEY_PASSWORD")
            }
        }
    }
    buildTypes {
        release {
            isMinifyEnabled = false
            if (rutaKeystore.isNotBlank()) signingConfig = signingConfigs.getByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
