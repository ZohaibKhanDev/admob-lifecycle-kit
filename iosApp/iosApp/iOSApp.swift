import SwiftUI
import DemoShared

@main
struct iOSApp: App {
    init() {
        // Give the shared Kotlin kit access to Google's iOS SDKs before any kit is created.
        IosAdKit.shared.install(bridge: GoogleMobileAdsBridge())
    }

    var body: some Scene {
        WindowGroup {
            ComposeView()
                .ignoresSafeArea()
                .background(Color(red: 0.04, green: 0.06, blue: 0.11))
                .preferredColorScheme(.dark)
        }
    }
}

struct ComposeView: UIViewControllerRepresentable {
    func makeUIViewController(context: Context) -> UIViewController {
        MainViewControllerKt.MainViewController()
    }

    func updateUIViewController(_ controller: UIViewController, context: Context) {}
}
