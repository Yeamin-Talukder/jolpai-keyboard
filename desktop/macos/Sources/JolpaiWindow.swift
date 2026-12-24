import Carbon
import Cocoa
import Combine
import JolpaiKit
import SwiftUI

/// The Jolpai window: a welcome guide, the settings, and the Avro and Bijoy key guides.
/// Opened from the input menu (“Open Jolpai…”), by opening the app, and once on first start.
final class JolpaiWindowController: NSWindowController, NSWindowDelegate {
    static let shared = JolpaiWindowController()

    private init() {
        let window = NSWindow(contentRect: NSRect(x: 0, y: 0, width: Layout.width, height: Layout.height),
                              styleMask: [.titled, .closable, .miniaturizable, .fullSizeContentView],
                              backing: .buffered, defer: false)
        window.title = "Jolpai"
        window.titleVisibility = .hidden
        window.titlebarAppearsTransparent = true
        window.isMovableByWindowBackground = true
        window.isReleasedWhenClosed = false
        window.contentView = NSHostingView(rootView: JolpaiRootView())
        window.initialFirstResponder = nil
        window.center()
        super.init(window: window)
        window.delegate = self
    }

    required init?(coder: NSCoder) { fatalError("not used") }

    func open(_ page: JolpaiPage = .welcome) {
        JolpaiNavigation.shared.go(page)
        NSApp.activate(ignoringOtherApps: true)
        window?.makeKeyAndOrderFront(nil)
        // No button starts with keyboard focus, so macOS draws no focus ring around one.
        window?.makeFirstResponder(nil)
    }

    enum Layout {
        static let width: CGFloat = 900
        static let height: CGFloat = 620
        static let sidebar: CGFloat = 214
    }
}

enum JolpaiPage: String, CaseIterable, Identifiable {
    case welcome, typing, avro, bijoy, appearance, about
    var id: String { rawValue }

    var title: String {
        switch self {
        case .welcome: return "Welcome"
        case .typing: return "Keyboards"
        case .avro: return "Avro guide"
        case .bijoy: return "Bijoy-style layout"
        case .appearance: return "Appearance"
        case .about: return "About"
        }
    }

    /// The page's icon: an SF Symbol (all from macOS 12 or earlier) on a coloured tile.
    var symbol: String {
        switch self {
        case .welcome: return "hand.wave.fill"
        case .typing: return "keyboard"
        case .avro: return "text.book.closed.fill"
        case .bijoy: return "square.grid.3x3.fill"
        case .appearance: return "textformat.size"
        case .about: return "info"
        }
    }

    /// The tile's colours, top to bottom, as in System Settings.
    var tint: [Color] {
        switch self {
        case .welcome: return [Brand.olive, Brand.oliveDeep]
        case .typing: return [Color(red: 0.36, green: 0.62, blue: 0.98), Color(red: 0.16, green: 0.42, blue: 0.90)]
        case .avro: return [Color(red: 1.0, green: 0.62, blue: 0.26), Color(red: 0.95, green: 0.42, blue: 0.12)]
        case .bijoy: return [Color(red: 0.20, green: 0.74, blue: 0.62), Color(red: 0.05, green: 0.55, blue: 0.47)]
        case .appearance: return [Color(red: 0.75, green: 0.47, blue: 0.96), Color(red: 0.55, green: 0.30, blue: 0.86)]
        case .about: return [Color(red: 0.62, green: 0.64, blue: 0.68), Color(red: 0.44, green: 0.46, blue: 0.50)]
        }
    }
}

final class JolpaiNavigation: ObservableObject {
    static let shared = JolpaiNavigation()
    @Published private(set) var page: JolpaiPage = .welcome

    func go(_ page: JolpaiPage) {
        guard page != self.page else { return }
        withAnimation(Motion.page) { self.page = page }
    }
}

// MARK: - Look and motion

enum Brand {
    static let olive = Color(red: 0xA3 / 255, green: 0xB8 / 255, blue: 0x4A / 255)
    static let oliveDeep = Color(red: 0x6E / 255, green: 0x8A / 255, blue: 0x2C / 255)
    static let oliveDark = Color(red: 0x3F / 255, green: 0x52 / 255, blue: 0x1A / 255)
    static let ink = Color(red: 0x1E / 255, green: 0x21 / 255, blue: 0x18 / 255)
    static let bangla = "Kohinoor Bangla"

    static var hero: LinearGradient {
        LinearGradient(colors: [olive, oliveDeep], startPoint: .topLeading, endPoint: .bottomTrailing)
    }
}

enum Motion {
    /// Off when the Mac asks for less motion, and while drawing snapshots.
    static var reduced = NSWorkspace.shared.accessibilityDisplayShouldReduceMotion

    static var page: Animation? { reduced ? nil : .spring(response: 0.42, dampingFraction: 0.86) }
    static var quick: Animation? { reduced ? nil : .spring(response: 0.3, dampingFraction: 0.8) }
    static var hover: Animation? { reduced ? nil : .easeOut(duration: 0.16) }
}

/// Fades and rises into place when it appears, [delay] seconds after the page.
private struct Rise: ViewModifier {
    let delay: Double
    @State private var shown = Motion.reduced

    func body(content: Content) -> some View {
        content
            .opacity(shown ? 1 : 0)
            .offset(y: shown ? 0 : 14)
            .onAppear {
                guard !shown else { return }
                withAnimation(.spring(response: 0.5, dampingFraction: 0.85).delay(delay)) { shown = true }
            }
    }
}

extension View {
    fileprivate func rise(_ order: Int) -> some View { modifier(Rise(delay: 0.04 + Double(order) * 0.05)) }
}

/// A rounded panel that lifts a little under the pointer.
private struct Card<Content: View>: View {
    var padding: CGFloat = 18
    @ViewBuilder var content: Content
    @State private var hover = false

    var body: some View {
        VStack(alignment: .leading, spacing: 12) { content }
            .padding(padding)
            .frame(maxWidth: .infinity, alignment: .leading)
            .background(
                RoundedRectangle(cornerRadius: 16, style: .continuous)
                    .fill(Color(nsColor: .controlBackgroundColor))
                    .shadow(color: .black.opacity(hover ? 0.10 : 0.05), radius: hover ? 14 : 6, y: hover ? 6 : 2)
            )
            .overlay(RoundedRectangle(cornerRadius: 16, style: .continuous).stroke(Color.primary.opacity(0.07)))
            .scaleEffect(hover ? 1.006 : 1)
            .onHover { inside in withAnimation(Motion.hover) { hover = inside } }
    }
}

