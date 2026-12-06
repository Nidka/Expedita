# iosApp

El proyecto Xcode no se incluye (no se puede generar en Windows). En un Mac:

1. Instalar Xcode y JDK 17+.
2. En Xcode: File > New > Project > iOS App (Swift, SwiftUI), nombre `iosApp`, bundle id `pe.expedita`, guardar en esta carpeta.
3. Añadir una Run Script Phase antes de "Compile Sources":
   `cd "$SRCROOT/.." && ./gradlew :composeApp:embedAndSignAppleFrameworkForXcode`
4. En Build Settings: `Framework Search Paths` = `$(SRCROOT)/../composeApp/build/xcode-frameworks/$(CONFIGURATION)/$(SDK_NAME)`, `Other Linker Flags` = `$(inherited) -framework ComposeApp`, y `User Script Sandboxing` = No.
5. En SwiftUI, envolver `MainViewController()` (de `import ComposeApp`) con un `UIViewControllerRepresentable` y mostrarlo en `ContentView`.

Alternativa: generar el proyecto con el asistente de Kotlin Multiplatform (kmp.jetbrains.com) y copiar su carpeta `iosApp`.
