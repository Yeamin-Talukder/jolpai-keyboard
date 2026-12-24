#include "Typist.h"

#include <algorithm>
#include <cstdlib>

#include "Engine.h"

namespace {

constexpr char kField = '\x1F'; // between the fields of a message
constexpr char kItem = '\x1E';  // between the choices
constexpr char kMoved = '\x1B'; // in the notes: the cursor may be anywhere now
constexpr size_t kMaxNotes = 200;
constexpr int kRows = 9; // LIST_ROWS in TypingSession.kt, which numbers the rows on screen

// The characters of a US keyboard by key number, plain and with Shift.
constexpr char kPlain[] = "\0\0" "1234567890-=" "\0\0" "qwertyuiop[]" "\0\0" "asdfghjkl;'`" "\0" "\\zxcvbnm,./";
constexpr char kShift[] = "\0\0" "!@#$%^&*()_+" "\0\0" "QWERTYUIOP{}" "\0\0" "ASDFGHJKL:\"~" "\0" "|ZXCVBNM<>?";
static_assert(sizeof kPlain == 0x36 + 1 && sizeof kShift == sizeof kPlain, "one entry for each key up to /");

std::vector<std::string> split(const std::string& s, char separator) {
    std::vector<std::string> parts;
    size_t start = 0;
    for (;;) {
        size_t end = s.find(separator, start);
        parts.push_back(s.substr(start, end == std::string::npos ? end : end - start));
        if (end == std::string::npos) return parts;
        start = end + 1;
    }
}

/// The separators can't be in a message's text.
std::string clean(std::string s) {
    s.erase(std::remove_if(s.begin(), s.end(), [](char c) { return c == kField || c == kItem || c == '\0'; }), s.end());
    return s;
}

bool letter(char c) { return (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z'); }

} // namespace

namespace jolpai {

Typist::Typist() {
    if (engine::start()) session_ = engine::openSession();
}

Typist::~Typist() {
    if (session_) engine::closeSession(session_);
}

Typist::Key Typist::read(const KeyPress& press) const {
    const uint32_t s = press.symbol;
    // Shift, Ctrl, Caps Lock, Alt, Super…; Num Lock and Mode Switch; AltGr and the layout switchers
    if ((s >= 0xFFE1 && s <= 0xFFEE) || s == 0xFF7F || s == 0xFF7E || (s >= 0xFE01 && s <= 0xFE13) || s == 0) return {Key::Ignore, {}};
    if (press.command) return {};
    switch (s) {
    case 0x20: case 0xFF80: return {Key::Edit, "space"};
    case 0xFF08: return {Key::Edit, "back"};
    case 0xFF0D: case 0xFF8D: return {Key::Edit, "enter"};
    case 0xFF1B: return {Key::Edit, "esc"};
    case 0xFF52: case 0xFF97: return {Key::Edit, "up"};
    case 0xFF54: case 0xFF99: return {Key::Edit, "down"};
    case 0xFF09: case 0xFF89: return {Key::Edit, press.shift ? "backtab" : "tab"};
    case 0xFE20: return {Key::Edit, "backtab"};
    }
    if (s >= 0xFFAA && s <= 0xFFB9) return {Key::Printable, std::string(1, static_cast<char>(s - 0xFF80))}; // the number pad
    if (s >= 0xFF00 && s <= 0xFFFF) return {};

    // Jolpai's keys are the US keyboard's, whatever layout the computer otherwise uses.
    char c = 0;
    if (press.code < sizeof kPlain - 1 && kPlain[press.code]) {
        const char plain = kPlain[press.code], shifted = kShift[press.code];
        const bool caps = press.capsLock && letter(plain) && !bijoy_; // Bijoy's capitals are other letters
        c = press.shift != caps ? shifted : plain;
    } else if (s > 0x20 && s < 0x7F) { // an on-screen keyboard
        c = static_cast<char>(s);
        if (bijoy_ && press.capsLock && letter(c)) c = static_cast<char>(press.shift ? (c & ~0x20) : (c | 0x20));
    }
    if (!c) return {};
    return {Key::Printable, std::string(1, c)};
}

/// Remembers a key the app handles itself, for apps that don't show input methods their text.
void Typist::note(const Key& key) {
    if (key.name == "space") notes_ += ' ';
    else if (key.name == "enter") notes_ += '\n';
    else if (key.name == "back") notes_ += '\b';
    else notes_ = kMoved;
    if (notes_.size() > kMaxNotes) notes_ = kMoved;
}

bool Typist::key(const KeyPress& press) {
    if (!session_) return false;
    const Key key = read(press);
    if (key.kind == Key::Ignore) return false;
    const bool wanted = key.kind == Key::Printable ||
        (key.kind == Key::Edit && composing_ && (!bijoy_ || key.name == "space" || key.name == "back"));
    if (wanted && send(key.name, !composing_)) return true;
    // An arrow, Ctrl+S, Enter after a Bijoy word: finish the word, then the app has the key.
    finish();
    note(key);
    return false;
}

void Typist::pick(int row) {
    if (composing_) send("pick:" + std::to_string(first_ + row), false);
}

void Typist::finish() {
    if (composing_) send("commit", false);
}

void Typist::wordTaken() {
    if (composing_) {
        std::string ignored; // learned like any typed word
        engine::request(session_, std::string("K") + kField + (bijoy_ ? "bijoy" : "avro") + kField + "commit" + kField + "0" + kField + kField, ignored);
        composing_ = false;
        hide();
    }
    notes_ = kMoved;
}

void Typist::enterField() {
    wordTaken();
    notes_.clear();
    std::string ignored;
    if (session_) engine::request(session_, "R", ignored);
}

/// Sends one key to the engine and makes the change it answers with. False: not handled.
bool Typist::send(const std::string& key, bool starting) {
    std::string before;
    bool readable = false;
    if (starting) {
        engine::refreshSettings();
        // An app that says it gives its text but hasn't yet looks like an empty field, so an empty
        // answer leaves it to what the engine remembers of the typing here.
        readable = textBefore(before) && !before.empty();
        // Bijoy may change the letters before the word; only do that to text the app showed us.
        if (bijoy_ && !readable) {
            before.clear();
            readable = true;
        }
    }
    std::string answer;
    const std::string message = std::string("K") + kField + (bijoy_ ? "bijoy" : "avro") + kField + key + kField +
        (readable ? "1" : "0") + kField + clean(before) + kField + notes_;
    if (!engine::request(session_, message, answer)) return false;
    notes_.clear();
    const std::vector<std::string> f = split(answer, kField);
    if (f.size() < 8 || f[0] != "1") return false;

    const int deleteBefore = std::atoi(f[1].c_str());
    if (!f[3].empty()) {
        Word word;
        word.text = f[3];
        word.underline = f[4] == "1";
        word.typed = f[6];
        if (!f[7].empty()) {
            const std::vector<std::string> all = split(f[7], kItem);
            const int count = static_cast<int>(all.size());
            const int selected = std::clamp(std::atoi(f[5].c_str()), 0, count - 1);
            word.first = std::max(0, selected - kRows + 1);
            word.highlighted = selected - word.first;
            word.choices.assign(all.begin() + word.first, all.begin() + std::min(count, word.first + kRows));
        }
        first_ = word.first;
        composing_ = true;
        show(word);
        return true;
    }
    if (composing_) {
        composing_ = false;
        hide();
    }
    if (deleteBefore > 0) remove(deleteBefore);
    if (!f[2].empty()) commit(f[2]);
    return true;
}

} // namespace jolpai
