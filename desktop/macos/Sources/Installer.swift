import Cocoa
import SwiftUI

/// Jolpai installs itself: opened from anywhere but ~/Library/Input Methods (Downloads, the
/// Desktop, Applications, the build folder), it shows a small installer window instead of
/// starting the keyboard. One click copies it into place and turns it on. When macOS only
/// finds a new keyboard after logging out and in, a one-time login task finishes the setup.
enum Installer {
    static let bundleID = "com.yeamin.jolpai.inputmethod.Jolpai"
    static let agentLabel = "com.yeamin.jolpai.finish-setup"

    static var installedURL: URL {
        FileManager.default.homeDirectoryForCurrentUser
            .appendingPathComponent("Library/Input Methods/Jolpai.app", isDirectory: true)
    }

    private static var agentURL: URL {
        FileManager.default.homeDirectoryForCurrentUser
            .appendingPathComponent("Library/LaunchAgents/\(agentLabel).plist")
    }

    /// True for the copy in ~/Library/Input Methods: the one macOS runs as the keyboard.
    static var isInstalledCopy: Bool {
        Bundle.main.bundleURL.resolvingSymlinksInPath().standardizedFileURL.path
            == installedURL.resolvingSymlinksInPath().standardizedFileURL.path
    }

    static var installedVersion: String? {
        Bundle(url: installedURL)?.infoDictionary?["CFBundleShortVersionString"] as? String
    }

    /// Copies this app to ~/Library/Input Methods (replacing an older Jolpai) and tells macOS.
    /// Call on the main thread.
    static func install() throws {
        try copyIntoPlace()
        registerInstalled()
    }

    /// The file work of installing; safe off the main thread.
    static func copyIntoPlace() throws {
        // Stop the running keyboard so its files can be replaced.
        let installedPath = installedURL.resolvingSymlinksInPath().standardizedFileURL.path
        for running in NSRunningApplication.runningApplications(withBundleIdentifier: bundleID)
        where running.processIdentifier != getpid()
            && running.bundleURL?.resolvingSymlinksInPath().standardizedFileURL.path == installedPath {
            running.forceTerminate()
        }
        Thread.sleep(forTimeInterval: 0.5)

        let fm = FileManager.default
        try fm.createDirectory(at: installedURL.deletingLastPathComponent(), withIntermediateDirectories: true)
        if fm.fileExists(atPath: installedURL.path) { try fm.removeItem(at: installedURL) }
        try fm.copyItem(at: Bundle.main.bundleURL, to: installedURL)

        // A downloaded copy carries the "from the internet" mark; the installed keyboard must not,
        // or macOS would ask about it in the middle of typing.
        run("/usr/bin/xattr", ["-dr", "com.apple.quarantine", installedURL.path])

    }

    /// Tells macOS about the installed copy. Main thread only (TIS).
    static func registerInstalled() {
        LSRegisterURL(installedURL as CFURL, true)
        KeyboardRegistration.register(installedURL)
    }

    /// After a log out and back in, the login task opens Jolpai with --finish-setup once.
    static func scheduleFinishAtLogin() {
        let plist: [String: Any] = [
            "Label": agentLabel,
            "ProgramArguments": [installedURL.appendingPathComponent("Contents/MacOS/Jolpai").path, "--finish-setup"],
            "RunAtLoad": true,
            "LimitLoadToSessionType": "Aqua",
        ]
        try? FileManager.default.createDirectory(at: agentURL.deletingLastPathComponent(), withIntermediateDirectories: true)
        (plist as NSDictionary).write(to: agentURL, atomically: true)
    }

    static func removeFinishTask() {
        try? FileManager.default.removeItem(at: agentURL)
    }

    /// Opens the installed copy's window (in its own process, which is also the keyboard).
    /// The installed Jolpai listens for this and shows its window.
    static let openWindowNotification = Notification.Name("com.yeamin.jolpai.openWindow")

    /// True when this copy is the same build as the installed one (nothing to install).
    static var isSameAsInstalled: Bool {
        guard let installed = Bundle(url: installedURL), let mine = Bundle.main.executableURL,
              let theirs = installed.executableURL,
              let a = try? Data(contentsOf: mine, options: .mappedIfSafe),
              let b = try? Data(contentsOf: theirs, options: .mappedIfSafe) else { return false }
        return a == b
    }

    /// Shows the installed Jolpai's window, then quits this copy.
    static func openInstalled() {
        let installedPath = installedURL.resolvingSymlinksInPath().standardizedFileURL.path
        let running = NSRunningApplication.runningApplications(withBundleIdentifier: bundleID).contains {
            $0.processIdentifier != getpid()
                && $0.bundleURL?.resolvingSymlinksInPath().standardizedFileURL.path == installedPath
        }
        if running {
            // It is running as the keyboard: ask it to show its window.
            DistributedNotificationCenter.default().postNotificationName(openWindowNotification, object: nil,
                                                                         userInfo: nil, deliverImmediately: true)
            DispatchQueue.main.asyncAfter(deadline: .now() + 0.4) { NSApp.terminate(nil) }
            return
        }
        let config = NSWorkspace.OpenConfiguration()
        config.arguments = ["--welcome"]
        config.createsNewApplicationInstance = true // this copy has the same app ID and is quitting
        NSWorkspace.shared.openApplication(at: installedURL, configuration: config) { _, _ in
            DispatchQueue.main.async { NSApp.terminate(nil) }
        }
    }

