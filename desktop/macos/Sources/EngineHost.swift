import Foundation
import JolpaiKit

/// The one shared Jolpai engine (the same Kotlin engine as the Android keyboard).
/// Loading takes a moment, so it runs in the background; until then Avro still converts
/// with its rules, only without dictionary words.
final class EngineHost {
    static let shared = EngineHost()

    let engine: MacEngine

    /// Where learned words are kept: ~/Library/Application Support/Jolpai.
    static var supportDirectory: URL {
        let base = FileManager.default.urls(for: .applicationSupportDirectory, in: .userDomainMask)[0]
        return base.appendingPathComponent("Jolpai", isDirectory: true)
    }

    private init() {
        let data = Bundle.main.resourceURL!.appendingPathComponent("engine", isDirectory: true).path
        let support = EngineHost.supportDirectory
        try? FileManager.default.createDirectory(at: support, withIntermediateDirectories: true)
        engine = MacEngine(dataDirectory: data, historyFile: support.appendingPathComponent("learned.tsv").path)
        engine.useModel = JolpaiSettings.shared.aiRanking
        engine.learning = JolpaiSettings.shared.learning
        DispatchQueue.global(qos: .userInitiated).async { [engine] in
            let started = Date()
            engine.load()
            NSLog("Jolpai: engine ready in %.2f s", Date().timeIntervalSince(started))
        }
    }
}
