# Expedita KMP

Migración por fases de Expedita (React + Supabase) a Kotlin Multiplatform + Compose Multiplatform. Objetivos: Android, iOS y Web (wasmJs). Sin app de escritorio.

## Módulos

- `:shared` (paquete `pe.expedita`): lógica compartida, arquitectura hexagonal (`domain`, `application`, `infrastructure`). Targets: jvm (solo pruebas), wasmJs, iosArm64, iosSimulatorArm64 y android (condicional). Usa coroutines, datetime, serialization, Ktor y supabase-kt (postgrest, auth, realtime).
- `:composeApp`: UI con Compose Multiplatform (Material 3, navigation-compose con rutas `@Serializable`). `App(urlRedireccion)` en commonMain; `main()` con `ComposeViewport` en wasmJsMain; `MainViewController` en iosMain (framework `ComposeApp`, estático).
- `:androidApp`: aplicación Android (`pe.expedita`, minSdk 26, compileSdk 36). Solo se incluye si hay Android SDK.
- `iosApp/`: instrucciones para crear el proyecto Xcode en un Mac.

## Comandos

```
./gradlew :shared:jvmTest                       # pruebas unitarias rápidas
./gradlew :composeApp:wasmJsBrowserDevelopmentRun   # servidor de desarrollo web
./gradlew :composeApp:wasmJsBrowserDistribution     # build web de producción
./gradlew :androidApp:assembleDebug             # APK (requiere Android SDK)
```

La salida web queda en `composeApp/build/dist/wasmJs/productionExecutable`.

## Requisitos

- JDK 17 o superior (probado con JDK 25) y el wrapper de Gradle 9.9.3 incluido.
- Android: instalar el Android SDK y definir `ANDROID_HOME`/`ANDROID_SDK_ROOT` o `sdk.dir` en `kmp/local.properties`. Sin SDK el build omite Android automáticamente (settings.gradle.kts).
- iOS: requiere un Mac con Xcode; en Windows/Linux los targets iOS se omiten. Ver `iosApp/README.md`.

## Versiones

Kotlin 2.3.21, Compose Multiplatform 1.11.1, AGP 8.13.2, coroutines 1.10.2, datetime 0.7.1, serialization 1.9.0, Ktor 3.4.3, supabase-kt 3.6.0 (las 3.7+ se compilan con Kotlin 2.4 y no son consumibles con 2.3.x) (ver `gradle/libs.versions.toml`).

## Interfaz (fase 1)

Código en `composeApp/src/commonMain/kotlin/pe/expedita/ui`, portado de `src/ui` de la app React:

- `Estado.kt`: `SesionApp` (sesión, como `AppPrivada` de App.tsx) y `EstudioEnVivo` (datos del estudio, como `ProveedorDatos` de contexto.tsx): carga las tablas y se suscribe a `Contenedor.cambios`, de modo que los cambios propios se ven al instante.
- `Shell.kt`: navegación adaptativa (barra inferior bajo 840 dp, `NavigationRail` desde 840 dp) y `NavHost` con rutas tipadas (`Rutas.kt`).
- Pantallas: `acceso/` (correo + contraseña, crear contraseña, crear estudio), `hoy/`, `expedientes/` (lista y ficha), `agenda/`, `registrar/`. Cada una con su estado en una clase con `StateFlow` (`ExpedientesEstado`, `AgendaEstado`, `RegistrarAccionEstado`).
- `tema/`: `ColorScheme` Material 3 claro/oscuro derivado de `src/index.css` más colores propios (`ExpeditaTema.colores`), e iconos vectoriales propios.
- Mascota Michi: `composeResources/drawable/michi_*.webp`.

En modo demo (sin Supabase) la sesión demo entra directo a «Hoy», igual que la app web; el acceso con contraseña solo aparece al conectar Supabase.

## Configuración de Supabase (BuildConfig)

La web lee la conexión en tiempo de compilación: la tarea `generarBuildConfig` de `:composeApp` genera `pe.expedita.BuildConfig` (`SUPABASE_URL`, `SUPABASE_ANON_KEY`) a partir de, en este orden:

1. variables de entorno `EXPEDITA_SUPABASE_URL` y `EXPEDITA_SUPABASE_ANON_KEY`;
2. propiedades de Gradle (`-PEXPEDITA_SUPABASE_URL=...` o `~/.gradle/gradle.properties`);
3. `kmp/local.properties` (no se versiona), por ejemplo:

```
EXPEDITA_SUPABASE_URL=https://xxxx.supabase.co
EXPEDITA_SUPABASE_ANON_KEY=eyJ...
```

Si alguna está vacía, la app arranca en modo demo (datos ficticios en memoria, guardados en localStorage). La clave anónima es pública por diseño (la protege RLS), pero queda dentro del JavaScript compilado: no uses la `service_role`. En web, `urlRedireccion` (enlaces de correo) se toma de `window.location.origin`.
## Interfaz (fase 2)

Todas las pantallas de la web ya existen en Compose, enlazadas en `Shell.kt` con rutas tipadas (`Rutas.kt`) y el mismo orden, grupos (Día a día, Casos, Estudio) y roles que `navegacion.ts`:

- Navegación: Hoy, Notificaciones, Agenda, Visitas, Ronda CEJ, Expedientes (y ficha), Registrar acción, Escritos, Calculadora, Panel, Reportes, Asistente y Ajustes (solo administradores). Ayuda y Mi cuenta van al pie del menú lateral. En el celular la barra inferior conserva las 4 pestañas y el resto está en «Más secciones».
- Otras rutas: Primeros pasos, Centro de ayuda (con `¿Cómo funciona?` en cada encabezado), Mi cuenta, aviso de privacidad. «Compartir avance» y «Redactar escrito» están en el menú «Más» de la ficha.
- Paquetes: `escritos`, `panel`, `reportes`, `asistente`, `ajustes` (equipo, plazos, importar, exportar, SINOE, Drive, recordatorio, actividad), `cuenta`, `ayuda`, `primerospasos` (guía, recorrido de bienvenida), `avance` y `privacidad`. Helpers comunes en `ui/fase2b`.
- `navegarARuta(path)` (Shell, expuesta como `LocalNavegar`) traduce las direcciones de la web que usan las pantallas («/ajustes?pestana=sinoe», «/ayuda#plazos», «/escritos?exp=…») a rutas tipadas con `rutaDesdePath`.
- Rutas públicas (fuera del Shell, antes del inicio de sesión): `/avance/<token>` (vista del cliente) y `/privacidad`. En web se leen de `location.pathname` (o de un hash `#/…`) al arrancar, así que un enlace compartido abre el avance sin cuenta; el hosting debe servir `index.html` para cualquier ruta. En Android/iOS solo se llega por navegación interna (privacidad desde el acceso y desde «Más»).
- `ui/plataforma`: `guardarArchivo(nombre, mime, bytes): Boolean` (descarga con Blob en web), `origenApp()`, `seleccionarArchivo` y `rutaInicial()`.

### Solo web por ahora

- Descargar archivos (Word, CSV, .ics), elegir archivos (importar Excel) y los enlaces `/avance/<token>`: en Android/iOS son `TODO` (hoja de compartir del sistema, selector nativo y dominio público configurable); avisan que no están disponibles.
- «Ver en mi calendario…» (suscripción al calendario de la agenda): pendiente; `/agenda?suscribir=1` abre la Agenda sin el diálogo.
