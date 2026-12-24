import Cocoa

/// The list of Avro choices under the word being typed, in Jolpai's olive colours.
/// It never takes focus from the app; a click on a choice types it.
final class CandidatePanel {
    static let shared = CandidatePanel()

    /// Jolpai's brand colours (the logo's olive tile and ink).
    static let olive = NSColor(srgbRed: 0xA3 / 255.0, green: 0xB8 / 255.0, blue: 0x4A / 255.0, alpha: 1)
    static let ink = NSColor(srgbRed: 0x1E / 255.0, green: 0x21 / 255.0, blue: 0x18 / 255.0, alpha: 1)

    private let window: NSPanel
    private let stack = NSStackView()
    private let typedLabel = NSTextField(labelWithString: "")
    private var onPick: ((Int) -> Void)?

    /// At most this many choices are shown; ↓ still reaches the rest.
    private static let maxRows = 9

    /// The first choice shown: the list scrolls to keep the highlighted one in view.
    private static func firstRow(selected: Int) -> Int { max(0, selected - maxRows + 1) }

    /// The choice that the number key [key] picks from the list on screen, or nil when the key is to
    /// be typed: there is no such row, or the word has no letters yet, so a number (123, ১২৩) is
    /// being typed. The same rule as `numberedChoice` in the engine's TypingSession (Windows).
    static func choice(forKey key: Character, typed: String, count: Int, selected: Int) -> Int? {
        guard let digit = key.wholeNumberValue, (1...maxRows).contains(digit),
              typed.contains(where: { $0.isASCII && $0.isLetter }) else { return nil }
        let index = firstRow(selected: selected) + digit - 1
        return index < count ? index : nil
    }

    private init() {
        window = NSPanel(contentRect: .zero, styleMask: [.borderless, .nonactivatingPanel], backing: .buffered, defer: true)
        window.level = .popUpMenu
        window.isOpaque = false
        window.backgroundColor = .clear
        window.hasShadow = true
        window.hidesOnDeactivate = false
        window.isReleasedWhenClosed = false
        window.collectionBehavior = [.canJoinAllSpaces, .fullScreenAuxiliary, .transient]

        let background = NSVisualEffectView()
        background.material = .popover
        background.state = .active
        background.wantsLayer = true
        background.layer?.cornerRadius = 9
        background.layer?.masksToBounds = true

        stack.orientation = .vertical
        stack.alignment = .leading
        stack.spacing = 1
        stack.edgeInsets = NSEdgeInsets(top: 5, left: 5, bottom: 5, right: 5)
        stack.translatesAutoresizingMaskIntoConstraints = false

        typedLabel.font = .monospacedSystemFont(ofSize: 11, weight: .regular)
        typedLabel.textColor = .secondaryLabelColor

        background.addSubview(stack)
        NSLayoutConstraint.activate([
            stack.leadingAnchor.constraint(equalTo: background.leadingAnchor),
            stack.trailingAnchor.constraint(equalTo: background.trailingAnchor),
            stack.topAnchor.constraint(equalTo: background.topAnchor),
            stack.bottomAnchor.constraint(equalTo: background.bottomAnchor),
        ])
        window.contentView = background
    }

    func show(choices: [String], selected: Int, typed: String, caret: NSRect, onPick: @escaping (Int) -> Void) {
        self.onPick = onPick
        stack.arrangedSubviews.forEach { $0.removeFromSuperview() }

        typedLabel.stringValue = "  " + typed
        stack.addArrangedSubview(typedLabel)

        // Keep the highlighted choice in view when it is past the first rows.
        let first = Self.firstRow(selected: selected)
        let shown = Array(choices.indices.dropFirst(first).prefix(Self.maxRows))
        var rows: [CandidateRow] = []
        for (n, index) in shown.enumerated() {
            let row = CandidateRow(number: n + 1, text: choices[index], highlighted: index == selected) { [weak self] in
                self?.onPick?(index)
            }
            rows.append(row)
            stack.addArrangedSubview(row)
        }
        stack.layoutSubtreeIfNeeded()
        let width = max(150, rows.map { $0.fittingSize.width }.max() ?? 0) + 10
        rows.forEach { $0.widthAnchor.constraint(equalToConstant: width - 10).isActive = true }
        let height = stack.fittingSize.height
        window.setFrame(frame(width: width, height: height, caret: caret), display: true)
        window.orderFrontRegardless()
    }

    func hide() {
        window.orderOut(nil)
        onPick = nil
    }

    /// Below the word, or above it near the bottom of the screen; on screen either way.
    private func frame(width: CGFloat, height: CGFloat, caret: NSRect) -> NSRect {
        var anchor = caret
        if anchor == .zero {
            let mouse = NSEvent.mouseLocation
            anchor = NSRect(x: mouse.x, y: mouse.y, width: 0, height: 0)
        }
        let screen = NSScreen.screens.first { $0.frame.contains(anchor.origin) } ?? NSScreen.main
        let visible = screen?.visibleFrame ?? NSRect(x: 0, y: 0, width: 10_000, height: 10_000)
        var x = anchor.minX
        var y = anchor.minY - height - 4
        if y < visible.minY { y = anchor.maxY + 4 }
        x = min(max(x, visible.minX), visible.maxX - width)
        y = min(max(y, visible.minY), visible.maxY - height)
        return NSRect(x: x, y: y, width: width, height: height)
    }
}

/// One choice: its number and the Bangla word; olive when highlighted.
private final class CandidateRow: NSView {
    private let action: () -> Void

    init(number: Int, text: String, highlighted: Bool, action: @escaping () -> Void) {
        self.action = action
        super.init(frame: .zero)
        wantsLayer = true
        layer?.cornerRadius = 6
        layer?.backgroundColor = highlighted ? CandidatePanel.olive.cgColor : NSColor.clear.cgColor

        let numberLabel = NSTextField(labelWithString: "\(number)")
        numberLabel.font = .monospacedDigitSystemFont(ofSize: 11, weight: .medium)
        numberLabel.textColor = highlighted ? CandidatePanel.ink.withAlphaComponent(0.7) : .tertiaryLabelColor

        let word = NSTextField(labelWithString: text)
        word.font = JolpaiSettings.shared.choiceFont
        word.textColor = highlighted ? CandidatePanel.ink : .labelColor

        let row = NSStackView(views: [numberLabel, word])
        row.spacing = 8
        row.edgeInsets = NSEdgeInsets(top: 3, left: 8, bottom: 3, right: 12)
        row.translatesAutoresizingMaskIntoConstraints = false
        addSubview(row)
        NSLayoutConstraint.activate([
            row.leadingAnchor.constraint(equalTo: leadingAnchor),
            row.trailingAnchor.constraint(lessThanOrEqualTo: trailingAnchor),
            row.topAnchor.constraint(equalTo: topAnchor),
            row.bottomAnchor.constraint(equalTo: bottomAnchor),
        ])
    }

    required init?(coder: NSCoder) { fatalError("not used") }

    override func acceptsFirstMouse(for event: NSEvent?) -> Bool { true }

    override func mouseDown(with event: NSEvent) { action() }
}
