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

- JDK 17 o superior (probado con JDK 25) y el wrapper de Gradle 9.5.1 incluido (Android no funciona con 9.6 o posterior).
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
3. `kmp/local.properties` (no se versiona);
4. `../servicios.json`, la conexión publicada que comparte con la web React.

Para usar otra base, por ejemplo en `kmp/local.properties`:

```
EXPEDITA_SUPABASE_URL=https://xxxx.supabase.co
EXPEDITA_SUPABASE_ANON_KEY=eyJ...
```

Con `EXPEDITA_DEMO=si` la app arranca en modo demo (datos ficticios en memoria, guardados en localStorage). La clave anónima es pública por diseño (la protege RLS), pero queda dentro del JavaScript compilado: no uses la `service_role`. En web, `urlRedireccion` (enlaces de correo) se toma de `window.location.origin`.
## Interfaz (fase 2)

Todas las pantallas de la web ya existen en Compose, enlazadas en `Shell.kt` con rutas tipadas (`Rutas.kt`) y el mismo orden, grupos (Día a día, Casos, Estudio) y roles que `navegacion.ts`:

- Navegación: Hoy, Notificaciones, Agenda, Visitas, Ronda CEJ, Expedientes (y ficha), Registrar acción, Escritos, Calculadora, Panel, Reportes, Asistente y Ajustes (solo administradores). Ayuda y Mi cuenta van al pie del menú lateral. En el celular la barra inferior conserva las 4 pestañas y el resto está en «Más secciones».
- Otras rutas: Primeros pasos, Centro de ayuda (con `¿Cómo funciona?` en cada encabezado), Mi cuenta, aviso de privacidad. «Compartir avance» y «Redactar escrito» están en el menú «Más» de la ficha.
- Paquetes: `escritos`, `panel`, `reportes`, `asistente`, `ajustes` (equipo, plazos, importar, exportar, SINOE, Drive, recordatorio, actividad), `cuenta`, `ayuda`, `primerospasos` (guía, recorrido de bienvenida), `avance` y `privacidad`. Helpers comunes en `ui/fase2b`.
- `navegarARuta(path)` (Shell, expuesta como `LocalNavegar`) traduce las direcciones de la web que usan las pantallas («/ajustes?pestana=sinoe», «/ayuda#plazos», «/escritos?exp=…») a rutas tipadas con `rutaDesdePath`.
- Rutas públicas (fuera del Shell, antes del inicio de sesión): `/avance/<token>` (vista del cliente) y `/privacidad`. En web se leen de `location.pathname` (o de un hash `#/…`) al arrancar, así que un enlace compartido abre el avance sin cuenta; el hosting debe servir `index.html` para cualquier ruta. En Android/iOS solo se llega por navegación interna (privacidad desde el acceso y desde «Más»).
- `ui/plataforma`: `guardarArchivo(nombre, mime, bytes): Boolean` (descarga con Blob en web), `origenApp()`, `seleccionarArchivo` y `rutaInicial()`.

### Lectura del CEJ

El CEJ tiene captcha y una barrera contra robots, así que la app no lo consulta por su cuenta. En Ronda CEJ la persona abre el expediente, copia la página (Ctrl+A, Ctrl+C) y la pega:

- `domain/cej/LeerFicha.kt` extrae la cabecera y las actuaciones, y da a cada una una huella estable. **La huella debe ser idéntica a la de `src/domain/cej/leer-ficha.ts`** (ambas apps comparten la base); `CejTest` lo comprueba con valores fijos.
- `application/casosuso/Cej.kt` compara con `movimientos_cej`. La primera lectura es el punto de partida; después, cada acto nuevo del juzgado crea un aviso en Notificaciones, sin plazo.
- Esos avisos se guardan con `origen = manual` y `origen_ref = cej:…`: un valor nuevo en `origen` haría fallar a las apps ya instaladas. `recibido` es el día en que se vio; al definir el plazo se pide la fecha real de notificación.
- Requiere la migración `20261230000000_movimientos_cej.sql`.

### Carga de datos

`ui/Estado.kt` recarga por tablas con `ColaRecargas`: agrupa los avisos de Realtime, no cancela lo que ya está en curso y nunca lee la misma tabla dos veces a la vez. Al volver a la app se refresca todo.

### Solo web por ahora

- Descargar archivos, elegir archivos y los enlaces `/avance/<token>` ya tienen implementación en Android/iOS (ver secciones Android e iOS), pero sin compilar ni probar (sin Android SDK ni Mac en la máquina de desarrollo).
- «Ver en mi calendario…» (`SuscribirCalendario`, menú de la Agenda y `/agenda?suscribir=1`): usa `origenApp()` para armar `<origen>/calendario/<clave>.ics`; en Android/iOS `origenApp()` está vacío (TODO: dominio público configurable). El `.ics` lo sirve el worker existente (`../worker/index.ts`), no la app.

## Android

Módulo `:androidApp` (solo con Android SDK): `./gradlew :androidApp:assembleDebug`.

- Plataforma (`composeApp/src/androidMain`): `guardarArchivo` escribe en `cacheDir/compartir` y abre la hoja de compartir (ACTION_SEND + FileProvider `<applicationId>.fileprovider`); `seleccionarArchivo` usa `OpenDocument` del `activityResultRegistry`. Ambos usan la Activity registrada con `inicializarPlataformaAndroid(activity)` (en `MainActivity.onCreate`; se libera en `onDestroy`).
- Deep links: `https://<dominio público>/avance/<token>` y `/privacidad` (el host sale de `EXPEDITA_URL_PUBLICA`, vía el placeholder de manifiesto `hostPublico`) y `expedita://...` (queda en `enlaceAuthPendiente()`; falta importar la sesión de Supabase desde ese enlace). `rutaInicial()` solo se lee al arrancar la UI.
- `EXPEDITA_URL_PUBLICA` (env, propiedad de Gradle o `local.properties`, p. ej. `https://app.expedita.pe`) se genera en `BuildConfig` y alimenta `origenApp()` en Android e iOS. Vacío: no se arman enlaces compartibles.
- App: nombre «Expedita», icono adaptativo (de `public/icono-*.png`), tema sin barra de acción, edge-to-edge, permiso INTERNET.
- Versión: `EXPEDITA_VERSION_CODE` / `EXPEDITA_VERSION_NAME` (por defecto 1 / 0.1.0).
- Firma de release (sin secretos en el repo), con variables de entorno `EXPEDITA_KEYSTORE` (ruta al .jks), `EXPEDITA_KEYSTORE_PASSWORD`, `EXPEDITA_KEY_ALIAS`, `EXPEDITA_KEY_PASSWORD`; luego `./gradlew :androidApp:assembleRelease` (o `bundleRelease`).

## iOS

Proyecto Xcode generado con XcodeGen (`iosApp/project.yml`). En un Mac: `brew install xcodegen`, `cd kmp/iosApp`, `xcodegen`, `open iosApp.xcodeproj` y Run (detalle en `iosApp/README.md`).

- `guardarArchivo`: archivo temporal + `UIActivityViewController`; `seleccionarArchivo`: `UIDocumentPickerViewController` (iOS 14+, con copia local) con delegado retenido.
- Deep links: Swift llama a `EnlacesIos.shared.abrir(url:)` desde `onOpenURL` (esquema `expedita://`; los universal links requieren Associated Domains).
- Código Android/iOS sin compilar ni probar en la máquina de desarrollo.

## Pendientes cerrados (fase 3, web)

- **Recuperar contraseña / enlaces de correo**: `rutaInicial()` (wasm) devuelve ruta + consulta (+ hash, salvo que traiga `access_token`…) y un `type=recovery` suelto se manda a `/cuenta?recuperar=1`. `App.kt` la lee una vez (`rutaDeArranque`, antes de crear el cliente de Supabase) y el `Shell` la abre al haber sesión (`rutaDeArranquePendiente()`), así `/cuenta?recuperar=1`, `/agenda?suscribir=1`, `/expedientes?nuevo=1`, etc. funcionan como en React. supabase-kt 3.6.0 en wasm ya procesa por sí solo el hash/`?code=` de la URL al iniciar el plugin Auth (`setupPlatform`/`parseSessionFromUrl`/`replaceCurrentUrl`, flujo implícito por defecto, igual que supabase-js con `detectSessionInUrl`), así que no hace falta configurar nada más; `awaitInitialization()` espera a que la sesión esté importada.
- **Leer PDF de la resolución** (Notificaciones → Nueva notificación): igual que React, el PDF (máx. 8 MB) se envía en base64 a la función de Claude (`ia.analizarResolucion`); no se extrae texto en el cliente, así que no hay dependencias npm. Usa `seleccionarArchivo`, por lo que depende de que exista el selector en la plataforma.
- **WhatsApp**: botón «Subir el chat exportado (.txt)» (React solo admite .txt, no .zip).
- **Atajos de teclado** (`ui/Atajos.kt` + `Shell.kt`): `G` y letra (h n a v o e s l p r i c y), `R/N/E/A` para crear, `/` buscar, `?` ayuda, `T` tema, Ctrl/⌘+K. No actúan con un cuadro de diálogo abierto ni mientras un campo de texto consume la tecla. «Atajos» en el menú lateral y en «Más».
- **Tipografía**: Newsreader (títulos), Geist (interfaz) y Geist Mono (números de expediente), fuentes variables SIL OFL en `composeResources/font/` (licencias en `composeResources/files/OFL-*.txt`), definidas en `tema/Tipografia.kt`.
- **Hora de audiencia**: `CampoHora` admite escribir `HH:MM` o elegir con el reloj Material 3 (ícono a la derecha).

## Despliegue web

La salida web es estática (HTML + JS + `.wasm`). Opciones:

1. Construir: `./gradlew :composeApp:prepararDespliegueWeb` deja una carpeta lista en `composeApp/build/despliegue-web` (producción, sin mapas de código; incluye `_headers`, `_redirects`, `manifest.webmanifest` e iconos copiados de `public/`). Se conecta a la base de `servicios.json`. `npm run desplegar -- --kmp` (en la raíz) lo hace todo.
2. **Cloudflare Pages** (sin Worker): `npx wrangler pages deploy kmp/composeApp/build/despliegue-web --project-name expedita-kmp` o subir la carpeta desde el panel. `_redirects` (`/* /index.html 200`) hace que `/avance/<token>` y `/cuenta?recuperar=1` abran la app; `_headers` fija `Content-Type: application/wasm` y la CSP (`script-src 'self' 'wasm-unsafe-eval'`, Supabase y Google Apps Script en `connect-src`). Limitación: sin Worker no existe `/calendario/<clave>.ics`.
3. **Cloudflare Workers** (como la web React, con el calendario .ics): `npx wrangler deploy --config kmp/wrangler.jsonc` desde la raíz del repositorio; reutiliza `worker/index.ts` y sirve la carpeta anterior con SPA fallback.
4. En Supabase → Authentication → URL Configuration, añade el dominio nuevo a *Redirect URLs* (incluye `https://<dominio>/cuenta?recuperar=1`) para que los enlaces de correo vuelvan a la web KMP.

El flujo `.github/workflows/kmp-web.yml` compila la web en cada push a `kmp` (y a mano) y sube la carpeta desplegable como artefacto `expedita-web-kmp`; no despliega ni usa secretos.
