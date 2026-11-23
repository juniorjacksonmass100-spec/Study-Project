import AVFoundation
import Foundation

@MainActor
final class SoundPlayerService: ObservableObject {
    static let shared = SoundPlayerService()

    @Published var currentlyPlayingKey: String?
    private var player: AVAudioPlayer?

    func playSound(key: String) {
        stop()
        guard let url = Bundle.main.url(forResource: key, withExtension: "wav") else {
            return
        }
        do {
            try AVAudioSession.sharedInstance().setCategory(.ambient, mode: .default)
            try AVAudioSession.sharedInstance().setActive(true)
            let audioPlayer = try AVAudioPlayer(contentsOf: url)
            audioPlayer.prepareToPlay()
            audioPlayer.play()
            self.player = audioPlayer
            self.currentlyPlayingKey = key
            let duration = audioPlayer.duration
            Task { [weak self] in
                try? await Task.sleep(nanoseconds: UInt64((duration + 0.1) * 1_000_000_000))
                if self?.currentlyPlayingKey == key {
                    self?.currentlyPlayingKey = nil
                }
            }
        } catch {
            currentlyPlayingKey = nil
        }
    }

    func stop() {
        player?.stop()
        player = nil
        currentlyPlayingKey = nil
    }
}