/// A white symbol on a coloured rounded tile, like the icons in System Settings.
struct IconTile: View {
    let symbol: String
    let colors: [Color]
    var size: CGFloat = 24

    var body: some View {
        Image(systemName: symbol)
            .font(.system(size: size * 0.5, weight: .semibold))
            .foregroundColor(.white)
            .frame(width: size, height: size)
            .background(
                RoundedRectangle(cornerRadius: size * 0.26, style: .continuous)
                    .fill(LinearGradient(colors: colors, startPoint: .top, endPoint: .bottom))
            )
            .overlay(RoundedRectangle(cornerRadius: size * 0.26, style: .continuous).stroke(Color.black.opacity(0.08), lineWidth: 0.5))
            .shadow(color: (colors.last ?? .black).opacity(0.25), radius: size * 0.08, y: size * 0.04)
    }
}

private struct PageTitle: View {
    let page: JolpaiPage
    let subtitle: String
    var body: some View {
        HStack(alignment: .center, spacing: 14) {
            IconTile(symbol: page.symbol, colors: page.tint, size: 48)
            VStack(alignment: .leading, spacing: 4) {
                Text(page.title).font(.system(size: 26, weight: .bold, design: .rounded))
                Text(subtitle).font(.system(size: 13.5)).foregroundColor(.secondary).fixedSize(horizontal: false, vertical: true)
            }
        }
        .padding(.bottom, 4)
        .rise(0)
    }
}

private struct SectionLabel: View {
    let text: String
    var body: some View {
        Text(text.uppercased()).font(.system(size: 11, weight: .semibold)).tracking(0.6).foregroundColor(.secondary)
    }
}

/// A capsule button in the olive colour, with a press effect.
private struct OliveButtonStyle: ButtonStyle {
    var prominent = true
    func makeBody(configuration: Configuration) -> some View {
        configuration.label
            .font(.system(size: 13, weight: .semibold))
            .padding(.horizontal, 16).padding(.vertical, 8)
            .foregroundColor(prominent ? .white : Brand.oliveDeep)
            .background(Capsule().fill(prominent ? AnyShapeStyle(Brand.hero) : AnyShapeStyle(Brand.olive.opacity(0.16))))
            .scaleEffect(configuration.isPressed ? 0.96 : 1)
            .opacity(configuration.isPressed ? 0.85 : 1)
            .animation(Motion.hover, value: configuration.isPressed)
    }
}

/// The frosted sidebar background of macOS.
private struct VisualEffect: NSViewRepresentable {
    var material: NSVisualEffectView.Material = .sidebar
    func makeNSView(context: Context) -> NSVisualEffectView {
        let view = NSVisualEffectView()
        view.material = material
        view.blendingMode = .behindWindow
        view.state = .followsWindowActiveState
        return view
    }
    func updateNSView(_ view: NSVisualEffectView, context: Context) {}
}

/// The keyboard's letter tile: অ for Avro, ক for Bijoy.
private struct LayoutTile: View {
    let layout: JolpaiSettings.Layout
    var size: CGFloat = 46
    var body: some View {
        Text(layout == .avro ? "অ" : "ক")
            .font(.custom(Brand.bangla, size: size * 0.5).weight(.semibold))
            .foregroundColor(.white)
            .frame(width: size, height: size)
            .background(RoundedRectangle(cornerRadius: size * 0.28, style: .continuous)
                .fill(layout == .avro ? AnyShapeStyle(Brand.hero) : AnyShapeStyle(LinearGradient(colors: [Brand.oliveDeep, Brand.oliveDark], startPoint: .top, endPoint: .bottom))))
            .shadow(color: Brand.oliveDeep.opacity(0.3), radius: 5, y: 2)
    }
}

/// Which Jolpai keyboards are in the input menu, and which one is in use, kept up to date.
final class KeyboardStatus: ObservableObject {
    static let shared = KeyboardStatus()
    @Published private(set) var shown: [JolpaiSettings.Layout: Bool] = [:]
    @Published private(set) var inUse: JolpaiSettings.Layout?
    private var timer: AnyCancellable?

    var anyShown: Bool { shown.values.contains(true) }

    private init() {
        refresh()
        timer = Timer.publish(every: 1.5, on: .main, in: .common).autoconnect().sink { [weak self] _ in self?.refresh() }
        DistributedNotificationCenter.default().addObserver(self, selector: #selector(changed),
            name: NSNotification.Name(kTISNotifySelectedKeyboardInputSourceChanged as String), object: nil)
        DistributedNotificationCenter.default().addObserver(self, selector: #selector(changed),
            name: NSNotification.Name(kTISNotifyEnabledKeyboardInputSourcesChanged as String), object: nil)
    }

    @objc private func changed() { DispatchQueue.main.async { self.refresh() } }

    func refresh() {
        var now: [JolpaiSettings.Layout: Bool] = [:]
        for layout in JolpaiSettings.Layout.allCases { now[layout] = KeyboardRegistration.isShown(layout) }
        let use = KeyboardRegistration.selectedLayout()
        if now != shown || use != inUse {
            withAnimation(Motion.quick) {
                shown = now
                inUse = use
            }
        }
    }
}

// MARK: - Root

struct JolpaiRootView: View {
    @ObservedObject private var nav = JolpaiNavigation.shared

    var body: some View {
        HStack(spacing: 0) {
            Sidebar()
            ZStack(alignment: .topLeading) {
                Color(nsColor: .windowBackgroundColor)
                ScrollView {
                    VStack(alignment: .leading, spacing: 16) { page }
                        .padding(EdgeInsets(top: 40, leading: 32, bottom: 32, trailing: 32))
                        .frame(maxWidth: .infinity, alignment: .leading)
                }
                .id(nav.page)
                .transition(.asymmetric(insertion: .opacity.combined(with: .offset(y: 10)), removal: .opacity))
            }
        }
        .frame(minWidth: JolpaiWindowController.Layout.width, minHeight: JolpaiWindowController.Layout.height)
        .tint(Brand.oliveDeep)
    }

