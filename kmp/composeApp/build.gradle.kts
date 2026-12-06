import java.util.Properties

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.kotlinSerialization)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

val hasAndroidSdk = gradle.extra["hasAndroidSdk"] as Boolean
if (hasAndroidSdk) apply(plugin = "com.android.library")

// ---------- BuildConfig: conexión a Supabase en tiempo de compilación ----------
// Orden de búsqueda: variable de entorno, propiedad de Gradle (-P / gradle.properties) y kmp/local.properties.
// Si faltan, la app arranca en modo demo (datos ficticios en memoria).
val localProps = Properties().also { p ->
    rootProject.file("local.properties").takeIf { it.exists() }?.inputStream()?.use(p::load)
}

fun configuracion(nombre: String): String =
    (System.getenv(nombre) ?: providers.gradleProperty(nombre).orNull ?: localProps.getProperty(nombre) ?: "").trim()

fun literal(s: String): String = "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"").replace("$", "\\$") + "\""

val generarBuildConfig = tasks.register("generarBuildConfig") {
    val salida = layout.buildDirectory.dir("generated/buildconfig")
    val url = configuracion("EXPEDITA_SUPABASE_URL")
    val clave = configuracion("EXPEDITA_SUPABASE_ANON_KEY")
    inputs.property("url", url)
    inputs.property("clave", clave)
    outputs.dir(salida)
    doLast {
        val f = salida.get().asFile.resolve("pe/expedita/BuildConfig.kt")
        f.parentFile.mkdirs()
        f.writeText(
            """
            package pe.expedita

            /** Generado por Gradle (generarBuildConfig). No editar ni versionar. */
            object BuildConfig {
                const val SUPABASE_URL: String = ${literal(url)}
                const val SUPABASE_ANON_KEY: String = ${literal(clave)}
            }
            """.trimIndent() + "\n",
        )
    }
}

compose.resources {
    packageOfResClass = "pe.expedita.recursos"
    generateResClass = always
}

kotlin {
    @OptIn(org.jetbrains.kotlin.gradle.ExperimentalWasmDsl::class)
    wasmJs {
        outputModuleName = "expedita"
        browser {
            commonWebpackConfig {
                outputFileName = "expedita.js"
            }
        }
        binaries.executable()
    }

    listOf(iosArm64(), iosSimulatorArm64()).forEach {
        it.binaries.framework {
            baseName = "ComposeApp"
            isStatic = true
        }
    }

    if (hasAndroidSdk) androidTarget()

    sourceSets {
        commonMain {
            kotlin.srcDir(generarBuildConfig)
            dependencies {
                implementation(project(":shared"))
                implementation(compose.runtime)
                implementation(libs.compose.foundation)
                implementation(libs.compose.material3)
                implementation(libs.compose.ui)
                implementation(compose.components.resources)
                implementation(libs.navigation.compose)
                implementation(libs.kotlinx.coroutines.core)
                implementation(libs.kotlinx.datetime)
                implementation(libs.kotlinx.serialization.json)
            }
        }
    }
}

if (hasAndroidSdk) {
    extensions.configure<com.android.build.api.dsl.LibraryExtension>("android") {
        namespace = "pe.expedita.compose"
        compileSdk = 36
        defaultConfig { minSdk = 26 }
        compileOptions {
            sourceCompatibility = JavaVersion.VERSION_17
            targetCompatibility = JavaVersion.VERSION_17
        }
    }
}