    /// Takes this copy (Downloads, the build folder) out of macOS's list of apps when it quits,
    /// so macOS never starts it as the keyboard in place of the installed one.
    static func forgetThisCopy() {
        guard !isInstalledCopy else { return }
        run("/System/Library/Frameworks/CoreServices.framework/Frameworks/LaunchServices.framework/Support/lsregister",
            ["-u", Bundle.main.bundleURL.path])
    }

    /// Asks macOS to log out. macOS shows its own confirmation first, so open work is safe.
    static func logOut() {
        run("/usr/bin/osascript", ["-e", "tell application \"loginwindow\" to «event aevtlogo»"])
    }

    @discardableResult
    private static func run(_ tool: String, _ arguments: [String]) -> Int32 {
        let process = Process()
        process.executableURL = URL(fileURLWithPath: tool)
        process.arguments = arguments
        do { try process.run() } catch { return -1 }
        process.waitUntilExit()
        return process.terminationStatus
    }
}

// MARK: - The installer window

final class InstallerWindowController: NSWindowController {
    convenience init() {
        let window = NSWindow(contentRect: NSRect(x: 0, y: 0, width: 520, height: 440),
                              styleMask: [.titled, .closable, .fullSizeContentView],
                              backing: .buffered, defer: false)
        window.title = "Install Jolpai"
        window.titlebarAppearsTransparent = true
        window.isReleasedWhenClosed = false
        window.contentView = NSHostingView(rootView: InstallerView())
        window.center()
        self.init(window: window)
    }
}

private enum InstallStep: Equatable {
    case ready, working, done, needsLogout, failed(String)
}

struct InstallerView: View {
    @State private var step: InstallStep = .ready
    @State private var appeared = Motion.reduced
    @State private var tick = false
    private let version = Bundle.main.infoDictionary?["CFBundleShortVersionString"] as? String ?? ""

    var body: some View {
        VStack(spacing: 0) {
            header
            VStack(spacing: 14) { content }
                .frame(maxWidth: 410)
                .multilineTextAlignment(.center)
                .padding(.top, 26)
                .id(stepKey)
                .transition(.asymmetric(insertion: .opacity.combined(with: .offset(y: 12)), removal: .opacity))
            Spacer(minLength: 0)
        }
        .frame(width: 520, height: 440)
        .background(Color(nsColor: .windowBackgroundColor))
        .tint(Brand.oliveDeep)
        .onAppear {
            guard !appeared else { return }
            withAnimation(.spring(response: 0.6, dampingFraction: 0.75)) { appeared = true }
        }
    }

    private var stepKey: String {
        switch step {
        case .ready: return "ready"
        case .working: return "working"
        case .done: return "done"
        case .needsLogout: return "logout"
        case .failed: return "failed"
        }
    }

    private var header: some View {
        ZStack {
            Brand.hero
            Circle().fill(.white.opacity(0.10)).frame(width: 260).offset(x: 200, y: -80)
            Circle().fill(.white.opacity(0.07)).frame(width: 180).offset(x: -210, y: 70)
            VStack(spacing: 10) {
                Image(nsImage: NSApp.applicationIconImage).resizable().frame(width: 88, height: 88)
                    .shadow(color: .black.opacity(0.25), radius: 10, y: 6)
                    .scaleEffect(appeared ? 1 : 0.6)
                    .opacity(appeared ? 1 : 0)
                VStack(spacing: 2) {
                    Text("Jolpai for Mac").font(.system(size: 24, weight: .bold, design: .rounded)).foregroundColor(.white)
                    Text("জলপাই কিবোর্ড · Version \(version)").font(.custom(Brand.bangla, size: 13)).foregroundColor(.white.opacity(0.85))
                }
                .opacity(appeared ? 1 : 0)
                .offset(y: appeared ? 0 : 8)
            }
            .padding(.top, 18)
        }
        .frame(height: 210)
        .clipped()
    }