    @ViewBuilder private var page: some View {
        switch nav.page {
        case .welcome: WelcomePage()
        case .typing: KeyboardsPage()
        case .avro: AvroGuidePage()
        case .bijoy: BijoyLayoutPage()
        case .appearance: AppearancePage()
        case .about: AboutPage()
        }
    }
}

private struct Sidebar: View {
    @ObservedObject private var nav = JolpaiNavigation.shared
    @ObservedObject private var status = KeyboardStatus.shared
    @Namespace private var selection
    @State private var hovered: JolpaiPage?

    var body: some View {
        VStack(alignment: .leading, spacing: 3) {
            HStack(spacing: 11) {
                Image(nsImage: NSApp.applicationIconImage).resizable().frame(width: 40, height: 40)
                    .shadow(color: .black.opacity(0.12), radius: 3, y: 1)
                VStack(alignment: .leading, spacing: 0) {
                    Text("Jolpai").font(.system(size: 17, weight: .bold, design: .rounded))
                    Text("জলপাই কিবোর্ড").font(.custom(Brand.bangla, size: 11)).foregroundColor(.secondary)
                }
            }
            .padding(.leading, 6).padding(.bottom, 22)

            ForEach(JolpaiPage.allCases) { p in
                Button { nav.go(p) } label: {
                    HStack(spacing: 10) {
                        IconTile(symbol: p.symbol, colors: p.tint, size: 22)
                        Text(p.title).font(.system(size: 13.5, weight: nav.page == p ? .semibold : .regular))
                        Spacer()
                    }
                    .padding(.vertical, 7).padding(.horizontal, 10)
                    .foregroundColor(nav.page == p ? Brand.ink : .primary)
                    .background {
                        if nav.page == p {
                            RoundedRectangle(cornerRadius: 9, style: .continuous).fill(Brand.olive)
                                .shadow(color: Brand.oliveDeep.opacity(0.25), radius: 4, y: 1)
                                .matchedGeometryEffect(id: "selection", in: selection)
                        } else if hovered == p {
                            RoundedRectangle(cornerRadius: 9, style: .continuous).fill(Color.primary.opacity(0.06))
                        }
                    }
                    .contentShape(Rectangle())
                }
                .buttonStyle(.plain)
                .focusable(false)
                .onHover { inside in withAnimation(Motion.hover) { hovered = inside ? p : (hovered == p ? nil : hovered) } }
            }

            Spacer()
            statusChip
            Text("Version \(Bundle.main.infoDictionary?["CFBundleShortVersionString"] as? String ?? "")")
                .font(.system(size: 11)).foregroundColor(.secondary).padding(.leading, 6).padding(.top, 6)
        }
        .padding(EdgeInsets(top: 44, leading: 12, bottom: 16, trailing: 12))
        .frame(width: JolpaiWindowController.Layout.sidebar)
        .frame(maxHeight: .infinity)
        .background(VisualEffect())
        .overlay(Rectangle().fill(Color.primary.opacity(0.08)).frame(width: 1), alignment: .trailing)
    }

    private var statusChip: some View {
        HStack(spacing: 8) {
            PulseDot(on: status.inUse != nil, color: status.anyShown ? Brand.oliveDeep : .orange)
            Text(status.inUse.map { "Jolpai \($0.shortTitle) in use" } ?? (status.anyShown ? "Ready in the input menu" : "Not turned on yet"))
                .font(.system(size: 11.5, weight: .medium))
                .foregroundColor(.secondary)
                .lineLimit(1)
        }
        .padding(.horizontal, 10).padding(.vertical, 7)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(RoundedRectangle(cornerRadius: 9, style: .continuous).fill(Color.primary.opacity(0.05)))
    }
}

/// A status dot that breathes while [on].
private struct PulseDot: View {
    let on: Bool
    let color: Color
    @State private var pulse = false
    var body: some View {
        ZStack {
            Circle().fill(color.opacity(0.35)).frame(width: 8, height: 8)
                .scaleEffect(on && pulse ? 2.2 : 1).opacity(on && pulse ? 0 : 1)
            Circle().fill(color).frame(width: 8, height: 8)
        }
        .onAppear {
            guard !Motion.reduced else { return }
            withAnimation(.easeOut(duration: 1.6).repeatForever(autoreverses: false)) { pulse = true }
        }
    }
}

// MARK: - Welcome

private struct WelcomePage: View {
    @ObservedObject private var status = KeyboardStatus.shared
    @State private var message: String?

    var body: some View {
        hero.rise(0)

        Card {
            HStack(spacing: 14) {
                ZStack {
                    Circle().fill(status.anyShown ? Brand.olive.opacity(0.2) : Color.orange.opacity(0.15)).frame(width: 44, height: 44)
                    Image(systemName: status.anyShown ? "checkmark" : "power")
                        .font(.system(size: 18, weight: .bold))
                        .foregroundColor(status.anyShown ? Brand.oliveDeep : .orange)
                }
                VStack(alignment: .leading, spacing: 3) {
                    Text(status.anyShown ? "Jolpai is ready" : "Turn on Jolpai").font(.system(size: 15, weight: .semibold))
                    Text(status.anyShown ? "Choose Jolpai Avro or Jolpai Bijoy-style in the input menu, or press Control-Space or 🌐 to switch."
                                         : "Just installed? Log out and back in once so macOS finds it, then turn it on here.")
                        .font(.callout).foregroundColor(.secondary).fixedSize(horizontal: false, vertical: true)
                }
                Spacer(minLength: 8)
                if !status.anyShown {
                    Button("Turn On") {
                        let ok = KeyboardRegistration.enable()
                        status.refresh()
                        withAnimation(Motion.quick) {
                            message = ok ? nil : "macOS hasn't found Jolpai yet. Log out and back in once, then press Turn On again."
                        }
                    }
                    .buttonStyle(OliveButtonStyle())
                    .focusable(false)
                }
            }
            HStack(spacing: 10) {
                ForEach(JolpaiSettings.Layout.allCases) { layout in keyboardPill(layout) }
                Spacer()
                Button("Keyboard Settings…") { KeyboardRegistration.openKeyboardSettings() }
                    .buttonStyle(OliveButtonStyle(prominent: false))
                    .focusable(false)
            }
            if let message {
                Text(message).font(.callout).foregroundColor(.orange).transition(.opacity.combined(with: .move(edge: .top)))
            }
        }
        .rise(1)

        setupGuide.rise(2)

        HStack(alignment: .top, spacing: 14) {
            tip("menubar.arrow.down.rectangle", JolpaiPage.typing.tint, "Pick a keyboard", "Jolpai Avro or Jolpai Bijoy-style, from the input menu in the menu bar.")
            tip("keyboard", JolpaiPage.avro.tint, "Type", "Avro: Bangla in English letters. Bijoy-style: the classic Bijoy key arrangement.")
            tip("list.bullet", JolpaiPage.bijoy.tint, "Choose", "Avro shows choices: Space types the first, ↑ ↓ or a number pick another, Esc keeps English.")
        }
        .rise(3)

        Card(padding: 14) {
            HStack(spacing: 12) {
                IconTile(symbol: "lock.fill", colors: [Color(red: 0.36, green: 0.62, blue: 0.98), Color(red: 0.16, green: 0.42, blue: 0.90)], size: 28)
                Text("Private: everything runs on your Mac. Nothing you type is sent anywhere.")
                    .font(.callout).foregroundColor(.secondary)
            }
        }
        .rise(4)
    }

