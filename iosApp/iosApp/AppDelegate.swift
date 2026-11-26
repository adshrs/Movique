import UIKit
import ComposeApp

// UIKit (not SwiftUI) entry point, so the Compose host view controller can be the window's root view controller.
// On iOS only the root view controller decides the status bar style; SwiftUI's WindowGroup doesn't forward it.
// SceneDelegate is registered in Info.plist (UIApplicationSceneManifest), which also covers scene sessions that iOS
// restores from before the app switched away from SwiftUI.
@main
class AppDelegate: UIResponder, UIApplicationDelegate {}

class SceneDelegate: UIResponder, UIWindowSceneDelegate {
    var window: UIWindow?

    func scene(
        _ scene: UIScene,
        willConnectTo session: UISceneSession,
        options connectionOptions: UIScene.ConnectionOptions
    ) {
        guard let windowScene = scene as? UIWindowScene else { return }
        let window = UIWindow(windowScene: windowScene)
        window.rootViewController = MainViewControllerKt.MainViewController()
        window.makeKeyAndVisible()
        self.window = window
    }
}
