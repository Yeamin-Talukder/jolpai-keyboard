#include "CandidateList.h"

#include <dwmapi.h>

#include <algorithm>

#include "../common/Jolpai.h"
#include "Module.h"

namespace {

constexpr wchar_t kClass[] = L"JolpaiCandidateList";
constexpr int kMaxRows = 9; // the number keys rely on it: LIST_ROWS in TypingSession.kt
constexpr DWORD kCornerPreference = 33; // DWMWA_WINDOW_CORNER_PREFERENCE, Windows 11
constexpr int kRoundSmall = 3;

constexpr COLORREF kOlive = RGB(0xA3, 0xB8, 0x4A);
constexpr COLORREF kInk = RGB(0x1E, 0x21, 0x18);

struct Colors { COLORREF back, text, faint, border; };

Colors colors() {
    if (jolpai::darkMode()) return {RGB(0x2B, 0x2B, 0x2B), RGB(0xF5, 0xF5, 0xF5), RGB(0xA0, 0xA0, 0xA0), RGB(0x45, 0x45, 0x45)};
    return {RGB(0xFF, 0xFF, 0xFF), RGB(0x1E, 0x21, 0x18), RGB(0x75, 0x75, 0x75), RGB(0xD8, 0xD8, 0xD8)};
}

} // namespace

void CandidateList::setContent(std::vector<std::wstring> choices, int selected, std::wstring typed, std::wstring fontName, int fontSize) {
    if (fontName != fontName_ || fontSize != fontSize_) {
        fontName_ = std::move(fontName);
        fontSize_ = fontSize;
        dropFonts();
    }
    choices_ = std::move(choices);
    typed_ = std::move(typed);
    selected_ = std::clamp(selected, 0, std::max(0, static_cast<int>(choices_.size()) - 1));
    first_ = selected_ < kMaxRows ? 0 : selected_ - kMaxRows + 1;
}

void CandidateList::clear() {
    choices_.clear();
    hide();
}

bool CandidateList::create(HWND owner) {
    if (window_ && owner_ == owner) return true;
    destroy();
    WNDCLASSEXW wc = {};
    wc.cbSize = sizeof wc;
    wc.style = CS_DROPSHADOW | CS_IME;
    wc.lpfnWndProc = windowProc;
    wc.hInstance = module::instance();
    wc.hCursor = LoadCursorW(nullptr, MAKEINTRESOURCEW(32512)); // the arrow
    wc.lpszClassName = kClass;
    RegisterClassExW(&wc); // fails harmlessly when another thread of the app did it
    owner_ = owner;
    window_ = CreateWindowExW(WS_EX_TOOLWINDOW | WS_EX_TOPMOST | WS_EX_NOACTIVATE, kClass, L"Jolpai", WS_POPUP,
                              0, 0, 0, 0, owner, nullptr, module::instance(), this);
    if (window_) DwmSetWindowAttribute(window_, kCornerPreference, &kRoundSmall, sizeof kRoundSmall);
    return window_ != nullptr;
}

void CandidateList::show(HWND owner, const RECT& word) {
    if (choices_.empty() || !create(owner)) return;

    // Move to the word's screen first: the size depends on that screen's scale.
    HMONITOR monitor = MonitorFromRect(&word, MONITOR_DEFAULTTONEAREST);
    MONITORINFO info = {};
    info.cbSize = sizeof info;
    GetMonitorInfoW(monitor, &info);
    SetWindowPos(window_, HWND_TOPMOST, word.left, word.bottom, 0, 0, SWP_NOSIZE | SWP_NOACTIVATE);
    int dpi = static_cast<int>(GetDpiForWindow(window_));
    if (dpi > 0 && dpi != dpi_) {
        dpi_ = dpi;
        dropFonts();
    }

    SIZE size = measure();
    const RECT& screen = info.rcWork;
    int gap = scaled(4);
    int y = word.bottom + gap;
    if (y + size.cy > screen.bottom) y = word.top - gap - size.cy;
    int x = std::max<int>(screen.left, std::min<int>(word.left, screen.right - size.cx));
    y = std::max<int>(screen.top, std::min<int>(y, screen.bottom - size.cy));
    SetWindowPos(window_, HWND_TOPMOST, x, y, size.cx, size.cy, SWP_NOACTIVATE | SWP_SHOWWINDOW);
    InvalidateRect(window_, nullptr, FALSE);
    UpdateWindow(window_);
}

