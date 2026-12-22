import SwiftUI
import UIKit
import ComposeApp

/// Hosts the shared Compose UI. Compose draws edge to edge and applies safe-area insets itself.
struct ContentView: View {
    var body: some View {
        ComposeView()
            .ignoresSafeArea()
    }
}

private struct ComposeView: UIViewControllerRepresentable {
    func makeUIViewController(context: Context) -> UIViewController {
        MainViewControllerKt.MainViewController()
    }

    // Required by UIViewControllerRepresentable. Compose owns its state, so SwiftUI has nothing to push.
    func updateUIViewController(_ uiViewController: UIViewController, context: Context) {}
}
