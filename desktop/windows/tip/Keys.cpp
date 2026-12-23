#include "Keys.h"

namespace {

/// The characters of a US keyboard by scan code, plain and with Shift.
constexpr char kPlain[] = "\0\0" "1234567890-=" "\0\0" "qwertyuiop[]" "\0\0" "asdfghjkl;'`" "\0" "\\zxcvbnm,./";
constexpr char kShift[] = "\0\0" "!@#$%^&*()_+" "\0\0" "QWERTYUIOP{}" "\0\0" "ASDFGHJKL:\"~" "\0" "|ZXCVBNM<>?";
static_assert(sizeof kPlain == 0x36 + 1 && sizeof kShift == sizeof kPlain, "one entry for each scan code up to /");

bool down(int key) { return (GetKeyState(key) & 0x8000) != 0; }

} // namespace

Key Key::read(WPARAM virtualKey, LPARAM info, bool bijoy) {
    switch (virtualKey) {
    case VK_SHIFT: case VK_LSHIFT: case VK_RSHIFT:
    case VK_CONTROL: case VK_LCONTROL: case VK_RCONTROL:
    case VK_MENU: case VK_LMENU: case VK_RMENU:
    case VK_LWIN: case VK_RWIN:
    case VK_CAPITAL: case VK_NUMLOCK: case VK_SCROLL:
        return {Ignore, {}};
    }
    if (down(VK_CONTROL) || down(VK_MENU) || down(VK_LWIN) || down(VK_RWIN)) return {};

    const bool shift = down(VK_SHIFT);
    switch (virtualKey) {
    case VK_SPACE: return {Edit, L"space"};
    case VK_BACK: return {Edit, L"back"};
    case VK_RETURN: return {Edit, L"enter"};
    case VK_ESCAPE: return {Edit, L"esc"};
    case VK_UP: return {Edit, L"up"};
    case VK_DOWN: return {Edit, L"down"};
    case VK_TAB: return {Edit, shift ? L"backtab" : L"tab"};
    case VK_MULTIPLY: return {Printable, L"*"};
    case VK_ADD: return {Printable, L"+"};
    case VK_SUBTRACT: return {Printable, L"-"};
    case VK_DECIMAL: return {Printable, L"."};
    case VK_DIVIDE: return {Printable, L"/"};
    case VK_PACKET: return {}; // text from another program, already the character it should be
    }
    if (virtualKey >= VK_NUMPAD0 && virtualKey <= VK_NUMPAD9) {
        return {Printable, std::wstring(1, static_cast<wchar_t>(L'0' + virtualKey - VK_NUMPAD0))};
    }

    if (info & (1 << 24)) return {}; // the arrows and other "extended" keys share codes with letters
    UINT scan = (info >> 16) & 0xFF;
    if (scan == 0) scan = MapVirtualKeyW(static_cast<UINT>(virtualKey), MAPVK_VK_TO_VSC); // sent by a program
    if (scan >= sizeof kPlain - 1 || kPlain[scan] == 0) return {};

    char c = shift ? kShift[scan] : kPlain[scan];
    const bool letter = kPlain[scan] >= 'a' && kPlain[scan] <= 'z';
    if (letter && !bijoy && (GetKeyState(VK_CAPITAL) & 1)) c = shift ? kPlain[scan] : kShift[scan];
    return {Printable, std::wstring(1, static_cast<wchar_t>(c))};
}