void CandidateList::hide() {
    if (window_) ShowWindow(window_, SW_HIDE);
}

void CandidateList::destroy() {
    if (window_) DestroyWindow(window_);
    window_ = nullptr;
    owner_ = nullptr;
    dropFonts();
}

void CandidateList::unregisterClass() { UnregisterClassW(kClass, module::instance()); }

void CandidateList::makeFonts() {
    if (wordFont_) return;
    LOGFONTW font = {};
    font.lfHeight = -scaled(fontSize_);
    font.lfCharSet = DEFAULT_CHARSET;
    font.lfQuality = CLEARTYPE_QUALITY;
    // Nirmala UI is the Bangla font of Windows 8 and later.
    lstrcpynW(font.lfFaceName, fontName_.empty() ? L"Nirmala UI" : fontName_.c_str(), LF_FACESIZE);
    wordFont_ = CreateFontIndirectW(&font);
    font.lfHeight = -scaled(12);
    lstrcpynW(font.lfFaceName, L"Segoe UI", LF_FACESIZE);
    smallFont_ = CreateFontIndirectW(&font);
}

void CandidateList::dropFonts() {
    if (wordFont_) DeleteObject(wordFont_);
    if (smallFont_) DeleteObject(smallFont_);
    wordFont_ = smallFont_ = nullptr;
}

SIZE CandidateList::measure() {
    makeFonts();
    HDC dc = GetDC(window_);
    HGDIOBJ old = SelectObject(dc, smallFont_);
    TEXTMETRICW metrics;
    GetTextMetricsW(dc, &metrics);
    headHeight_ = metrics.tmHeight + scaled(6);
    SIZE text;
    GetTextExtentPoint32W(dc, L"9", 1, &text);
    numberWidth_ = text.cx;
    GetTextExtentPoint32W(dc, typed_.c_str(), static_cast<int>(typed_.size()), &text);
    int width = text.cx + scaled(20);

    SelectObject(dc, wordFont_);
    GetTextMetricsW(dc, &metrics);
    rowHeight_ = metrics.tmHeight + scaled(4);
    int rows = std::min<int>(kMaxRows, static_cast<int>(choices_.size()));
    for (int i = first_; i < first_ + rows; i++) {
        GetTextExtentPoint32W(dc, choices_[i].c_str(), static_cast<int>(choices_[i].size()), &text);
        width = std::max<int>(width, text.cx + numberWidth_ + scaled(44));
    }
    SelectObject(dc, old);
    ReleaseDC(window_, dc);
    return {std::max(width, scaled(150)), headHeight_ + rows * rowHeight_ + scaled(9)};
}

int CandidateList::rowAt(int y) const {
    if (rowHeight_ == 0 || y < headHeight_ + scaled(4)) return -1;
    int row = (y - headHeight_ - scaled(4)) / rowHeight_;
    int index = first_ + row;
    return row < kMaxRows && index < static_cast<int>(choices_.size()) ? index : -1;
}

