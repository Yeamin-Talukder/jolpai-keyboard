import Carbon
import Cocoa
import InputMethodKit
import JolpaiKit

/// One per text field that Jolpai types into. macOS sends it every key press; it returns true
/// for the keys it handled and false to let the app type the key itself.
///
/// - Avro: Roman letters collect into a word, shown converted and underlined in the text with
///   the dictionary's choices in a list below it. Space or Return types the highlighted choice;
///   ↑ ↓ (or Tab) pick another, 1 to 9 type the choice with that number, Esc types the Roman
///   letters as they are.
/// - Bijoy: each key types its Bangla letter (see `BijoyComposer` in the engine). The word is
///   built in place, like Avro's, so ি ে ৈ typed before their letter and reph typed after it are
///   put in the right order in every app (browsers too), then typed when the word ends.
///
/// Avro and Bijoy are two keyboards in the input menu (modes of this input method); macOS tells
/// the controller which one is in use.
@objc(JolpaiInputController)
final class JolpaiInputController: IMKInputController {

    private var settings: JolpaiSettings { JolpaiSettings.shared }

    // Avro: the word being typed.
    private var roman = ""
    private var choices: [String] = []
    private var selected = 0
    /// The text before the word, read when it was started (for the AI model and for learning).
    private var contextBefore = ""

    // Bijoy: the word being typed, and the text before it.
    private var bijoyWord = ""
    private var bijoyContext = ""

    /// What was typed in this field lately, for apps that don't let input methods read their text.
    private var typedHere = ""

    private weak var lastClient: (IMKTextInput & NSObjectProtocol)?

    private var engine: MacEngine { EngineHost.shared.engine }

    // MARK: - Activation and modes

    override func activateServer(_ sender: Any!) {
        super.activateServer(sender)
        // Jolpai's keys are the US keyboard's, whatever layout the Mac otherwise uses.
        (sender as? IMKTextInput)?.overrideKeyboard(withKeyboardNamed: "com.apple.keylayout.US")
        if let layout = KeyboardRegistration.selectedLayout() { settings.layout = layout }
        resetState()
    }

    /// macOS says which of Jolpai's keyboards (Avro or Bijoy) is chosen.
    override func setValue(_ value: Any!, forTag tag: Int, client sender: Any!) {
        if tag == kTextServiceInputModePropertyTag, let mode = value as? String,
           let layout = KeyboardRegistration.layout(forMode: mode) {
            if let client = sender as? (IMKTextInput & NSObjectProtocol) { commitAll(client) }
            settings.layout = layout
            resetState()
        }
        super.setValue(value, forTag: tag, client: sender)
    }

    override func deactivateServer(_ sender: Any!) {
        if let client = sender as? (IMKTextInput & NSObjectProtocol) { commitAll(client) }
        CandidatePanel.shared.hide()
        resetState()
        super.deactivateServer(sender)
    }

    override func recognizedEvents(_ sender: Any!) -> Int {
        Int(NSEvent.EventTypeMask.keyDown.rawValue | NSEvent.EventTypeMask.leftMouseDown.rawValue)
    }

    override func commitComposition(_ sender: Any!) {
        if let client = sender as? (IMKTextInput & NSObjectProtocol) { commitAll(client) }
    }

    // MARK: - Keys

    override func handle(_ event: NSEvent!, client sender: Any!) -> Bool {
        guard let event, let client = sender as? (IMKTextInput & NSObjectProtocol) else { return false }
        lastClient = client
        if event.type == .leftMouseDown {
            // A click moves the cursor: finish the word where it is.
            commitAll(client)
            typedHere = ""
            return false
        }
        guard event.type == .keyDown else { return false }
        switch settings.layout {
        case .avro: return handleAvro(event, client)
        case .bijoy: return handleBijoy(event, client)
        }
    }

