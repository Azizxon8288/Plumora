import SwiftUI
import ComposeApp

@main
struct iOSApp: App {
    init() {
        // Services built on Apple's and Google's frameworks are written in Swift and handed to Kotlin here.
        let adUnits = AppleAdUnits.fromInfoPlist()
        IosDependenciesKt.startDependencies(
            audioPlayer: AppleAudioPlayer(),
            haptics: AppleHaptics(),
            adPlatform: AppleAdPlatform(units: adUnits),
            bannerFactory: AppleBannerFactory(unitID: adUnits.banner)
        )
    }

    var body: some Scene {
        WindowGroup {
            ContentView()
        }
    }
}