void CandidateList::paint(HDC target, const RECT& area) {
    makeFonts();
    // Drawn off screen first, so the list doesn't flicker as the word grows.
    HDC dc = CreateCompatibleDC(target);
    HBITMAP bitmap = CreateCompatibleBitmap(target, area.right, area.bottom);
    HGDIOBJ oldBitmap = SelectObject(dc, bitmap);
    HGDIOBJ oldFont = SelectObject(dc, smallFont_);
    Colors c = colors();

    HBRUSH back = CreateSolidBrush(c.back), border = CreateSolidBrush(c.border);
    FillRect(dc, &area, back);
    FrameRect(dc, &area, border);
    DeleteObject(back);
    DeleteObject(border);
    SetBkMode(dc, TRANSPARENT);

    constexpr UINT kLine = DT_SINGLELINE | DT_VCENTER | DT_NOPREFIX;
    RECT head = {scaled(12), scaled(4), area.right - scaled(8), scaled(4) + headHeight_};
    SetTextColor(dc, c.faint);
    DrawTextW(dc, typed_.c_str(), static_cast<int>(typed_.size()), &head, kLine | DT_END_ELLIPSIS);

    int last = std::min<int>(first_ + kMaxRows, static_cast<int>(choices_.size()));
    for (int i = first_; i < last; i++) {
        int top = headHeight_ + scaled(4) + (i - first_) * rowHeight_;
        RECT row = {scaled(4), top, area.right - scaled(4), top + rowHeight_};
        bool on = i == selected_;
        if (on) {
            HGDIOBJ brush = SelectObject(dc, CreateSolidBrush(kOlive));
            HGDIOBJ pen = SelectObject(dc, GetStockObject(NULL_PEN));
            RoundRect(dc, row.left, row.top, row.right + 1, row.bottom + 1, scaled(8), scaled(8));
            SelectObject(dc, pen);
            DeleteObject(SelectObject(dc, brush));
        }
        wchar_t number[2] = {static_cast<wchar_t>(L'1' + i - first_), 0};
        RECT place = {row.left + scaled(8), row.top, row.right, row.bottom};
        SelectObject(dc, smallFont_);
        SetTextColor(dc, on ? kInk : c.faint);
        DrawTextW(dc, number, 1, &place, kLine);
        place.left += numberWidth_ + scaled(10);
        SelectObject(dc, wordFont_);
        SetTextColor(dc, on ? kInk : c.text);
        DrawTextW(dc, choices_[i].c_str(), static_cast<int>(choices_[i].size()), &place, kLine);
    }

    BitBlt(target, 0, 0, area.right, area.bottom, dc, 0, 0, SRCCOPY);
    SelectObject(dc, oldFont);
    SelectObject(dc, oldBitmap);
    DeleteObject(bitmap);
    DeleteDC(dc);
}

LRESULT CALLBACK CandidateList::windowProc(HWND window, UINT message, WPARAM w, LPARAM l) {
    if (message == WM_NCCREATE) {
        auto* create = reinterpret_cast<CREATESTRUCTW*>(l);
        SetWindowLongPtrW(window, GWLP_USERDATA, reinterpret_cast<LONG_PTR>(create->lpCreateParams));
        return DefWindowProcW(window, message, w, l);
    }
    auto* self = reinterpret_cast<CandidateList*>(GetWindowLongPtrW(window, GWLP_USERDATA));
    if (!self) return DefWindowProcW(window, message, w, l);
    if (message == WM_NCDESTROY) { // also when the app destroys its window, which owns the list
        self->window_ = nullptr;
        self->owner_ = nullptr;
        SetWindowLongPtrW(window, GWLP_USERDATA, 0);
        return DefWindowProcW(window, message, w, l);
    }
    if (!self->window_) return DefWindowProcW(window, message, w, l); // still being created
    return self->handle(message, w, l);
}

LRESULT CandidateList::handle(UINT message, WPARAM w, LPARAM l) {
    switch (message) {
    case WM_MOUSEACTIVATE:
        return MA_NOACTIVATE;
    case WM_ERASEBKGND:
        return 1;
    case WM_PAINT: {
        PAINTSTRUCT ps;
        HDC dc = BeginPaint(window_, &ps);
        RECT area;
        GetClientRect(window_, &area);
        if (area.right > 0 && area.bottom > 0) paint(dc, area);
        EndPaint(window_, &ps);
        return 0;
    }
    case WM_LBUTTONUP: {
        int index = rowAt(static_cast<short>(HIWORD(l)));
        if (index >= 0 && onPick) onPick(index);
        return 0;
    }
    default:
        return DefWindowProcW(window_, message, w, l);
    }
}