    /// How to get Jolpai into the input menu, step by step. macOS only lists a newly installed
    /// keyboard after the person logs out and back in, so that is a step of its own.
    private var setupGuide: some View {
        let ready = status.anyShown
        let missing = JolpaiSettings.Layout.allCases.filter { !(status.shown[$0] ?? false) }
        return VStack(alignment: .leading, spacing: 8) {
            SectionLabel(text: ready && missing.isEmpty ? "Setup (done)" : "Set up Jolpai")
            Card {
                setupStep(1, done: true, "Install Jolpai", "Done: Jolpai is installed for your account.")

                Divider()
                setupStep(2, done: ready, "Log out and back in once",
                          "macOS only finds a newly installed keyboard after a logout. Until then Jolpai is not listed in System Settings → Keyboard → Input Sources. Click the Apple menu at the top left → Log Out, then log back in.") {
                    if !ready {
                        Button("Log Out…") { Installer.logOut() }
                            .buttonStyle(OliveButtonStyle(prominent: false))
                            .focusable(false)
                    }
                }

                Divider()
                setupStep(3, done: missing.isEmpty, "Add Jolpai Avro and Jolpai Bijoy-style",
                          (missing.isEmpty || !ready ? "" : "Not in the input menu yet: \(missing.map { "Jolpai \($0.shortTitle)" }.joined(separator: " and ")). ")
                          + "Press Turn On, or add them yourself: System Settings → Keyboard → Text Input → Input Sources: Edit… → the + button at the bottom left → choose Bangla in the list of languages → select Jolpai Avro and press Add. Do the same for Jolpai Bijoy-style. If one won't turn on, log out and back in once more.") {
                    VStack(alignment: .trailing, spacing: 6) {
                        if !missing.isEmpty {
                            Button("Turn On") {
                                if ready {
                                    for layout in missing { KeyboardRegistration.setShown(layout, true) }
                                } else {
                                    KeyboardRegistration.enable()
                                }
                                status.refresh()
                            }
                            .buttonStyle(OliveButtonStyle())
                            .focusable(false)
                        }
                        Button("Open Settings") { KeyboardRegistration.openKeyboardSettings() }
                            .buttonStyle(OliveButtonStyle(prominent: false))
                            .focusable(false)
                    }
                }

                Divider()
                setupStep(4, done: status.inUse != nil, "Start typing in Bangla",
                          "Click the input menu in the menu bar (অ for Avro, ক for Bijoy-style) and choose a Jolpai keyboard. Switch with Control-Space or the 🌐 key.")
            }
        }
    }

    private func setupStep(_ n: Int, done: Bool, _ title: String, _ detail: String) -> some View {
        setupStep(n, done: done, title, detail) { EmptyView() }
    }

    private func setupStep<Action: View>(_ n: Int, done: Bool, _ title: String, _ detail: String,
                                         @ViewBuilder action: () -> Action) -> some View {
        HStack(alignment: .top, spacing: 14) {
            ZStack {
                Circle().fill(done ? AnyShapeStyle(Brand.hero) : AnyShapeStyle(Color.primary.opacity(0.07)))
                    .frame(width: 28, height: 28)
                if done {
                    Image(systemName: "checkmark").font(.system(size: 12, weight: .bold)).foregroundColor(.white)
                } else {
                    Text("\(n)").font(.system(size: 13, weight: .bold, design: .rounded)).foregroundColor(.secondary)
                }
            }
            VStack(alignment: .leading, spacing: 3) {
                Text(title).font(.system(size: 14, weight: .semibold))
                    .foregroundColor(done ? .secondary : .primary)
                Text(detail).font(.callout).foregroundColor(.secondary).fixedSize(horizontal: false, vertical: true)
            }
            Spacer(minLength: 8)
            action()
        }
    }

    private var hero: some View {
        HStack(spacing: 22) {
            FloatingLogo()
            VStack(alignment: .leading, spacing: 8) {
                Text("স্বাগতম").font(.custom(Brand.bangla, size: 15).weight(.medium)).foregroundColor(.white.opacity(0.85))
                Text("Welcome to Jolpai").font(.system(size: 28, weight: .bold, design: .rounded)).foregroundColor(.white)
                TypingDemo()
            }
            Spacer(minLength: 0)
        }
        .padding(24)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(
            ZStack {
                RoundedRectangle(cornerRadius: 20, style: .continuous).fill(Brand.hero)
                Circle().fill(.white.opacity(0.10)).frame(width: 240).offset(x: 260, y: -70)
                Circle().fill(.white.opacity(0.07)).frame(width: 160).offset(x: 330, y: 70)
            }
            .clipShape(RoundedRectangle(cornerRadius: 20, style: .continuous))
        )
        .shadow(color: Brand.oliveDeep.opacity(0.3), radius: 14, y: 6)
    }