    @ViewBuilder private var content: some View {
        switch step {
        case .ready:
            Text(Installer.installedVersion.map { "Jolpai \($0) is installed. This copy is a different build: install it in its place?" }
                 ?? "Type Bangla in every app with Jolpai Avro and Jolpai Bijoy-style. Click Install and Jolpai sets itself up.")
                .foregroundColor(.secondary).fixedSize(horizontal: false, vertical: true)
            Button(Installer.installedVersion == nil ? "Install" : "Update") { install() }
                .buttonStyle(InstallButtonStyle())
            Text("For your account only. No password needed.").font(.caption).foregroundColor(.secondary)
        case .working:
            ProgressView().controlSize(.regular).padding(.top, 8)
            Text("Installing…").foregroundColor(.secondary)
        case .done:
            SuccessMark()
            Text("Jolpai is installed and turned on").font(.system(size: 16, weight: .semibold))
            Text("Choose Jolpai Avro or Jolpai Bijoy-style from the input menu, or press Control-Space or 🌐.")
                .foregroundColor(.secondary).fixedSize(horizontal: false, vertical: true)
            Button("Open Jolpai") { Installer.openInstalled() }.buttonStyle(InstallButtonStyle())
        case .needsLogout:
            Image(systemName: "arrow.triangle.2.circlepath.circle.fill")
                .font(.system(size: 40)).foregroundColor(Brand.oliveDeep)
                .rotationEffect(.degrees(tick ? 360 : 0))
                .onAppear {
                    guard !Motion.reduced else { return }
                    withAnimation(.easeInOut(duration: 1.1)) { tick = true }
                }
            Text("Installed. One more step").font(.system(size: 16, weight: .semibold))
            Text("macOS finds a new keyboard after you log out and back in. When you log back in, Jolpai turns itself on and opens its welcome guide.")
                .foregroundColor(.secondary).fixedSize(horizontal: false, vertical: true)
            HStack(spacing: 10) {
                Button("Later") { NSApp.terminate(nil) }.buttonStyle(InstallButtonStyle(prominent: false))
                Button("Log Out Now") { Installer.logOut() }.buttonStyle(InstallButtonStyle())
            }
            Text("Save your work first; macOS asks before logging out.").font(.caption).foregroundColor(.secondary)
        case .failed(let reason):
            Image(systemName: "exclamationmark.triangle.fill").font(.system(size: 36)).foregroundColor(.orange)
            Text("Couldn't install Jolpai").font(.system(size: 16, weight: .semibold))
            Text(reason).font(.callout).foregroundColor(.secondary).fixedSize(horizontal: false, vertical: true)
            Button("Try Again") { go(.ready) }.buttonStyle(InstallButtonStyle(prominent: false))
        }
    }

    private func go(_ next: InstallStep) {
        withAnimation(Motion.page) { step = next }
    }

    private func install() {
        go(.working)
        let started = Date()
        // Copying takes a moment: off the main thread. Talking to macOS about keyboards (the TIS
        // calls) must happen on the main thread, or macOS stops the app.
        DispatchQueue.global(qos: .userInitiated).async {
            do {
                try Installer.copyIntoPlace()
            } catch {
                DispatchQueue.main.async { go(.failed(error.localizedDescription)) }
                return
            }
            DispatchQueue.main.async {
                Installer.registerInstalled()
                let on = KeyboardRegistration.enable(Installer.installedURL)
                if on { Installer.removeFinishTask() } else { Installer.scheduleFinishAtLogin() }
                // Long enough to see that something happened.
                let wait = max(0, 0.8 - Date().timeIntervalSince(started))
                DispatchQueue.main.asyncAfter(deadline: .now() + wait) { go(on ? .done : .needsLogout) }
            }
        }
    }
}

/// A large rounded olive button with a press effect.
private struct InstallButtonStyle: ButtonStyle {
    var prominent = true
    func makeBody(configuration: Configuration) -> some View {
        configuration.label
            .font(.system(size: 14, weight: .semibold))
            .frame(minWidth: prominent ? 150 : 90)
            .padding(.horizontal, 20).padding(.vertical, 10)
            .foregroundColor(prominent ? .white : Brand.oliveDeep)
            .background(Capsule().fill(prominent ? AnyShapeStyle(Brand.hero) : AnyShapeStyle(Brand.olive.opacity(0.18))))
            .shadow(color: prominent ? Brand.oliveDeep.opacity(0.35) : .clear, radius: 6, y: 3)
            .scaleEffect(configuration.isPressed ? 0.95 : 1)
            .animation(Motion.hover, value: configuration.isPressed)
    }
}

/// A check mark that draws itself in a springing circle.
private struct SuccessMark: View {
    @State private var shown = Motion.reduced
    var body: some View {
        ZStack {
            Circle().fill(Brand.hero).frame(width: 56, height: 56)
                .scaleEffect(shown ? 1 : 0.3)
            Path { p in
                p.move(to: CGPoint(x: 17, y: 29))
                p.addLine(to: CGPoint(x: 25, y: 37))
                p.addLine(to: CGPoint(x: 40, y: 20))
            }
            .trim(from: 0, to: shown ? 1 : 0)
            .stroke(.white, style: StrokeStyle(lineWidth: 4.5, lineCap: .round, lineJoin: .round))
            .frame(width: 56, height: 56)
        }
        .shadow(color: Brand.oliveDeep.opacity(0.35), radius: 8, y: 4)
        .onAppear {
            guard !shown else { return }
            withAnimation(.spring(response: 0.45, dampingFraction: 0.6)) { shown = true }
        }
    }
}
