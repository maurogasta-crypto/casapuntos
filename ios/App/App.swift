import UIKit

@main
final class App: UIResponder, UIApplicationDelegate {
    var window: UIWindow?
    func application(_ a: UIApplication, didFinishLaunchingWithOptions o: [UIApplication.LaunchOptionsKey: Any]?) -> Bool {
        a.isIdleTimerDisabled = true   // como en Android: la pantalla no se apaga mientras la usan
        let w = UIWindow(frame: UIScreen.main.bounds)
        w.rootViewController = Pantalla(robot: Roli())
        w.makeKeyAndVisible()
        window = w
        return true
    }
}