    private func keyboardPill(_ layout: JolpaiSettings.Layout) -> some View {
        let on = status.shown[layout] ?? false
        return HStack(spacing: 7) {
            LayoutTile(layout: layout, size: 22)
            Text("Jolpai \(layout.shortTitle)").font(.system(size: 12, weight: .medium))
            Image(systemName: on ? "checkmark.circle.fill" : "circle.dashed")
                .foregroundColor(on ? Brand.oliveDeep : .secondary)
        }
        .padding(.horizontal, 10).padding(.vertical, 6)
        .background(Capsule().fill(Color.primary.opacity(0.05)))
    }

    private func tip(_ symbol: String, _ colors: [Color], _ title: String, _ text: String) -> some View {
        Card(padding: 16) {
            IconTile(symbol: symbol, colors: colors, size: 32)
            Text(title).font(.system(size: 14, weight: .semibold))
            Text(text).font(.callout).foregroundColor(.secondary).fixedSize(horizontal: false, vertical: true)
        }
        .frame(maxHeight: .infinity)
    }
}

/// The app icon, bobbing gently.
private struct FloatingLogo: View {
    @State private var up = false
    var body: some View {
        Image(nsImage: NSApp.applicationIconImage).resizable().frame(width: 92, height: 92)
            .shadow(color: .black.opacity(0.25), radius: up ? 14 : 8, y: up ? 10 : 5)
            .offset(y: up ? -4 : 2)
            .onAppear {
                guard !Motion.reduced else { return }
                withAnimation(.easeInOut(duration: 2.4).repeatForever(autoreverses: true)) { up = true }
            }
    }
}

/// Types a sentence in Roman letters, one key at a time, and shows Jolpai turning it into Bangla.
///
/// The letters appear without animation (animating text cross-fades the whole line and smears
/// it); only the change of sentence fades. Both lines have a fixed height, so nothing jumps.
private struct TypingDemo: View {
    private static let sentences = ["ami banglay gan gai", "tumi kemon acho", "shubho shokal"]
    @State private var typed = ""
    @State private var bangla = ""
    @State private var caretOn = true
    @State private var visible = true

    var body: some View {
        VStack(alignment: .leading, spacing: 4) {
            HStack(spacing: 1) {
                Text(typed)
                    .font(.system(size: 13, weight: .medium, design: .monospaced))
                    .foregroundColor(.white.opacity(0.8))
                    .lineLimit(1)
                Rectangle().fill(Color.white).frame(width: 1.5, height: 15).opacity(caretOn ? 0.9 : 0)
            }
            .frame(height: 18, alignment: .leading)
            Text(bangla.isEmpty ? " " : bangla)
                .font(.custom(Brand.bangla, size: 22).weight(.semibold))
                .foregroundColor(.white)
                .lineLimit(1)
                .frame(height: 32, alignment: .leading)
        }
        .opacity(visible ? 1 : 0)
        .frame(height: 54, alignment: .topLeading)
        .transaction { t in if !t.disablesAnimations { t.animation = nil } } // only our fade below
        .task { await run() }
    }

    /// The Bangla for the Roman letters, word by word, as the Avro keyboard shows it.
    private static func convert(_ roman: String) -> String {
        let engine = EngineHost.shared.engine
        return roman.split(separator: " ", omittingEmptySubsequences: false)
            .map { $0.isEmpty ? "" : engine.avroPhonetic(term: String($0)) }
            .joined(separator: " ")
    }

    private func show(_ text: String) {
        typed = text
        bangla = Self.convert(text)
    }

    private func fade(_ on: Bool) {
        var t = Transaction(animation: .easeInOut(duration: 0.3))
        t.disablesAnimations = true
        withTransaction(t) { visible = on }
    }

    private func pause(_ seconds: Double) async {
        try? await Task.sleep(nanoseconds: UInt64(seconds * 1_000_000_000))
    }

    private func run() async {
        if Motion.reduced {
            show(Self.sentences[0])
            return
        }
        var index = 0
        while !Task.isCancelled {
            let sentence = Self.sentences[index % Self.sentences.count]
            show("")
            caretOn = true
            fade(true)
            await pause(0.35)
            var text = ""
            for c in sentence {
                if Task.isCancelled { return }
                text.append(c)
                show(text)
                // A little longer after a word, like a person typing.
                await pause(c == " " ? 0.22 : 0.09)
            }
            // Hold the finished sentence with a blinking caret.
            for _ in 0..<6 {
                await pause(0.4)
                caretOn.toggle()
            }
            caretOn = true
            fade(false)
            await pause(0.35)
            index += 1
        }
    }
}

// MARK: - Keyboards (Avro and Bijoy, settings)

private struct KeyboardsPage: View {
    @ObservedObject private var settings = JolpaiSettings.shared
    @ObservedObject private var status = KeyboardStatus.shared
    @State private var confirmForget = false
    @State private var forgotten = false

    var body: some View {
        PageTitle(page: .typing, subtitle: "Jolpai has two keyboards. Keep both in the input menu and switch with Control-Space or 🌐, or keep just one.")

        HStack(alignment: .top, spacing: 14) {
            keyboardCard(.avro, "Type Bangla with English letters: ami → আমি. Choices from the dictionary, ranked by the Bangla AI model.")
            keyboardCard(.bijoy, "The classic Bijoy key arrangement: j → ক, f → া. ি ে ৈ before their letter and reph after it, as in Bijoy.")
        }
        .rise(1)

        VStack(alignment: .leading, spacing: 8) {
            SectionLabel(text: "Avro")
            Card {
                setting("Rank choices with the Bangla AI model", "The model reads the sentence so far and puts the likeliest word first.", $settings.aiRanking)
                Divider()
                setting("Show the list of choices", "Off: the best word is typed, with no list under it.", $settings.showChoices)
            }
        }
        .rise(2)

        VStack(alignment: .leading, spacing: 8) {
            SectionLabel(text: "Learning")
            Card {
                setting("Learn from my typing", "Words you pick and type come first next time. Kept only on this Mac.", $settings.learning)
                Divider()
                HStack {
                    Text(forgotten ? "Learned words forgotten." : "Start again with what Jolpai has learned.")
                        .font(.callout).foregroundColor(.secondary)
                    Spacer()
                    Button("Forget Learned Words…") { confirmForget = true }.buttonStyle(OliveButtonStyle(prominent: false))
                }
            }
        }
        .rise(3)
        .alert(isPresented: $confirmForget) {
            Alert(title: Text("Forget the words Jolpai learned?"),
                  message: Text("Your Avro picks and learned words are removed from this Mac. This can't be undone."),
                  primaryButton: .destructive(Text("Forget")) {
                      EngineHost.shared.engine.forgetLearned()
                      withAnimation(Motion.quick) { forgotten = true }
                  },
                  secondaryButton: .cancel())
        }
    }

