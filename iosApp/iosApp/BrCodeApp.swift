import Shared
import SwiftUI

@main
struct BrCodeApp: App {
    init() {
        IosAppGraph.shared.start()
    }

    var body: some Scene {
        WindowGroup {
            ContentView()
        }
    }
}
