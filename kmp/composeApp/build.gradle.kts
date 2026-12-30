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
// Orden de búsqueda: variable de entorno, propiedad de Gradle (-P / gradle.properties), kmp/local.properties
// y ../servicios.json (la conexión publicada, compartida con la web React).
// Con EXPEDITA_DEMO=si la app arranca en modo demo (datos ficticios en memoria).
val localProps = Properties().also { p ->
    rootProject.file("local.properties").takeIf { it.exists() }?.inputStream()?.use(p::load)
}

val servicios: Map<*, *> = rootProject.file("../servicios.json").takeIf { it.exists() }
    ?.let { groovy.json.JsonSlurper().parse(it) as Map<*, *> } ?: emptyMap<String, String>()

fun configuracion(nombre: String, publicada: String? = null): String =
    (System.getenv(nombre) ?: providers.gradleProperty(nombre).orNull ?: localProps.getProperty(nombre) ?: publicada?.let { servicios[it] as? String } ?: "").trim()

val demo = configuracion("EXPEDITA_DEMO") == "si"

fun literal(s: String): String = "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"").replace("$", "\\$") + "\""

val generarBuildConfig = tasks.register("generarBuildConfig") {
    val salida = layout.buildDirectory.dir("generated/buildconfig")
    val url = if (demo) "" else configuracion("EXPEDITA_SUPABASE_URL", "supabaseUrl")
    val clave = if (demo) "" else configuracion("EXPEDITA_SUPABASE_ANON_KEY", "supabaseAnonKey")
    val urlPublica = configuracion("EXPEDITA_URL_PUBLICA", "webKmp").trimEnd('/')
    inputs.property("url", url)
    inputs.property("clave", clave)
    inputs.property("urlPublica", urlPublica)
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
                /** Dominio público (p. ej. https://app.expedita.pe) para enlaces /avance/<token> en Android/iOS. */
                const val EXPEDITA_URL_PUBLICA: String = ${literal(urlPublica)}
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
        if (hasAndroidSdk) {
            androidMain.dependencies {
                implementation(libs.androidx.activity.compose)
            }
        }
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

// ---------- Despliegue web: carpeta lista para Cloudflare (Pages o Workers) ----------
// Incluye _headers, _redirects, manifest e iconos (wasmJsMain/resources). Sin mapas de código fuente.
tasks.register<Sync>("prepararDespliegueWeb") {
    group = "distribution"
    description = "Compila la web de producción y la deja en composeApp/build/despliegue-web."
    dependsOn("wasmJsBrowserDistribution")
    from(layout.buildDirectory.dir("dist/wasmJs/productionExecutable"))
    exclude("**/*.map")
    into(layout.buildDirectory.dir("despliegue-web"))
    // El navegador solo descubre los .wasm tras bajar y ejecutar expedita.js: anunciarlos en el HTML los baja en paralelo.
    doLast {
        val indice = destinationDir.resolve("index.html")
        val precargas = destinationDir.listFiles { f -> f.extension == "wasm" }!!.sorted()
            .joinToString("") { "    <link rel=\"preload\" href=\"/${it.name}\" as=\"fetch\" type=\"application/wasm\" crossorigin>\n" }
        indice.writeText(indice.readText().replaceFirst("</head>", precargas + "</head>"))
    }
}
