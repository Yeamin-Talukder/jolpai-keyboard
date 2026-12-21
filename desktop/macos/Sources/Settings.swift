import Carbon
import Cocoa
import Combine

/// Jolpai's settings, kept in the user's defaults and applied at once.
final class JolpaiSettings: ObservableObject {
    static let shared = JolpaiSettings()

    enum Layout: String, CaseIterable, Identifiable {
        case avro, bijoy
        var id: String { rawValue }
        var title: String { self == .avro ? "Avro phonetic" : "Bijoy-style" }
        var shortTitle: String { self == .avro ? "Avro" : "Bijoy-style" }
        /// Its keyboard's ID in the input menu (a mode of the Jolpai input method).
        var modeID: String { "\(KeyboardRegistration.bundleID).\(self == .avro ? "Avro" : "Bijoy")" }
    }

    private let defaults = UserDefaults.standard

    @Published var layout: Layout { didSet { defaults.set(layout.rawValue, forKey: "layout") } }

    /// Rank Avro choices with the Bangla AI model reading the sentence.
    @Published var aiRanking: Bool {
        didSet {
            defaults.set(aiRanking, forKey: "aiRanking")
            EngineHost.shared.engine.useModel = aiRanking
        }
    }

    /// Remember picked and typed words.
    @Published var learning: Bool {
        didSet {
            defaults.set(learning, forKey: "learning")
            EngineHost.shared.engine.learning = learning
        }
    }

    /// Show the list of Avro choices under the word (off: the best choice is typed, no list).
    @Published var showChoices: Bool { didSet { defaults.set(showChoices, forKey: "showChoices") } }

    /// The font of the choice list; empty for the default (Kohinoor Bangla).
    @Published var fontName: String { didSet { defaults.set(fontName, forKey: "fontName") } }
    @Published var fontSize: Double { didSet { defaults.set(fontSize, forKey: "fontSize") } }

    private init() {
        defaults.register(defaults: [
            "layout": Layout.avro.rawValue, "aiRanking": true, "learning": true, "showChoices": true,
            "fontName": "", "fontSize": 17.0,
        ])
        layout = Layout(rawValue: defaults.string(forKey: "layout") ?? "") ?? .avro
        aiRanking = defaults.bool(forKey: "aiRanking")
        learning = defaults.bool(forKey: "learning")
        showChoices = defaults.bool(forKey: "showChoices")
        fontName = defaults.string(forKey: "fontName") ?? ""
        fontSize = defaults.double(forKey: "fontSize")
    }

    /// The font for Bangla in the choice list.
    var choiceFont: NSFont {
        let size = CGFloat(fontSize)
        if !fontName.isEmpty, let font = NSFont(name: fontName, size: size) ?? NSFontManager.shared.font(withFamily: fontName, traits: [], weight: 5, size: size) {
            return font
        }
        return NSFont(name: "Kohinoor Bangla", size: size) ?? .systemFont(ofSize: size)
    }

    /// Installed font families that can write Bangla.
    static func banglaFontFamilies() -> [String] {
        NSFontManager.shared.availableFontFamilies.filter { family in
            guard let font = NSFontManager.shared.font(withFamily: family, traits: [], weight: 5, size: 14) else { return false }
            return "কখগআমি".unicodeScalars.allSatisfy { font.coveredCharacterSet.contains($0) }
        }.sorted()
    }
}

/// Jolpai's entry in the Mac's list of keyboards.
enum KeyboardRegistration {
    static let bundleID = "com.yeamin.jolpai.inputmethod.Jolpai"

    private static func sources() -> [TISInputSource] {
        let filter = [kTISPropertyBundleID as String: bundleID] as CFDictionary
        return (TISCreateInputSourceList(filter, true)?.takeRetainedValue() as? [TISInputSource]) ?? []
    }

    private static func isOn(_ source: TISInputSource, _ key: CFString) -> Bool {
        guard let raw = TISGetInputSourceProperty(source, key) else { return false }
        return CFBooleanGetValue(Unmanaged<CFBoolean>.fromOpaque(raw).takeUnretainedValue())
    }

    private static func id(of source: TISInputSource) -> String? {
        guard let raw = TISGetInputSourceProperty(source, kTISPropertyInputSourceID) else { return nil }
        return Unmanaged<CFString>.fromOpaque(raw).takeUnretainedValue() as String
    }

    private static func source(for layout: JolpaiSettings.Layout) -> TISInputSource? {
        sources().first { id(of: $0) == layout.modeID }
    }

    /// True when at least one Jolpai keyboard is in the input menu.
    static var isEnabled: Bool {
        JolpaiSettings.Layout.allCases.contains(where: isShown)
    }

    /// Whether this keyboard (Avro or Bijoy) is in the input menu.
    static func isShown(_ layout: JolpaiSettings.Layout) -> Bool {
        source(for: layout).map { isOn($0, kTISPropertyInputSourceIsEnabled) } ?? false
    }

    /// Adds the keyboard to the input menu or takes it out (one of the two always stays).
    @discardableResult
    static func setShown(_ layout: JolpaiSettings.Layout, _ shown: Bool) -> Bool {
        guard let source = source(for: layout) else { return false }
        if shown {
            if !isOn(source, kTISPropertyInputSourceIsEnabled) {
                // The method itself must be on for its keyboards to be.
                for parent in sources() where id(of: parent) == bundleID { TISEnableInputSource(parent) }
                TISEnableInputSource(source)
            }
        } else {
            let others = JolpaiSettings.Layout.allCases.filter { $0 != layout && isShown($0) }
            guard !others.isEmpty else { return false }
            if isOn(source, kTISPropertyInputSourceIsSelected), let other = others.first { select(other) }
            TISDisableInputSource(source)
        }
        return isShown(layout) == shown
    }

    /// Makes the keyboard the one in use (as choosing it in the input menu does).
    static func select(_ layout: JolpaiSettings.Layout) {
        guard let source = source(for: layout) else { return }
        if !isOn(source, kTISPropertyInputSourceIsEnabled) { setShown(layout, true) }
        TISSelectInputSource(source)
    }

    /// The Jolpai keyboard in use, if it is one of them.
    static func selectedLayout() -> JolpaiSettings.Layout? {
        guard let current = TISCopyCurrentKeyboardInputSource()?.takeRetainedValue(), let mode = id(of: current) else { return nil }
        return layout(forMode: mode)
    }

    static func layout(forMode mode: String) -> JolpaiSettings.Layout? {
        JolpaiSettings.Layout.allCases.first { $0.modeID == mode }
    }

    /// Tells macOS about this copy of Jolpai (after installing or updating it).
    @discardableResult
    static func register(_ app: URL = Bundle.main.bundleURL) -> Bool {
        TISRegisterInputSource(app as CFURL) == noErr
    }

    /// Turns Jolpai on, so it is in the input menu. The person asks for this with a button.
    @discardableResult
    static func enable(_ app: URL = Bundle.main.bundleURL) -> Bool {
        register(app)
        var ok = false
        for source in sources() where TISEnableInputSource(source) == noErr { ok = true }
        return ok && isEnabled
    }

    static func openKeyboardSettings() {
        let urls = ["x-apple.systempreferences:com.apple.Keyboard-Settings.extension",
                    "x-apple.systempreferences:com.apple.preference.keyboard"]
        for string in urls {
            if let url = URL(string: string), NSWorkspace.shared.open(url) { return }
        }
    }
}