    private func setting(_ title: String, _ detail: String, _ value: Binding<Bool>) -> some View {
        HStack(spacing: 16) {
            VStack(alignment: .leading, spacing: 2) {
                Text(title).font(.system(size: 13.5, weight: .medium))
                Text(detail).font(.callout).foregroundColor(.secondary).fixedSize(horizontal: false, vertical: true)
            }
            Spacer()
            Toggle("", isOn: value.animation(Motion.quick)).toggleStyle(.switch).labelsHidden()
        }
    }

    private func keyboardCard(_ layout: JolpaiSettings.Layout, _ detail: String) -> some View {
        let shown = status.shown[layout] ?? false
        let inUse = status.inUse == layout
        let onlyOne = shown && JolpaiSettings.Layout.allCases.filter { status.shown[$0] ?? false }.count == 1
        return Card {
            HStack(alignment: .top) {
                LayoutTile(layout: layout)
                Spacer()
                if inUse {
                    Text("IN USE").font(.system(size: 10, weight: .bold)).tracking(0.5)
                        .padding(.horizontal, 8).padding(.vertical, 4)
                        .foregroundColor(Brand.ink).background(Capsule().fill(Brand.olive))
                        .transition(.scale.combined(with: .opacity))
                }
            }
            Text("Jolpai \(layout.shortTitle)").font(.system(size: 16, weight: .bold, design: .rounded))
            Text(detail).font(.callout).foregroundColor(.secondary).fixedSize(horizontal: false, vertical: true)
                .frame(minHeight: 54, alignment: .top)
            Divider()
            HStack {
                Text("In the input menu").font(.system(size: 13.5, weight: .medium))
                Spacer()
                Toggle("", isOn: Binding(
                    get: { shown },
                    set: { on in
                        KeyboardRegistration.setShown(layout, on)
                        status.refresh()
                    }))
                    .toggleStyle(.switch)
                    .labelsHidden()
                    .disabled(onlyOne)
            }
            .help(onlyOne ? "One Jolpai keyboard stays in the input menu." : "")
            HStack {
                Button(inUse ? "In Use" : "Use Now") {
                    KeyboardRegistration.select(layout)
                    settings.layout = layout
                    status.refresh()
                }
                .buttonStyle(OliveButtonStyle(prominent: !inUse))
                .disabled(inUse)
                Spacer()
                Button(layout == .avro ? "Avro guide" : "Key chart") {
                    JolpaiNavigation.shared.go(layout == .avro ? .avro : .bijoy)
                }
                .buttonStyle(.link)
            }
        }
        .overlay(RoundedRectangle(cornerRadius: 16, style: .continuous)
            .stroke(Brand.oliveDeep, lineWidth: inUse ? 2 : 0).animation(Motion.quick, value: inUse))
    }
}

// MARK: - Avro guide

private struct AvroGuidePage: View {
    @State private var trial = "ami banglay gan gai"
    private var engine: MacEngine { EngineHost.shared.engine }

    private let vowels = ["o", "a", "i", "I", "u", "U", "rri", "e", "OI", "O", "OU"]
    private let consonants = ["k", "kh", "g", "gh", "Ng", "c", "ch", "j", "jh", "NG", "T", "Th", "D", "Dh", "N",
                              "t", "th", "d", "dh", "n", "p", "ph", "b", "bh", "m", "z", "r", "l", "sh", "Sh",
                              "s", "h", "R", "Rh", "y", "t``", "ng", ":", "^", "."]
    private let examples = ["kk", "kSh", "ndr", "str", "jNG", "rk", "kr", "ky", "ami", "bangla", "valobasha", "shuvo"]

    var body: some View {
        PageTitle(page: .avro, subtitle: "Type Bangla the way it sounds. Every example here is converted live by Jolpai's engine.")

        Card {
            SectionLabel(text: "Try it")
            TextField("Type in English letters", text: $trial)
                .textFieldStyle(.plain)
                .font(.system(size: 15, design: .monospaced))
                .padding(10)
                .background(RoundedRectangle(cornerRadius: 10, style: .continuous).fill(Color.primary.opacity(0.05)))
            Text(convert(trial).isEmpty ? " " : convert(trial))
                .font(.custom(Brand.bangla, size: 26).weight(.medium))
                .textSelection(.enabled)
                .animation(Motion.quick, value: trial)
        }
        .rise(1)

        group("Vowels", vowels).rise(2)
        group("Consonants and signs", consonants).rise(3)
        VStack(alignment: .leading, spacing: 8) {
            group("Conjuncts and words", examples)
            Text("Capitals matter: t → ত, T → ট; n → ন, N → ণ. A backtick (`) keeps letters apart.")
                .font(.callout).foregroundColor(.secondary).padding(.leading, 4)
        }
        .rise(4)
    }

    private func convert(_ roman: String) -> String {
        roman.split(separator: " ", omittingEmptySubsequences: false)
            .map { $0.isEmpty ? "" : engine.avroPhonetic(term: String($0)) }
            .joined(separator: " ")
    }

    private func group(_ title: String, _ items: [String]) -> some View {
        VStack(alignment: .leading, spacing: 8) {
            SectionLabel(text: title)
            Card(padding: 14) {
                LazyVGrid(columns: Array(repeating: GridItem(.flexible(), spacing: 8), count: 6), alignment: .leading, spacing: 8) {
                    ForEach(items, id: \.self) { roman in Tile(top: convert(roman), bottom: roman) { trial = roman } }
                }
            }
        }
    }
}

/// A Bangla letter over its Roman keys; it grows a little under the pointer.
private struct Tile: View {
    let top: String
    let bottom: String
    var action: () -> Void = {}
    @State private var hover = false

