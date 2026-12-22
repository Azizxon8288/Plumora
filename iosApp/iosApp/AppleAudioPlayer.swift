import AVFoundation
import ComposeApp

/// Plays the game's sounds with AVAudioPlayer; handed to Kotlin as its `AudioPlayer` at start.
///
/// Every effect is decoded and prepared when it loads, in a few copies, so one sound can
/// overlap itself (quick cascades) and playing never waits for the file. The audio session is
/// "ambient": the game follows the silent switch and mixes with music from other apps.
final class AppleAudioPlayer: NSObject, AudioPlayer {
    private var effects: [Int32: [AVAudioPlayer]] = [:]
    private var nextVoice: [Int32: Int] = [:]
    private var music: AVAudioPlayer?

    override init() {
        super.init()
        let session = AVAudioSession.sharedInstance()
        try? session.setCategory(.ambient)
        try? session.setActive(true)
    }

    func loadEffect(sound: Int32, uri: String, voices: Int32) {
        guard let url = fileURL(uri) else { return }
        let copies = (0..<max(Int(voices), 1)).compactMap { _ in try? AVAudioPlayer(contentsOf: url) }
        copies.forEach { $0.prepareToPlay() }
        effects[sound] = copies
    }

    func playEffect(sound: Int32) {
        guard let copies = effects[sound], !copies.isEmpty else { return }
        let index = (nextVoice[sound] ?? 0) % copies.count
        nextVoice[sound] = index + 1
        let player = copies[index]
        player.currentTime = 0
        player.play()
    }

    func stopEffects() {
        for player in effects.values.joined() where player.isPlaying {
            player.stop()
            player.currentTime = 0
            player.prepareToPlay()
        }
    }

    func loadMusic(uri: String, volume: Float) {
        guard let url = fileURL(uri), let player = try? AVAudioPlayer(contentsOf: url) else { return }
        player.numberOfLoops = -1 // AVAudioPlayer loops until stopped
        player.volume = volume
        player.prepareToPlay()
        music = player
    }

    func playMusic() {
        music?.play()
    }

    func pauseMusic() {
        music?.pause()
    }

    /// Resource URIs from Kotlin are `file://` URLs inside the app bundle.
    private func fileURL(_ uri: String) -> URL? {
        if let url = URL(string: uri), url.isFileURL { return url }
        return nil
    }
}