    private func handleAvro(_ event: NSEvent, _ client: IMKTextInput & NSObjectProtocol) -> Bool {
        let flags = event.modifierFlags.intersection(.deviceIndependentFlagsMask)
        if !flags.isDisjoint(with: [.command, .control, .option]) {
            commitWord(client) // ⌘S and the like: finish the word, then let the app have the key
            return false
        }
        let key = Int(event.keyCode)

        if roman.isEmpty {
            guard let c = Self.romanCharacter(event) else {
                noteTyped(event)
                return false
            }
            contextBefore = textBefore(client)
            roman = String(c)
            update(client)
            return true
        }

        switch key {
        case kVK_Delete:
            roman.removeLast()
            if roman.isEmpty { cancelWord(client) } else { update(client) }
            return true
        case kVK_Space:
            commitWord(client, then: " ")
            return true
        case kVK_Return, kVK_ANSI_KeypadEnter:
            commitWord(client)
            return true
        case kVK_Escape:
            // The Roman letters as they are (an English word, a name).
            insert(roman, client)
            clearWord()
            return true
        case kVK_DownArrow:
            moveSelection(+1, client)
            return true
        case kVK_UpArrow:
            moveSelection(-1, client)
            return true
        case kVK_Tab:
            moveSelection(flags.contains(.shift) ? -1 : +1, client)
            return true
        case kVK_LeftArrow, kVK_RightArrow, kVK_Home, kVK_End, kVK_PageUp, kVK_PageDown, kVK_ForwardDelete:
            commitWord(client)
            return false
        default:
            if let c = Self.romanCharacter(event) {
                if listShown, let index = CandidatePanel.choice(forKey: c, typed: roman, count: choices.count, selected: selected) {
                    selected = index
                    commitWord(client)
                    return true
                }
                roman.append(c)
                update(client)
                return true
            }
            commitWord(client)
            return false
        }
    }

    private func handleBijoy(_ event: NSEvent, _ client: IMKTextInput & NSObjectProtocol) -> Bool {
        let flags = event.modifierFlags.intersection(.deviceIndependentFlagsMask)
        if !flags.isDisjoint(with: [.command, .control, .option]) {
            commitBijoy(client) // ⌘S and the like: finish the word, then let the app have the key
            return false
        }
        if Int(event.keyCode) == kVK_Delete, !bijoyWord.isEmpty {
            // Delete takes back one character of the word, as in Bijoy.
            var scalars = Array(bijoyWord.unicodeScalars)
            scalars.removeLast()
            while let last = scalars.last, last.value == 0x200C || last.value == 0x200D { scalars.removeLast() }
            bijoyWord = String(String.UnicodeScalarView(scalars))
            engine.bijoyReset()
            showBijoy(client)
            return true
        }
        guard let typed = Self.bijoyKey(event) else {
            commitBijoy(client)
            noteTyped(event)
            return false
        }
        if bijoyWord.isEmpty { bijoyContext = textBefore(client) }
        let before = bijoyContext + bijoyWord
        guard let edit = engine.bijoy(textBefore: before, key: typed) else {
            // Space, Return or punctuation: the word is finished, the app types the key.
            commitBijoy(client)
            noteTyped(event)
            return false
        }
        let remove = Int(edit.deleteBefore)
        let word = bijoyWord as NSString
        if remove <= word.length {
            bijoyWord = word.substring(to: word.length - remove) + edit.insert
        } else {
            // The edit reaches into text typed before the word (a vowel sign after a click into a
            // word): change that text in place.
            commitBijoy(client)
            let selection = client.selectedRange()
            if selection.location != NSNotFound, selection.location >= remove {
                client.insertText(edit.insert, replacementRange: NSRange(location: selection.location - remove, length: remove))
            } else {
                client.insertText(edit.insert, replacementRange: NSRange(location: NSNotFound, length: 0))
            }
            let here = typedHere as NSString
            remember(here.substring(to: here.length - min(remove, here.length)) + edit.insert)
            return true
        }
        showBijoy(client)
        return true
    }

    /// Shows the Bijoy word in place, as Bijoy does: plain text, not underlined.
    private func showBijoy(_ client: IMKTextInput & NSObjectProtocol) {
        let marked = NSAttributedString(string: bijoyWord, attributes: [
            .underlineStyle: 0,
            .markedClauseSegment: 0,
        ])
        client.setMarkedText(marked, selectionRange: NSRange(location: (bijoyWord as NSString).length, length: 0),
                             replacementRange: NSRange(location: NSNotFound, length: 0))
    }