    var body: some View {
        Button(action: action) {
            VStack(spacing: 2) {
                Text(top).font(.custom(Brand.bangla, size: 20))
                Text(bottom).font(.system(size: 11, design: .monospaced)).foregroundColor(.secondary)
            }
            .frame(maxWidth: .infinity, minHeight: 52)
            .background(RoundedRectangle(cornerRadius: 10, style: .continuous).fill(Brand.olive.opacity(hover ? 0.28 : 0.12)))
            .scaleEffect(hover ? 1.06 : 1)
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .onHover { inside in withAnimation(Motion.hover) { hover = inside } }
        .help("Try \(bottom)")
    }
}

// MARK: - Bijoy layout

private struct BijoyLayoutPage: View {
    private let keys: [String: String] = EngineHost.shared.engine.bijoyKeys()
    private let rows: [[(String, String)]] = [
        [("`", "~"), ("1", "!"), ("2", "@"), ("3", "#"), ("4", "$"), ("5", "%"), ("6", "^"), ("7", "&"), ("8", "*"), ("9", "("), ("0", ")"), ("-", "_"), ("=", "+")],
        [("q", "Q"), ("w", "W"), ("e", "E"), ("r", "R"), ("t", "T"), ("y", "Y"), ("u", "U"), ("i", "I"), ("o", "O"), ("p", "P"), ("[", "{"), ("]", "}"), ("\\", "|")],
        [("a", "A"), ("s", "S"), ("d", "D"), ("f", "F"), ("g", "G"), ("h", "H"), ("j", "J"), ("k", "K"), ("l", "L"), (";", ":"), ("'", "\"")],
        [("z", "Z"), ("x", "X"), ("c", "C"), ("v", "V"), ("b", "B"), ("n", "N"), ("m", "M"), (",", "<"), (".", ">"), ("/", "?")],
    ]
    @State private var trial = "cnfbfv hfQVf"
    @State private var lastKey: String?

    var body: some View {
        PageTitle(page: .bijoy, subtitle: "Each key shows its Bangla letter; the small one on top is with Shift. Type below to see the keys light up.")

        Card {
            SectionLabel(text: "Try it")
            TextField("Type Bijoy-style keys, e.g. dj → কি", text: $trial)
                .textFieldStyle(.plain)
                .font(.system(size: 15, design: .monospaced))
                .padding(10)
                .background(RoundedRectangle(cornerRadius: 10, style: .continuous).fill(Color.primary.opacity(0.05)))
                .onChange(of: trial) { new in
                    guard let c = new.last else { return }
                    withAnimation(Motion.quick) { lastKey = String(c) }
                }
            Text(Self.compose(trial).isEmpty ? " " : Self.compose(trial))
                .font(.custom(Brand.bangla, size: 26).weight(.medium))
                .textSelection(.enabled)
        }
        .rise(1)

        Card(padding: 16) {
            VStack(alignment: .leading, spacing: 6) {
                ForEach(rows.indices, id: \.self) { r in
                    HStack(spacing: 5) {
                        ForEach(rows[r].indices, id: \.self) { k in key(rows[r][k]) }
                    }
                    .padding(.leading, CGFloat(r) * 16)
                }
            }
        }
        .rise(2)

        VStack(alignment: .leading, spacing: 8) {
            SectionLabel(text: "Typing order, as in Bijoy")
            Card {
                rule("ি ে ৈ", "before their letter", "d j → কি,  c j → কে,  d j g N → ক্ষি")
                rule("ো ৌ", "ে, the letter, then া or ৗ", "c j f → কো,  c j X → কৌ")
                rule("র্", "reph after its letter", "j m A → কর্ম,  j m D A → কর্মী")
                rule("্", "g joins letters", "j g N → ক্ষ,  n g j s V → স্কুল")
                rule("আ ই উ", "g before a vowel sign", "g f → আ,  g d → ই,  g a → ঋ")
                rule("র‍্য", "v Z", "v Z f h → র‍্যাব")
            }
        }
        .rise(3)
    }

    /// The Bangla text for a string of Bijoy keys, with the same rules as typing.
    static func compose(_ keys: String) -> String {
        let engine = EngineHost.shared.engine
        engine.bijoyReset()
        var text = ""
        for c in keys {
            if let edit = engine.bijoy(textBefore: text, key: String(c)) {
                let ns = text as NSString
                text = ns.substring(to: ns.length - min(Int(edit.deleteBefore), ns.length)) + edit.insert
            } else {
                text.append(c)
                engine.bijoyReset()
            }
        }
        engine.bijoyReset()
        return text
    }

    private func rule(_ sign: String, _ title: String, _ example: String) -> some View {
        HStack(alignment: .firstTextBaseline, spacing: 12) {
            Text(sign).font(.custom(Brand.bangla, size: 17).weight(.semibold)).frame(width: 58, alignment: .leading)
                .foregroundColor(Brand.oliveDeep)
            Text(title).font(.system(size: 13, weight: .medium)).frame(width: 190, alignment: .leading)
            Text(example).font(.custom(Brand.bangla, size: 13.5)).foregroundColor(.secondary)
        }
    }

    private func key(_ k: (String, String)) -> some View {
        let normal = keys[k.0]
        let shifted = keys[k.1]
        let lit = lastKey == k.0 || lastKey == k.1
        return VStack(spacing: 1) {
            Text(shifted ?? " ").font(.custom(Brand.bangla, size: 11)).foregroundColor(lit ? Brand.ink.opacity(0.7) : .secondary)
            Text(normal ?? k.0).font(normal != nil ? .custom(Brand.bangla, size: 17) : .system(size: 13))
                .foregroundColor(lit ? Brand.ink : (normal != nil ? .primary : .secondary))
            Text(k.0.uppercased()).font(.system(size: 8, weight: .medium, design: .monospaced))
                .foregroundColor(lit ? Brand.ink.opacity(0.6) : .secondary.opacity(0.7))
        }
        .frame(width: 38, height: 52)
        .background(RoundedRectangle(cornerRadius: 8, style: .continuous)
            .fill(lit ? Brand.olive : (normal != nil ? Brand.olive.opacity(0.13) : Color.primary.opacity(0.04))))
        .overlay(RoundedRectangle(cornerRadius: 8, style: .continuous).stroke(Color.primary.opacity(0.08)))
        .shadow(color: lit ? Brand.oliveDeep.opacity(0.4) : .clear, radius: 6, y: 2)
        .scaleEffect(lit ? 1.12 : 1)
        .zIndex(lit ? 1 : 0)
    }
}

// MARK: - Appearance

private struct AppearancePage: View {
    @ObservedObject private var settings = JolpaiSettings.shared
    private let families = JolpaiSettings.banglaFontFamilies()

