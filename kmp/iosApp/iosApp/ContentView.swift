import SwiftUI
import ComposeApp

/// Envuelve el `UIViewController` de Compose Multiplatform (`MainViewController` en iosMain).
struct ComposeView: UIViewControllerRepresentable {
    func makeUIViewController(context: Context) -> UIViewController {
        MainViewControllerKt.MainViewController()
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Context) {}
}

struct ContentView: View {
    /// Cambia al llegar un enlace público para recrear la UI de Compose (que lee la ruta inicial al arrancar).
    @State private var version = 0

    var body: some View {
        ComposeView()
            .id(version)
            .ignoresSafeArea(.all)
            .onOpenURL { url in
                // Universal links (https://<dominio>/avance/<token>) y esquema expedita://
                if EnlacesIos.shared.abrir(url: url.absoluteString) {
                    version += 1
                }
            }
    }
}