    /// Types the Bijoy word and learns it.
    private func commitBijoy(_ client: IMKTextInput & NSObjectProtocol) {
        engine.bijoyReset()
        guard !bijoyWord.isEmpty else { return }
        let word = bijoyWord
        bijoyWord = ""
        insert(word, client)
        learnBijoyWord(bijoyContext + word)
    }

    /// Finishes whatever word is being typed, Avro or Bijoy.
    private func commitAll(_ client: IMKTextInput & NSObjectProtocol) {
        commitWord(client)
        commitBijoy(client)
    }

    /// The character a key types on a US keyboard, Shift included and Caps Lock ignored
    /// (Bijoy's capitals are other letters, so Caps Lock must not change them).
    private static func bijoyKey(_ event: NSEvent) -> String? {
        guard var s = event.characters, s.count == 1 else { return nil }
        let flags = event.modifierFlags
        if flags.contains(.capsLock), let c = s.first, c.isLetter, c.isASCII {
            s = flags.contains(.shift) ? s.uppercased() : s.lowercased()
        }
        guard let scalar = s.unicodeScalars.first, scalar.value >= 0x20, scalar.value <= 0x7E else { return nil }
        return s
    }

    // MARK: - Avro word

    /// Converts the word again (each key can change the whole word) and shows it.
    private func update(_ client: IMKTextInput & NSObjectProtocol) {
        let result = engine.avro(term: roman, textBefore: contextBefore)
        choices = result.candidates
        selected = choices.isEmpty ? 0 : min(Int(result.selected), choices.count - 1)
        if choices.isEmpty { choices = [roman] }
        showWord(client)
    }

    private func moveSelection(_ step: Int, _ client: IMKTextInput & NSObjectProtocol) {
        guard choices.count > 1 else { return }
        selected = (selected + step + choices.count) % choices.count
        showWord(client)
    }

    /// One choice that is just the letters typed (punctuation, a number) needs no list.
    private var listShown: Bool {
        settings.showChoices && !(choices.count == 1 && choices[0] == roman)
    }

    private func showWord(_ client: IMKTextInput & NSObjectProtocol) {
        let text = choices[selected]
        let marked = NSAttributedString(string: text, attributes: [
            .underlineStyle: NSUnderlineStyle.single.rawValue,
            .markedClauseSegment: 0,
        ])
        client.setMarkedText(marked, selectionRange: NSRange(location: (text as NSString).length, length: 0),
                             replacementRange: NSRange(location: NSNotFound, length: 0))
        if !listShown {
            CandidatePanel.shared.hide()
            return
        }
        CandidatePanel.shared.show(choices: choices, selected: selected, typed: roman, caret: caretRect(client)) { [weak self] index in
            guard let self, let client = self.lastClient, index < self.choices.count else { return }
            self.selected = index
            self.commitWord(client)
        }
    }

    /// Types the highlighted choice (and [suffix]), and remembers the pick.
    private func commitWord(_ client: IMKTextInput & NSObjectProtocol, then suffix: String = "") {
        guard !roman.isEmpty else { return }
        let chosen = choices.indices.contains(selected) ? choices[selected] : engine.avroPhonetic(term: roman)
        insert(chosen + suffix, client)
        engine.commitAvro(term: roman, chosen: chosen, textBefore: contextBefore)
        clearWord()
    }

    /// Backspace removed the last letter: nothing is typed.
    private func cancelWord(_ client: IMKTextInput & NSObjectProtocol) {
        client.setMarkedText("", selectionRange: NSRange(location: 0, length: 0), replacementRange: NSRange(location: NSNotFound, length: 0))
        clearWord()
    }

    private func clearWord() {
        roman = ""
        choices = []
        selected = 0
        CandidatePanel.shared.hide()
    }

    private func resetState() {
        clearWord()
        bijoyWord = ""
        bijoyContext = ""
        typedHere = ""
        engine.bijoyReset()
    }

    // MARK: - Text around the cursor

    private func insert(_ text: String, _ client: IMKTextInput & NSObjectProtocol) {
        client.insertText(text, replacementRange: NSRange(location: NSNotFound, length: 0))
        remember(typedHere + text)
    }

    private func remember(_ text: String) {
        let ns = text as NSString
        typedHere = ns.length > 200 ? ns.substring(from: ns.length - 200) : text
    }