    var body: some View {
        PageTitle(page: .appearance, subtitle: "The font of Avro's list of choices. The apps you type into keep their own fonts.")

        HStack(alignment: .top, spacing: 14) {
            Card {
                SectionLabel(text: "Font")
                Picker("", selection: $settings.fontName.animation(Motion.quick)) {
                    Text("Kohinoor Bangla (default)").tag("")
                    ForEach(families.filter { $0 != "Kohinoor Bangla" }, id: \.self) { Text($0).tag($0) }
                }
                .labelsHidden()
                SectionLabel(text: "Size")
                HStack {
                    Text("অ").font(.custom(Brand.bangla, size: 12))
                    Slider(value: $settings.fontSize.animation(Motion.quick), in: 13...26, step: 1)
                    Text("অ").font(.custom(Brand.bangla, size: 20))
                }
                Text("\(Int(settings.fontSize)) pt").font(.callout).foregroundColor(.secondary)
            }
            .frame(width: 300)

            Card {
                SectionLabel(text: "Preview")
                VStack(alignment: .leading, spacing: 2) {
                    Text("ami").font(.system(size: 11, design: .monospaced)).foregroundColor(.secondary).padding(.leading, 8)
                    ForEach(Array(["আমি", "আমই", "অমি"].enumerated()), id: \.offset) { i, word in
                        HStack(spacing: 9) {
                            Text("\(i + 1)").font(.system(size: 11, weight: .semibold)).foregroundColor(i == 0 ? Brand.ink.opacity(0.7) : .secondary)
                            Text(word).font(Font(settings.choiceFont)).foregroundColor(i == 0 ? Brand.ink : .primary)
                            Spacer()
                        }
                        .padding(.vertical, 4).padding(.horizontal, 9)
                        .background(RoundedRectangle(cornerRadius: 7, style: .continuous).fill(i == 0 ? Brand.olive : Color.clear))
                    }
                }
                .padding(6)
                .frame(width: 220)
                .background(RoundedRectangle(cornerRadius: 11, style: .continuous).fill(Color(nsColor: .windowBackgroundColor))
                    .shadow(color: .black.opacity(0.12), radius: 10, y: 4))
                .overlay(RoundedRectangle(cornerRadius: 11, style: .continuous).stroke(Color.primary.opacity(0.1)))
                .frame(maxWidth: .infinity)
                .padding(.vertical, 8)
            }
        }
        .rise(1)

        Card(padding: 14) {
            HStack(spacing: 12) {
                IconTile(symbol: "textformat", colors: JolpaiPage.appearance.tint, size: 28)
                Text("Need more Bangla fonts? Free ones: Google Fonts, Ekushey, Codepotro. Install a font with Font Book, then open this page again.")
            }
                .font(.callout).foregroundColor(.secondary)
        }
        .rise(2)
    }
}

// MARK: - About

private struct AboutPage: View {
    var body: some View {
        HStack(spacing: 18) {
            FloatingLogo()
            VStack(alignment: .leading, spacing: 4) {
                Text("Jolpai for Mac").font(.system(size: 28, weight: .bold, design: .rounded)).foregroundColor(.white)
                Text("জলপাই কিবোর্ড · Version \(Bundle.main.infoDictionary?["CFBundleShortVersionString"] as? String ?? "")")
                    .font(.custom(Brand.bangla, size: 13.5)).foregroundColor(.white.opacity(0.85))
                Text("Free, open source, no ads, no tracking.").font(.callout).foregroundColor(.white.opacity(0.85))
            }
            Spacer()
        }
        .padding(24)
        .background(RoundedRectangle(cornerRadius: 20, style: .continuous).fill(Brand.hero))
        .shadow(color: Brand.oliveDeep.opacity(0.3), radius: 14, y: 6)
        .rise(0)

        Card {
            SectionLabel(text: "Part of the Jolpai family")
            Text("The same Bangla engine and AI model as Jolpai Keyboard for Android.").foregroundColor(.secondary)
            HStack(spacing: 10) {
                Link(destination: URL(string: "https://yeamin-talukder.github.io/jolpai-keyboard/")!) {
                    Label("Website", systemImage: "globe")
                }
                .buttonStyle(OliveButtonStyle(prominent: false))
                Link(destination: URL(string: "https://github.com/Yeamin-Talukder/jolpai-keyboard")!) {
                    Label("Source code", systemImage: "chevron.left.forwardslash.chevron.right")
                }
                .buttonStyle(OliveButtonStyle(prominent: false))
            }
        }
        .rise(1)

        Card {
            SectionLabel(text: "Made by")
            HStack(spacing: 12) {
                VStack(alignment: .leading, spacing: 2) {
                    Text("Yeamin Talukder").font(.system(size: 15, weight: .semibold))
                    Link("github.com/Yeamin-Talukder", destination: URL(string: "https://github.com/Yeamin-Talukder")!)
                        .font(.callout)
                }
                Spacer()
                Link(destination: URL(string: "https://github.com/Yeamin-Talukder")!) {
                    Label("GitHub profile", systemImage: "arrow.up.right.square")
                }
                .buttonStyle(OliveButtonStyle(prominent: false))
                .focusable(false)
            }
        }
        .rise(2)

        Card {
            SectionLabel(text: "Credits")
            Text("Avro Phonetic rules from OpenBangla's rupantor (MPL-2.0). Bangla word list and Avro patterns from OpenBangla's upodesh (MIT). Next-word lists from Bangla Wikipedia, the Leipzig Corpora Collection and Tatoeba. The Bangla AI model was trained for Jolpai. Full notices are inside the app (Contents/Resources).")
                .font(.callout).foregroundColor(.secondary).fixedSize(horizontal: false, vertical: true)
        }
        .rise(3)
    }
}
