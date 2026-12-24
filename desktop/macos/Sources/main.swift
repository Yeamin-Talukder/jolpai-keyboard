import Cocoa
import JolpaiKit
import SwiftUI
import InputMethodKit

// Jolpai for Mac: a Bangla input method (Avro phonetic and Bijoy) for every app.
// macOS starts this app itself when the keyboard is chosen in the input menu.

// `Jolpai --selftest`: checks the bundled engine and data from Terminal, then quits.
if CommandLine.arguments.contains("--selftest") {
    let data = Bundle.main.resourceURL!.appendingPathComponent("engine").path
    let engine = MacEngine(dataDirectory: data, historyFile: nil)
    let started = Date()
    engine.load()
    print(String(format: "loaded in %.2f s, ready: %@", Date().timeIntervalSince(started), engine.isReady ? "yes" : "no"))
    for (term, before) in [("ami", ""), ("bangla", ""), ("bhalo", "আমি "), ("valobashi", "তোমাকে "), ("kotha", "")] {
        let r = engine.avro(term: term, textBefore: before)
        print("avro \(term) → \(r.selectedText)   [\(r.candidates.prefix(5).joined(separator: ", "))]")
    }
    // Number keys: typed word, choices, highlighted one, key → the choice picked (nil: the key is typed).
    let numberKeys: [(String, Int, Int, Character, Int?)] = [
        ("kotha", 5, 0, "1", 0), ("kotha", 5, 0, "5", 4), ("kotha", 5, 0, "6", nil), ("kotha", 5, 0, "0", nil),
        ("kotha", 12, 11, "1", 3), ("kotha", 12, 11, "9", 11), ("12", 1, 0, "1", nil), ("kotha", 5, 0, "!", nil),
    ]
    let numbersRight = numberKeys.allSatisfy { typed, count, selected, key, want in
        CandidatePanel.choice(forKey: key, typed: typed, count: count, selected: selected) == want
    }
    print("number keys: \(numbersRight ? "ok" : "WRONG")")
    var text = ""
    for key in "djYs" {
        if let edit = engine.bijoy(textBefore: text, key: String(key)) {
            text = String(text.utf16.dropLast(Int(edit.deleteBefore))) ?? text
            text += edit.insert
        }
    }
    print("bijoy djYs → \(text)")
    print("next after আমি: \(engine.nextWords(textBefore: "আমি ", limit: 3).joined(separator: ", "))")
    exit(engine.isReady && numbersRight ? 0 : 1)
}

// `Jolpai --snapshot <folder>`: draws each page of the Jolpai window to a PNG (for checking the
// design and for the README), then quits.
if let i = CommandLine.arguments.firstIndex(of: "--snapshot"), i + 1 < CommandLine.arguments.count {
    let folder = URL(fileURLWithPath: CommandLine.arguments[i + 1], isDirectory: true)
    try? FileManager.default.createDirectory(at: folder, withIntermediateDirectories: true)
    EngineHost.shared.engine.load()
    _ = NSApplication.shared
    Motion.reduced = true // draw pages as they end up, not mid-animation
    for page in JolpaiPage.allCases {
        JolpaiNavigation.shared.go(page)
        let view = NSHostingView(rootView: JolpaiRootView())
        let tall = CommandLine.arguments.contains("--tall") // the whole page, not just the first screen
        view.frame = NSRect(x: 0, y: 0, width: JolpaiWindowController.Layout.width, height: tall ? 1500 : JolpaiWindowController.Layout.height)
        view.appearance = NSAppearance(named: CommandLine.arguments.contains("--dark") ? .darkAqua : .aqua)
        let window = NSWindow(contentRect: view.frame, styleMask: [.borderless], backing: .buffered, defer: false)
        window.contentView = view
        view.layoutSubtreeIfNeeded()
        RunLoop.main.run(until: Date().addingTimeInterval(0.5))
        view.layoutSubtreeIfNeeded()
        view.display()
        guard let rep = view.bitmapImageRepForCachingDisplay(in: view.bounds) else { continue }
        view.cacheDisplay(in: view.bounds, to: rep)
        try? rep.representation(using: .png, properties: [:])?.write(to: folder.appendingPathComponent("\(page.rawValue).png"))
    }
    let installer = NSHostingView(rootView: InstallerView())
    installer.frame = NSRect(x: 0, y: 0, width: 520, height: 440)
    let holder = NSWindow(contentRect: installer.frame, styleMask: [.borderless], backing: .buffered, defer: false)
    holder.contentView = installer
    installer.appearance = NSAppearance(named: .aqua)
    installer.layoutSubtreeIfNeeded()
    RunLoop.main.run(until: Date().addingTimeInterval(0.6))
    installer.layoutSubtreeIfNeeded()
    installer.display()
    if let rep = installer.bitmapImageRepForCachingDisplay(in: installer.bounds) {
        installer.cacheDisplay(in: installer.bounds, to: rep)
        try? rep.representation(using: .png, properties: [:])?.write(to: folder.appendingPathComponent("installer.png"))
    }
    print("pages drawn to \(folder.path)")
    exit(0)
}