    /// Keeps [typedHere] in step for keys the app types itself.
    private func noteTyped(_ event: NSEvent) {
        switch Int(event.keyCode) {
        case kVK_Return, kVK_ANSI_KeypadEnter: remember(typedHere + "\n")
        case kVK_Delete:
            let ns = typedHere as NSString
            if ns.length > 0 { typedHere = ns.substring(to: ns.length - 1) }
        default:
            if let c = event.characters, c.count == 1, !(c.unicodeScalars.first.map { CharacterSet.controlCharacters.contains($0) } ?? true) {
                remember(typedHere + c)
            } else {
                typedHere = "" // an arrow or other movement: what was typed is no longer before the cursor
            }
        }
    }

    /// Up to 100 characters before the cursor (before the word being typed), from the app if it
    /// allows it, else from what was typed here.
    private func textBefore(_ client: IMKTextInput & NSObjectProtocol) -> String {
        var end = client.selectedRange().location
        let marked = client.markedRange()
        if marked.location != NSNotFound && marked.length > 0 { end = marked.location }
        guard end != NSNotFound else { return typedHere }
        if end == 0 { return "" }
        let start = max(0, end - 100)
        if let text = client.attributedSubstring(from: NSRange(location: start, length: end - start))?.string, !text.isEmpty {
            return text
        }
        return typedHere
    }

    /// Where the word is on screen, to put the list under it.
    private func caretRect(_ client: IMKTextInput & NSObjectProtocol) -> NSRect {
        var rect = NSRect.zero
        _ = client.attributes(forCharacterIndex: 0, lineHeightRectangle: &rect)
        return rect
    }

    private func learnBijoyWord(_ before: String) {
        let ns = before as NSString
        var start = ns.length
        while start > 0 {
            let c = ns.character(at: start - 1)
            if c == 0x20 || c == 0x0A || c == 0x0D || c == 0x09 { break }
            start -= 1
        }
        let word = ns.substring(from: start)
        guard !word.isEmpty else { return }
        engine.learnWord(word: word, textBefore: ns.substring(to: start))
    }

    /// The Roman letter a key types in Avro: printable ASCII except space.
    private static func romanCharacter(_ event: NSEvent) -> Character? {
        guard let s = event.characters, s.count == 1, let scalar = s.unicodeScalars.first,
              scalar.value >= 0x21, scalar.value <= 0x7E else { return nil }
        return Character(scalar)
    }

    // MARK: - Menu in the input menu

    override func menu() -> NSMenu! {
        let menu = NSMenu()
        for layout in JolpaiSettings.Layout.allCases {
            let item = menu.addItem(withTitle: "Jolpai \(layout.shortTitle)", action: #selector(chooseLayout(_:)), keyEquivalent: "")
            item.target = self
            item.representedObject = layout.rawValue
            item.state = settings.layout == layout ? .on : .off
        }
        menu.addItem(.separator())
        menu.addItem(withTitle: "Open Jolpai…", action: #selector(openJolpai(_:)), keyEquivalent: "").target = self
        menu.addItem(withTitle: "Avro guide", action: #selector(openAvroGuide(_:)), keyEquivalent: "").target = self
        menu.addItem(withTitle: "Bijoy-style layout", action: #selector(openBijoyLayout(_:)), keyEquivalent: "").target = self
        return menu
    }

    /// Switches to the other Jolpai keyboard (the same as choosing it in the input menu).
    @objc private func chooseLayout(_ sender: Any?) {
        // IMK passes the menu item in a dictionary; accept the item itself too.
        let item = (sender as? NSMenuItem) ?? ((sender as? [String: Any])?[kIMKCommandMenuItemName] as? NSMenuItem)
        guard let raw = item?.representedObject as? String, let layout = JolpaiSettings.Layout(rawValue: raw) else { return }
        if let client = lastClient { commitAll(client) }
        settings.layout = layout
        resetState()
        KeyboardRegistration.select(layout)
    }

    @objc private func openJolpai(_ sender: Any?) { JolpaiWindowController.shared.open(.welcome) }
    @objc private func openAvroGuide(_ sender: Any?) { JolpaiWindowController.shared.open(.avro) }
    @objc private func openBijoyLayout(_ sender: Any?) { JolpaiWindowController.shared.open(.bijoy) }
}
