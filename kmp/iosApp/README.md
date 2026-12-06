# iosApp

Proyecto Xcode generado con [XcodeGen](https://github.com/yonaskolb/XcodeGen) a partir de `project.yml` (el `.xcodeproj` no se versiona). Requiere un Mac con Xcode 15+ y JDK 17+.

## Pasos

```
brew install xcodegen
cd kmp/iosApp
xcodegen
open iosApp.xcodeproj
```

1. En Xcode, selecciona el target `iosApp` > Signing & Capabilities y elige tu Team (o pon `DEVELOPMENT_TEAM` en `project.yml` y repite `xcodegen`).
2. Elige un simulador o dispositivo y pulsa Run. La fase "Compilar framework Kotlin (ComposeApp)" ejecuta `./gradlew :composeApp:embedAndSignAppleFrameworkForXcode`, que compila el framework estático `ComposeApp` en `composeApp/build/xcode-frameworks/`.
3. Para el Supabase real, define `EXPEDITA_SUPABASE_URL`, `EXPEDITA_SUPABASE_ANON_KEY` y `EXPEDITA_URL_PUBLICA` en `kmp/local.properties` (Xcode no hereda las variables de tu shell). Sin ellas la app corre en modo demo.

Si Xcode no encuentra `java`, define `JAVA_HOME` en `~/.gradle/gradle.properties` (`org.gradle.java.home=/ruta/al/jdk`).

## Archivos

- `iosApp/iOSApp.swift`, `iosApp/ContentView.swift`: SwiftUI; `ComposeView` envuelve `MainViewController()` (iosMain) con `UIViewControllerRepresentable`.
- `iosApp/Info.plist`: nombre "Expedita", esquema URL `expedita://`, `CADisableMinimumFrameDurationOnPhone` (requerido por Compose).
- `iosApp/Assets.xcassets`: icono de la app.

## Enlaces (deep links)

- `ContentView` llama a `EnlacesIos.shared.abrir(url:)` (Kotlin, `iosMain/.../EnlacesIos.kt`) en `onOpenURL`. Reconoce `https://<dominio>/avance/<token>` y `/privacidad` (los guarda como ruta inicial y recrea la vista) y `expedita://...` (se guarda en `EnlacesIos.shared.enlaceAuth` para importar la sesión de Supabase).
- Para universal links hay que añadir la capacidad Associated Domains (`applinks:<dominio>`) en Signing & Capabilities y servir `/.well-known/apple-app-site-association` en el dominio público; requiere una cuenta de desarrollador de pago. El esquema `expedita://` funciona sin eso.