// `Jolpai --install`: what the installer's Install button does, from Terminal (build.sh uses it).
if CommandLine.arguments.contains("--install") {
    do {
        try Installer.install()
        if KeyboardRegistration.enable(Installer.installedURL) {
            Installer.removeFinishTask()
            print("installed and turned on")
        } else {
            Installer.scheduleFinishAtLogin()
            print("installed; log out and back in once and Jolpai turns itself on")
        }
        exit(0)
    } catch {
        print("could not install: \(error.localizedDescription)")
        exit(1)
    }
}

// `Jolpai --register`: tells macOS about this copy (build.sh --install runs it), then quits.
if CommandLine.arguments.contains("--register") {
    let ok = KeyboardRegistration.register()
    print(ok ? "registered" : "could not register")
    exit(ok ? 0 : 1)
}

// Opened from anywhere but ~/Library/Input Methods: the installer, not the keyboard.
if !Installer.isInstalledCopy && !CommandLine.arguments.contains("--keyboard-here") {
    final class InstallerDelegate: NSObject, NSApplicationDelegate {
        lazy var controller = InstallerWindowController()
        func applicationDidFinishLaunching(_ notification: Notification) {
            // The same build is already installed: nothing to install, show Jolpai itself.
            if Installer.isSameAsInstalled {
                Installer.openInstalled()
                return
            }
            NSApp.activate(ignoringOtherApps: true)
            controller.showWindow(nil)
        }
        func applicationShouldTerminateAfterLastWindowClosed(_ sender: NSApplication) -> Bool { true }
        func applicationWillTerminate(_ notification: Notification) { Installer.forgetThisCopy() }
    }
    let app = NSApplication.shared
    let delegate = InstallerDelegate()
    app.delegate = delegate
    app.setActivationPolicy(.regular)
    withExtendedLifetime(delegate) { app.run() }
    exit(0)
}

// After the installer asked to log out and back in: turn Jolpai on now, once.
let finishingSetup = CommandLine.arguments.contains("--finish-setup")
if finishingSetup {
    Installer.removeFinishTask()
    KeyboardRegistration.enable()
}

guard let connectionName = Bundle.main.infoDictionary?["InputMethodConnectionName"] as? String,
      let server = IMKServer(name: connectionName, bundleIdentifier: Bundle.main.bundleIdentifier)
else {
    NSLog("Jolpai: could not start the input method server")
    exit(1)
}

/// Opens the Jolpai window when the person opens the app (not when macOS starts it for typing).
final class AppDelegate: NSObject, NSApplicationDelegate {
    func applicationDidFinishLaunching(_ notification: Notification) {
        let defaults = UserDefaults.standard
        // First start, or opened by the person (Finder, Spotlight, Launchpad): show the window.
        // macOS starts the keyboard for typing in the background, without these.
        let openedByPerson = NSAppleEventManager.shared().currentAppleEvent?.eventID == kAEOpenApplication
            && NSWorkspace.shared.frontmostApplication?.processIdentifier == ProcessInfo.processInfo.processIdentifier
        let asked = CommandLine.arguments.contains("--welcome") || finishingSetup
        if !defaults.bool(forKey: "welcomeShown") || openedByPerson || asked {
            defaults.set(true, forKey: "welcomeShown")
            JolpaiWindowController.shared.open(.welcome)
        }
    }

    override init() {
        super.init()
        // Another copy of Jolpai (Downloads, the build folder) asks the installed one to show itself.
        DistributedNotificationCenter.default().addObserver(forName: Installer.openWindowNotification, object: nil, queue: .main) { _ in
            JolpaiWindowController.shared.open()
        }
    }

    /// Opening the app again while it runs (it usually does, as the keyboard) shows the window.
    func applicationShouldHandleReopen(_ sender: NSApplication, hasVisibleWindows flag: Bool) -> Bool {
        JolpaiWindowController.shared.open()
        return true
    }
}

// Start loading the dictionaries and the Bangla AI model now, so they are ready by the first word.
_ = EngineHost.shared

let app = NSApplication.shared
let delegate = AppDelegate()
app.delegate = delegate
app.setActivationPolicy(.accessory)
withExtendedLifetime((server, delegate)) {
    app.run()
}
