#include "Window.h"

#include <windowsx.h>
#include <d2d1.h>
#include <dwmapi.h>
#include <dwrite.h>
#include <shellapi.h>
#include <wincodec.h>

#include <algorithm>
#include <functional>
#include <map>
#include <string>
#include <tuple>
#include <vector>

#include "../common/ComPtr.h"
#include "../common/Jolpai.h"
#include "Engine.h"
#include "Keyboards.h"
#include "Settings.h"

using jolpai::ComPtr;

namespace {

// All sizes are in 96-per-inch units; Direct2D scales them to the screen.
constexpr float kWidth = 900, kHeight = 640, kSidebar = 214, kLeft = kSidebar + 32, kContent = kWidth - kSidebar - 64;
constexpr wchar_t kClass[] = L"JolpaiWindow";
constexpr UINT_PTR kStatusTimer = 1;
constexpr int kTryBox = 100;
constexpr DWORD kDarkTitleBar = 20; // DWMWA_USE_IMMERSIVE_DARK_MODE

D2D1_COLOR_F rgb(UINT32 hex, float alpha = 1) { return D2D1::ColorF(hex, alpha); }

struct Theme {
    D2D1_COLOR_F page, sidebar, card, line, text, faint, soft, accent, accentText;
};
Theme theme(bool dark) {
    if (dark) return {rgb(0x1F1F1F), rgb(0x272727), rgb(0x2B2B2B), rgb(0xFFFFFF, 0.09f), rgb(0xF5F5F5), rgb(0xB4B4B4), rgb(0xFFFFFF, 0.07f), rgb(0xA3B84A), rgb(0xBFD16E)};
    return {rgb(0xF7F7F5), rgb(0xEDEEE8), rgb(0xFFFFFF), rgb(0x000000, 0.08f), rgb(0x1E2118), rgb(0x5F6358), rgb(0x000000, 0.045f), rgb(0x6E8A2C), rgb(0x55701C)};
}

const wchar_t* const kTitles[] = {L"Welcome", L"Keyboards", L"Avro guide", L"Bijoy-style layout", L"About"};

enum Align { Start, Center, End };
struct Style {
    float size = 14;
    int weight = 400;
    Align align = Start;
    bool middle = false;
    const wchar_t* font = L"Segoe UI";
};

class JolpaiWindow {
public:
    HWND window = nullptr;

    bool create(HINSTANCE instance);
    void show(window::Page page);
    void redraw() { if (window) InvalidateRect(window, nullptr, FALSE); }
    bool translate(MSG& message);

private:
    /// Something that can be clicked, or chosen with Tab and Enter.
    struct Zone {
        D2D1_RECT_F area;
        std::function<void()> action;
    };

    static LRESULT CALLBACK proc(HWND, UINT, WPARAM, LPARAM);
    LRESULT handle(UINT message, WPARAM w, LPARAM l);
    void paint();
    void refreshStatus();
    void layoutTryBox();
    float scale() const { return static_cast<float>(GetDpiForWindow(window)) / 96.f; }
    int zoneAt(LPARAM l) const;

    // Drawing
    void fill(D2D1_RECT_F r, D2D1_COLOR_F c, float radius = 0);
    void outline(D2D1_RECT_F r, D2D1_COLOR_F c, float radius, float width = 1);
    IDWriteTextFormat* format(const Style& s);
    float text(const std::wstring& s, D2D1_RECT_F r, D2D1_COLOR_F c, const Style& style = {});
    void card(D2D1_RECT_F r);
    void button(const std::wstring& label, D2D1_RECT_F r, bool strong, std::function<void()> action);
    void zone(D2D1_RECT_F r, std::function<void()> action, float radius = 8);
    void toggle(float right, float middle, bool on, std::function<void()> action);

    void loadLogo();
    void sidebar();
    float title(const wchar_t* subtitle);
    void welcomePage();
    void keyboardsPage();
    void avroPage();
    void bijoyPage();
    void aboutPage();
    void keyboardCard(float x, float y, float width, keyboards::Which which);
    float settingRow(float y, const wchar_t* name, const wchar_t* detail, bool on, bool settings::Values::*which);
    void tiles(float& y, const wchar_t* heading, const std::vector<const wchar_t*>& roman);

    void setKeyboard(keyboards::Which which, bool on);
    void forget();
    void link(const wchar_t* address) { ShellExecuteW(window, L"open", address, nullptr, nullptr, SW_SHOWNORMAL); }

    ComPtr<ID2D1Factory> d2d_;
    ComPtr<IDWriteFactory> dwrite_;
    ComPtr<ID2D1HwndRenderTarget> target_;
    ComPtr<ID2D1SolidColorBrush> brush_;
    ComPtr<ID2D1Bitmap> logo_;
    std::map<std::tuple<std::wstring, float, int, int, bool>, ComPtr<IDWriteTextFormat>> formats_;

    window::Page page_ = window::Welcome;
    Theme theme_ = theme(false);
    bool dark_ = false;
    std::vector<Zone> zones_;
    int hover_ = -1, focus_ = -1;
    bool keyboardUse_ = false; // Tab was used: show which control has the focus
    bool on_[2] = {false, false};
    HWND tryBox_ = nullptr;
    HFONT tryFont_ = nullptr;
    HBRUSH tryBrush_ = nullptr;
};

JolpaiWindow gWindow;

// ---------------------------------------------------------------- The window

bool JolpaiWindow::create(HINSTANCE instance) {
    if (window) return true;
    if (!d2d_ && FAILED(D2D1CreateFactory(D2D1_FACTORY_TYPE_SINGLE_THREADED, __uuidof(ID2D1Factory), nullptr, d2d_.outVoid()))) return false;
    if (!dwrite_ && FAILED(DWriteCreateFactory(DWRITE_FACTORY_TYPE_SHARED, __uuidof(IDWriteFactory), reinterpret_cast<IUnknown**>(dwrite_.outVoid())))) return false;

    WNDCLASSEXW wc = {};
    wc.cbSize = sizeof wc;
    wc.lpfnWndProc = proc;
    wc.hInstance = instance;
    wc.hIcon = wc.hIconSm = LoadIconW(instance, MAKEINTRESOURCEW(1));
    wc.hCursor = LoadCursorW(nullptr, MAKEINTRESOURCEW(32512)); // the arrow
    wc.lpszClassName = kClass;
    RegisterClassExW(&wc);

    constexpr DWORD style = WS_OVERLAPPED | WS_CAPTION | WS_SYSMENU | WS_MINIMIZEBOX | WS_CLIPCHILDREN;
    window = CreateWindowExW(0, kClass, L"Jolpai", style, CW_USEDEFAULT, CW_USEDEFAULT, 100, 100, nullptr, nullptr, instance, this);
    if (!window) return false;

    UINT dpi = GetDpiForWindow(window);
    RECT size = {0, 0, MulDiv(static_cast<int>(kWidth), static_cast<int>(dpi), 96), MulDiv(static_cast<int>(kHeight), static_cast<int>(dpi), 96)};
    AdjustWindowRectExForDpi(&size, style, FALSE, 0, dpi);
    MONITORINFO info = {};
    info.cbSize = sizeof info;
    GetMonitorInfoW(MonitorFromWindow(window, MONITOR_DEFAULTTONEAREST), &info);
    int w = size.right - size.left, h = size.bottom - size.top;
    int x = info.rcWork.left + (info.rcWork.right - info.rcWork.left - w) / 2;
    int y = std::max<int>(info.rcWork.top, info.rcWork.top + (info.rcWork.bottom - info.rcWork.top - h) / 2);
    SetWindowPos(window, nullptr, x, y, w, h, SWP_NOZORDER | SWP_NOACTIVATE);

    // A real text box, to try the keyboards right here.
    tryBox_ = CreateWindowExW(0, L"EDIT", L"", WS_CHILD | WS_TABSTOP | ES_MULTILINE | ES_AUTOVSCROLL, 0, 0, 10, 10, window,
                              reinterpret_cast<HMENU>(static_cast<INT_PTR>(kTryBox)), instance, nullptr);
    layoutTryBox();
    SendMessageW(window, WM_SETTINGCHANGE, 0, 0); // picks the light or dark colours
    refreshStatus();
    SetTimer(window, kStatusTimer, 2000, nullptr);
    return true;
}

void JolpaiWindow::layoutTryBox() {
    if (!tryBox_) return;
    float s = scale();
    MoveWindow(tryBox_, static_cast<int>((kLeft + 32) * s), static_cast<int>(497 * s), static_cast<int>((kContent - 64) * s), static_cast<int>(64 * s), TRUE);
    HFONT font = CreateFontW(-static_cast<int>(19 * s), 0, 0, 0, FW_NORMAL, FALSE, FALSE, FALSE, DEFAULT_CHARSET, 0, 0, CLEARTYPE_QUALITY, 0, L"Nirmala UI");
    SendMessageW(tryBox_, WM_SETFONT, reinterpret_cast<WPARAM>(font), TRUE);
    if (tryFont_) DeleteObject(tryFont_);
    tryFont_ = font;
}

void JolpaiWindow::show(window::Page page) {
    page_ = page;
    zones_.clear();
    hover_ = focus_ = -1;
    ShowWindow(tryBox_, page == window::Welcome ? SW_SHOW : SW_HIDE);
    refreshStatus();
    if (IsIconic(window)) ShowWindow(window, SW_RESTORE);
    ShowWindow(window, SW_SHOW);
    SetForegroundWindow(window);
    redraw();
}

void JolpaiWindow::refreshStatus() {
    bool avro = keyboards::isOn(keyboards::Avro), bijoy = keyboards::isOn(keyboards::Bijoy);
    if (avro != on_[0] || bijoy != on_[1]) redraw();
    on_[0] = avro;
    on_[1] = bijoy;
}

int JolpaiWindow::zoneAt(LPARAM l) const {
    float x = static_cast<float>(GET_X_LPARAM(l)) / scale(), y = static_cast<float>(GET_Y_LPARAM(l)) / scale();
    for (int i = static_cast<int>(zones_.size()) - 1; i >= 0; i--) {
        const D2D1_RECT_F& r = zones_[static_cast<size_t>(i)].area;
        if (x >= r.left && x < r.right && y >= r.top && y < r.bottom) return i;
    }
    return -1;
}

bool JolpaiWindow::translate(MSG& m) {
    if (!window || m.message != WM_KEYDOWN || (m.hwnd != window && m.hwnd != tryBox_)) return false;
    if (m.wParam == VK_ESCAPE && m.hwnd == window) {
        ShowWindow(window, SW_HIDE);
        return true;
    }
    if (m.wParam == VK_TAB) {
        int count = static_cast<int>(zones_.size());
        const bool back = GetKeyState(VK_SHIFT) < 0;
        const bool box = page_ == window::Welcome; // the text box comes after the last zone
        int at = m.hwnd == tryBox_ ? count : focus_;
        int stops = count + (box ? 1 : 0);
        if (stops == 0) return true;
        at = at < 0 ? (back ? stops - 1 : 0) : (at + (back ? -1 : 1) + stops) % stops;
        keyboardUse_ = true;
        focus_ = at < count ? at : -1;
        SetFocus(at < count ? window : tryBox_);
        redraw();
        return true;
    }
    if (m.hwnd == window && (m.wParam == VK_RETURN || m.wParam == VK_SPACE) && focus_ >= 0 && focus_ < static_cast<int>(zones_.size())) {
        auto action = zones_[static_cast<size_t>(focus_)].action;
        action();
        redraw();
        return true;
    }
    return false;
}

LRESULT CALLBACK JolpaiWindow::proc(HWND h, UINT message, WPARAM w, LPARAM l) {
    if (message == WM_NCCREATE) {
        SetWindowLongPtrW(h, GWLP_USERDATA, reinterpret_cast<LONG_PTR>(reinterpret_cast<CREATESTRUCTW*>(l)->lpCreateParams));
        return DefWindowProcW(h, message, w, l);
    }
    auto* self = reinterpret_cast<JolpaiWindow*>(GetWindowLongPtrW(h, GWLP_USERDATA));
    return self && self->window ? self->handle(message, w, l) : DefWindowProcW(h, message, w, l);
}

LRESULT JolpaiWindow::handle(UINT message, WPARAM w, LPARAM l) {
    switch (message) {
    case WM_PAINT: {
        PAINTSTRUCT ps;
        BeginPaint(window, &ps);
        paint();
        EndPaint(window, &ps);
        return 0;
    }
    case WM_ERASEBKGND:
        return 1;
    case WM_CLOSE: // the engine keeps running for the keyboard
        ShowWindow(window, SW_HIDE);
        return 0;
    case WM_TIMER:
        if (IsWindowVisible(window)) refreshStatus();
        return 0;
    case WM_SIZE:
        if (target_) target_->Resize(D2D1::SizeU(LOWORD(l), HIWORD(l)));
        return 0;
    case WM_DPICHANGED: {
        const RECT* r = reinterpret_cast<const RECT*>(l);
        if (target_) target_->SetDpi(LOWORD(w), LOWORD(w));
        SetWindowPos(window, nullptr, r->left, r->top, r->right - r->left, r->bottom - r->top, SWP_NOZORDER | SWP_NOACTIVATE);
        layoutTryBox();
        redraw();
        return 0;
    }
    case WM_SETTINGCHANGE: {
        dark_ = jolpai::darkMode();
        theme_ = theme(dark_);
        BOOL dark = dark_;
        DwmSetWindowAttribute(window, kDarkTitleBar, &dark, sizeof dark);
        if (tryBrush_) DeleteObject(tryBrush_);
        tryBrush_ = CreateSolidBrush(dark_ ? RGB(0x2B, 0x2B, 0x2B) : RGB(0xFF, 0xFF, 0xFF));
        InvalidateRect(tryBox_, nullptr, TRUE);
        redraw();
        return 0;
    }
    case WM_CTLCOLOREDIT: {
        HDC dc = reinterpret_cast<HDC>(w);
        SetTextColor(dc, dark_ ? RGB(0xF5, 0xF5, 0xF5) : RGB(0x1E, 0x21, 0x18));
        SetBkColor(dc, dark_ ? RGB(0x2B, 0x2B, 0x2B) : RGB(0xFF, 0xFF, 0xFF));
        return reinterpret_cast<LRESULT>(tryBrush_);
    }
    case WM_MOUSEMOVE: {
        int at = zoneAt(l);
        if (at != hover_) {
            hover_ = at;
            redraw();
            TRACKMOUSEEVENT track = {sizeof track, TME_LEAVE, window, 0};
            TrackMouseEvent(&track);
        }
        return 0;
    }
    case WM_MOUSELEAVE:
        hover_ = -1;
        redraw();
        return 0;
    case WM_SETCURSOR:
        if (LOWORD(l) == HTCLIENT && reinterpret_cast<HWND>(w) == window) {
            SetCursor(LoadCursorW(nullptr, MAKEINTRESOURCEW(hover_ >= 0 ? 32649 : 32512))); // the hand or the arrow
            return TRUE;
        }
        break;
    case WM_LBUTTONDOWN:
        keyboardUse_ = false;
        focus_ = -1;
        SetFocus(window);
        redraw();
        return 0;
    case WM_LBUTTONUP: {
        int at = zoneAt(l);
        if (at >= 0) {
            auto action = zones_[static_cast<size_t>(at)].action; // a copy: the action may change the page
            action();
            redraw();
        }
        return 0;
    }
    }
    return DefWindowProcW(window, message, w, l);
}

// ---------------------------------------------------------------- Drawing

void JolpaiWindow::fill(D2D1_RECT_F r, D2D1_COLOR_F c, float radius) {
    brush_->SetColor(c);
    if (radius > 0) target_->FillRoundedRectangle(D2D1::RoundedRect(r, radius, radius), brush_.get());
    else target_->FillRectangle(r, brush_.get());
}

void JolpaiWindow::outline(D2D1_RECT_F r, D2D1_COLOR_F c, float radius, float width) {
    brush_->SetColor(c);
    r = D2D1::RectF(r.left + width / 2, r.top + width / 2, r.right - width / 2, r.bottom - width / 2);
    target_->DrawRoundedRectangle(D2D1::RoundedRect(r, radius, radius), brush_.get(), width);
}

IDWriteTextFormat* JolpaiWindow::format(const Style& s) {
    auto& f = formats_[{s.font, s.size, s.weight, s.align, s.middle}];
    if (!f) {
        // Bangla falls back to Nirmala UI by itself.
        if (FAILED(dwrite_->CreateTextFormat(s.font, nullptr, static_cast<DWRITE_FONT_WEIGHT>(s.weight), DWRITE_FONT_STYLE_NORMAL,
                                             DWRITE_FONT_STRETCH_NORMAL, s.size, L"en-us", f.out()))) return nullptr;
        f->SetTextAlignment(s.align == Center ? DWRITE_TEXT_ALIGNMENT_CENTER : s.align == End ? DWRITE_TEXT_ALIGNMENT_TRAILING : DWRITE_TEXT_ALIGNMENT_LEADING);
        f->SetParagraphAlignment(s.middle ? DWRITE_PARAGRAPH_ALIGNMENT_CENTER : DWRITE_PARAGRAPH_ALIGNMENT_NEAR);
    }
    return f.get();
}

/// Draws [s] wrapped into [r] and returns its height.
float JolpaiWindow::text(const std::wstring& s, D2D1_RECT_F r, D2D1_COLOR_F c, const Style& style) {
    IDWriteTextFormat* f = format(style);
    ComPtr<IDWriteTextLayout> layout;
    if (!f || FAILED(dwrite_->CreateTextLayout(s.c_str(), static_cast<UINT32>(s.size()), f, r.right - r.left, r.bottom - r.top, layout.out()))) return 0;
    brush_->SetColor(c);
    target_->DrawTextLayout(D2D1::Point2F(r.left, r.top), layout.get(), brush_.get());
    DWRITE_TEXT_METRICS m = {};
    layout->GetMetrics(&m);
    return m.height;
}

void JolpaiWindow::card(D2D1_RECT_F r) {
    fill(r, theme_.card, 14);
    outline(r, theme_.line, 14);
}

void JolpaiWindow::zone(D2D1_RECT_F r, std::function<void()> action, float radius) {
    if (keyboardUse_ && focus_ == static_cast<int>(zones_.size())) {
        outline(D2D1::RectF(r.left - 3, r.top - 3, r.right + 3, r.bottom + 3), theme_.accent, radius + 3, 2);
    }
    zones_.push_back({r, std::move(action)});
}

void JolpaiWindow::button(const std::wstring& label, D2D1_RECT_F r, bool strong, std::function<void()> action) {
    const bool over = hover_ == static_cast<int>(zones_.size());
    const float radius = (r.bottom - r.top) / 2;
    if (strong) fill(r, rgb(over ? 0x5F7826 : 0x6E8A2C), radius);
    else fill(r, rgb(0xA3B84A, over ? 0.32f : 0.2f), radius);
    text(label, r, strong ? rgb(0xFFFFFF) : theme_.accentText, {13.5f, 600, Center, true});
    zone(r, std::move(action), radius);
}

void JolpaiWindow::toggle(float right, float middle, bool on, std::function<void()> action) {
    D2D1_RECT_F r = D2D1::RectF(right - 42, middle - 11, right, middle + 11);
    fill(r, on ? rgb(0x6E8A2C) : (dark_ ? rgb(0x5A5A5A) : rgb(0xB9BBB2)), 11);
    brush_->SetColor(rgb(0xFFFFFF));
    target_->FillEllipse(D2D1::Ellipse(D2D1::Point2F(on ? right - 11 : right - 31, middle), 8, 8), brush_.get());
    zone(r, std::move(action), 11);
}

void JolpaiWindow::paint() {
    if (!target_) {
        RECT area;
        GetClientRect(window, &area);
        float dpi = static_cast<float>(GetDpiForWindow(window));
        if (FAILED(d2d_->CreateHwndRenderTarget(D2D1::RenderTargetProperties(D2D1_RENDER_TARGET_TYPE_DEFAULT, D2D1::PixelFormat(), dpi, dpi),
                                                D2D1::HwndRenderTargetProperties(window, D2D1::SizeU(static_cast<UINT32>(area.right), static_cast<UINT32>(area.bottom))),
                                                target_.out())) ||
            FAILED(target_->CreateSolidColorBrush(theme_.text, brush_.out()))) {
            target_.reset();
            return;
        }
    }
    target_->BeginDraw();
    target_->Clear(theme_.page);
    zones_.clear();
    sidebar();
    switch (page_) {
    case window::Keyboards: keyboardsPage(); break;
    case window::AvroGuide: avroPage(); break;
    case window::BijoyLayout: bijoyPage(); break;
    case window::About: aboutPage(); break;
    default: welcomePage(); break;
    }
    if (target_->EndDraw() == static_cast<HRESULT>(D2DERR_RECREATE_TARGET)) {
        logo_.reset();
        brush_.reset();
        target_.reset();
        redraw();
    }
}

// ---------------------------------------------------------------- The pages

/// The app's icon, for the sidebar.
void JolpaiWindow::loadLogo() {
    int size = static_cast<int>(40 * scale());
    HICON icon = static_cast<HICON>(LoadImageW(GetModuleHandleW(nullptr), MAKEINTRESOURCEW(1), IMAGE_ICON, size, size, 0));
    if (!icon) return;
    ComPtr<IWICImagingFactory> images;
    ComPtr<IWICBitmap> bitmap;
    ComPtr<IWICFormatConverter> converted;
    if (SUCCEEDED(CoCreateInstance(CLSID_WICImagingFactory, nullptr, CLSCTX_INPROC_SERVER, __uuidof(IWICImagingFactory), images.outVoid())) &&
        SUCCEEDED(images->CreateBitmapFromHICON(icon, bitmap.out())) && SUCCEEDED(images->CreateFormatConverter(converted.out())) &&
        SUCCEEDED(converted->Initialize(bitmap.get(), GUID_WICPixelFormat32bppPBGRA, WICBitmapDitherTypeNone, nullptr, 0, WICBitmapPaletteTypeCustom))) {
        target_->CreateBitmapFromWicBitmap(converted.get(), nullptr, logo_.out());
    }
    DestroyIcon(icon);
}

void JolpaiWindow::sidebar() {
    fill(D2D1::RectF(0, 0, kSidebar, kHeight), theme_.sidebar);
    if (!logo_) loadLogo();
    if (logo_) target_->DrawBitmap(logo_.get(), D2D1::RectF(18, 23, 58, 63));
    text(L"Jolpai", D2D1::RectF(68, 22, kSidebar, 46), theme_.text, {17, 700});
    text(L"জলপাই কিবোর্ড", D2D1::RectF(68, 44, kSidebar, 66), theme_.faint, {11.5f, 400, Start, false, L"Nirmala UI"});
    for (int i = 0; i < window::PageCount; i++) {
        float y = 92 + static_cast<float>(i) * 40;
        D2D1_RECT_F r = D2D1::RectF(12, y, kSidebar - 12, y + 36);
        if (page_ == i) {
            fill(r, rgb(0xA3B84A, dark_ ? 0.28f : 0.38f), 8);
            fill(D2D1::RectF(12, y + 10, 15, y + 26), theme_.accent, 1.5f);
        } else if (hover_ == static_cast<int>(zones_.size())) {
            fill(r, theme_.soft, 8);
        }
        text(kTitles[i], D2D1::RectF(26, y, kSidebar - 16, y + 36), theme_.text, {14, page_ == i ? 600 : 400, Start, true});
        zone(r, [this, i] {
            bool keyboard = keyboardUse_;
            int focus = focus_;
            show(static_cast<window::Page>(i));
            if (keyboard) focus_ = focus;
        });
    }
}

float JolpaiWindow::title(const wchar_t* subtitle) {
    text(kTitles[page_], D2D1::RectF(kLeft, 26, kLeft + kContent, 64), theme_.text, {26, 700});
    float h = text(subtitle, D2D1::RectF(kLeft, 64, kLeft + kContent, 120), theme_.faint, {13.5f});
    return 64 + h + 18;
}

void JolpaiWindow::welcomePage() {
    const float right = kLeft + kContent;
    fill(D2D1::RectF(kLeft, 28, right, 146), rgb(0x6E8A2C), 16);
    text(L"স্বাগতম", D2D1::RectF(kLeft + 26, 46, right, 72), rgb(0xFFFFFF, 0.9f), {15, 500, Start, false, L"Nirmala UI"});
    text(L"Welcome to Jolpai", D2D1::RectF(kLeft + 26, 68, right, 110), rgb(0xFFFFFF), {28, 700});
    text(L"Bangla in every app on this PC.", D2D1::RectF(kLeft + 26, 108, right, 132), rgb(0xFFFFFF, 0.92f), {13.5f});

    const bool any = on_[0] || on_[1];
    card(D2D1::RectF(kLeft, 162, right, 238));
    text(any ? L"Jolpai is ready" : L"Turn on Jolpai", D2D1::RectF(kLeft + 20, 176, right - 150, 200), theme_.text, {15, 600});
    text(any ? L"Press Windows + Space, or click the language in the taskbar, and choose Jolpai."
             : L"Adds Jolpai Avro and Jolpai Bijoy-style to your Windows keyboards.",
         D2D1::RectF(kLeft + 20, 199, right - (any ? 20 : 150), 236), theme_.faint, {13});
    if (!any) {
        button(L"Turn on", D2D1::RectF(right - 126, 183, right - 20, 217), true, [this] {
            setKeyboard(keyboards::Avro, true);
            setKeyboard(keyboards::Bijoy, true);
        });
    }

    const struct { const wchar_t *head, *body; } tips[] = {
        {L"Pick a keyboard", L"Jolpai Avro or Jolpai Bijoy-style, with Windows + Space."},
        {L"Type", L"Avro: Bangla in English letters. Bijoy-style: the classic Bijoy keys."},
        {L"Choose", L"Space types the first choice. ↑ ↓ or a number pick another, Esc keeps English."},
    };
    const float w = (kContent - 24) / 3;
    for (int i = 0; i < 3; i++) {
        float x = kLeft + static_cast<float>(i) * (w + 12);
        card(D2D1::RectF(x, 254, x + w, 366));
        text(tips[i].head, D2D1::RectF(x + 16, 268, x + w - 12, 292), theme_.text, {14, 600});
        text(tips[i].body, D2D1::RectF(x + 16, 292, x + w - 12, 364), theme_.faint, {12.5f});
    }

    text(L"Private: everything runs on this PC. Nothing you type is sent anywhere.",
         D2D1::RectF(kLeft + 4, 384, right, 406), theme_.faint, {13});
    card(D2D1::RectF(kLeft, 446, right, 580));
    text(L"Try it here", D2D1::RectF(kLeft + 32, 461, right, 486), theme_.text, {14, 600});
    outline(D2D1::RectF(kLeft + 24, 490, right - 24, 568), theme_.line, 8);
}

void JolpaiWindow::keyboardCard(float x, float y, float width, keyboards::Which which) {
    const bool avro = which == keyboards::Avro;
    card(D2D1::RectF(x, y, x + width, y + 112));
    fill(D2D1::RectF(x + 16, y + 18, x + 58, y + 60), rgb(avro ? 0x6E8A2C : 0x3F521A), 11);
    text(avro ? L"অ" : L"ক", D2D1::RectF(x + 16, y + 18, x + 58, y + 60), rgb(0xFFFFFF), {21, 600, Center, true, L"Nirmala UI"});
    text(avro ? L"Jolpai Avro" : L"Jolpai Bijoy-style", D2D1::RectF(x + 70, y + 17, x + width - 64, y + 40), theme_.text, {15, 600});
    text(avro ? L"Type the way it sounds:\nami → আমি" : L"The classic Bijoy key\narrangement, in Unicode", D2D1::RectF(x + 70, y + 40, x + width - 12, y + 84), theme_.faint, {12.5f});
    toggle(x + width - 16, y + 30, on_[which], [this, which] { setKeyboard(which, !on_[which]); });
}

float JolpaiWindow::settingRow(float y, const wchar_t* name, const wchar_t* detail, bool on, bool settings::Values::*which) {
    text(name, D2D1::RectF(kLeft + 20, y, kLeft + kContent - 80, y + 22), theme_.text, {14, 500});
    text(detail, D2D1::RectF(kLeft + 20, y + 21, kLeft + kContent - 80, y + 42), theme_.faint, {12.5f});
    toggle(kLeft + kContent - 20, y + 20, on, [which] {
        settings::Values v = settings::get();
        v.*which = !(v.*which);
        settings::change(v);
    });
    return y + 56;
}

void JolpaiWindow::keyboardsPage() {
    float y = title(L"Keep both keyboards and switch with Windows + Space, or keep just one.");
    const float half = (kContent - 14) / 2;
    keyboardCard(kLeft, y, half, keyboards::Avro);
    keyboardCard(kLeft + half + 14, y, half, keyboards::Bijoy);
    y += 128;

    settings::Values v = settings::get();
    card(D2D1::RectF(kLeft, y, kLeft + kContent, y + 236));
    float row = y + 14;
    row = settingRow(row, L"Rank choices with the Bangla AI model", L"The model reads the sentence so far and puts the likeliest word first.", v.aiRanking, &settings::Values::aiRanking);
    row = settingRow(row, L"Show the list of choices", L"Off: the best word is typed, with no list under it.", v.showChoices, &settings::Values::showChoices);
    row = settingRow(row, L"Learn from my typing", L"Words you pick and type come first next time. Kept only on this PC.", v.learning, &settings::Values::learning);
    text(L"Size of the choices", D2D1::RectF(kLeft + 20, row + 6, kLeft + 300, row + 30), theme_.text, {14, 500});
    const float right = kLeft + kContent - 20;
    auto size = [](int step) {
        settings::Values now = settings::get();
        now.fontSize = std::clamp(now.fontSize + step, 12, 32);
        settings::change(now);
    };
    button(L"−", D2D1::RectF(right - 116, row + 2, right - 84, row + 34), false, [size] { size(-1); });
    text(std::to_wstring(v.fontSize), D2D1::RectF(right - 84, row + 2, right - 32, row + 34), theme_.text, {14, 600, Center, true});
    button(L"+", D2D1::RectF(right - 32, row + 2, right, row + 34), false, [size] { size(1); });

    y += 252;
    button(L"Forget learned words…", D2D1::RectF(kLeft, y, kLeft + 190, y + 34), false, [this] { forget(); });
}

void JolpaiWindow::tiles(float& y, const wchar_t* heading, const std::vector<const wchar_t*>& roman) {
    constexpr int kColumns = 11;
    text(heading, D2D1::RectF(kLeft, y, kLeft + kContent, y + 20), theme_.faint, {12, 600});
    y += 22;
    const float w = (kContent - (kColumns - 1) * 6) / kColumns;
    int n = 0;
    for (const wchar_t* r : roman) {
        float x = kLeft + static_cast<float>(n % kColumns) * (w + 6), top = y + static_cast<float>(n / kColumns) * 54;
        fill(D2D1::RectF(x, top, x + w, top + 48), theme_.card, 8);
        outline(D2D1::RectF(x, top, x + w, top + 48), theme_.line, 8);
        text(engine::convert(r), D2D1::RectF(x, top + 2, x + w, top + 30), theme_.text, {16, 500, Center, true, L"Nirmala UI"});
        text(r, D2D1::RectF(x, top + 28, x + w, top + 46), theme_.accentText, {11, 400, Center, true, L"Consolas"});
        n++;
    }
    y += static_cast<float>((n + kColumns - 1) / kColumns) * 54 + 8;
}

void JolpaiWindow::avroPage() {
    float y = title(L"Type Bangla the way it sounds. Every example is converted by Jolpai's engine.");
    tiles(y, L"VOWELS", {L"o", L"a", L"i", L"I", L"u", L"U", L"rri", L"e", L"OI", L"O", L"OU"});
    tiles(y, L"CONSONANTS AND SIGNS", {L"k", L"kh", L"g", L"gh", L"Ng", L"c", L"ch", L"j", L"jh", L"NG", L"T", L"Th", L"D", L"Dh",
                                       L"N", L"t", L"th", L"d", L"dh", L"n", L"p", L"ph", L"b", L"bh", L"m", L"z", L"r", L"l", L"sh",
                                       L"Sh", L"s", L"h", L"R", L"Rh", L"y", L"t``", L"ng", L":", L"^", L"."});
    tiles(y, L"CONJUNCTS AND WORDS", {L"kk", L"kSh", L"ndr", L"str", L"jNG", L"rk", L"kr", L"ky", L"ami", L"bangla", L"shuvo"});
    text(L"Capitals matter: t → ত, T → ট; n → ন, N → ণ. A backtick (`) keeps letters apart.",
         D2D1::RectF(kLeft, y, kLeft + kContent, y + 40), theme_.faint, {13});
}

void JolpaiWindow::bijoyPage() {
    float y = title(L"Each key shows what it types, and above it what it types with Shift.");
    const struct { float indent; const wchar_t *plain, *shift; } rows[] = {
        {0, L"`1234567890-=", L"~!@#$%^&*()_+"},
        {24, L"qwertyuiop[]\\", L"QWERTYUIOP{}|"},
        {34, L"asdfghjkl;'", L"ASDFGHJKL:\""},
        {54, L"zxcvbnm,./", L"ZXCVBNM<>?"},
    };
    constexpr float kKey = 41, kGap = 4.5f;
    for (const auto& row : rows) {
        for (size_t i = 0; row.plain[i]; i++) {
            float x = kLeft + row.indent + static_cast<float>(i) * (kKey + kGap);
            D2D1_RECT_F r = D2D1::RectF(x, y, x + kKey, y + 62);
            std::wstring plain = engine::bijoyKey(row.plain[i]), shift = engine::bijoyKey(row.shift[i]);
            fill(r, plain.empty() && shift.empty() ? theme_.soft : theme_.card, 7);
            outline(r, theme_.line, 7);
            text(shift, D2D1::RectF(x, y + 2, x + kKey, y + 26), theme_.accentText, {14, 500, Center, true, L"Nirmala UI"});
            text(plain, D2D1::RectF(x, y + 22, x + kKey, y + 48), theme_.text, {16, 500, Center, true, L"Nirmala UI"});
            text(std::wstring(1, row.plain[i]), D2D1::RectF(x, y + 45, x + kKey, y + 60), theme_.faint, {10, 400, Center, true, L"Consolas"});
        }
        y += 62 + kGap;
    }
    y += 12;
    const struct { const wchar_t *keys, *result, *why; } notes[] = {
        {L"d j", L"কি", L"ি ে ৈ come before their letter"},
        {L"c j f", L"কো", L"ে, the letter, then া for ো (ৗ for ৌ)"},
        {L"j m A", L"কর্ম", L"reph after its letter"},
        {L"g f", L"আ", L"g joins letters; before a vowel sign it gives the full vowel"},
    };
    for (const auto& n : notes) {
        text(n.keys, D2D1::RectF(kLeft, y, kLeft + 60, y + 26), theme_.accentText, {13, 600, Start, true, L"Consolas"});
        text(n.result, D2D1::RectF(kLeft + 64, y, kLeft + 120, y + 26), theme_.text, {16, 500, Start, true, L"Nirmala UI"});
        text(n.why, D2D1::RectF(kLeft + 124, y, kLeft + kContent, y + 26), theme_.faint, {13, 400, Start, true});
        y += 28;
    }
}

void JolpaiWindow::aboutPage() {
    float y = title(L"Free and open source Bangla typing, for Android, Mac and Windows.");
    card(D2D1::RectF(kLeft, y, kLeft + kContent, y + 236));
    text(L"Jolpai for Windows " JOLPAI_VERSION, D2D1::RectF(kLeft + 20, y + 18, kLeft + kContent, y + 44), theme_.text, {16, 600});
    text(L"Made by Md Yeamin Talukder. Apache License 2.0.\n\n"
         L"The Avro rules come from the Avro Phonetic project (MPL 2.0). The dictionary, the next-word lists and the Bangla AI "
         L"model are built from open data; their licences and credits are in the “engine” folder where Jolpai is installed.\n\n"
         L"Jolpai has no account, no ads and no analytics, and never connects to the internet.",
         D2D1::RectF(kLeft + 20, y + 50, kLeft + kContent - 20, y + 230), theme_.faint, {13.5f});
    y += 254;
    button(L"Website", D2D1::RectF(kLeft, y, kLeft + 110, y + 34), true, [this] { link(L"https://yeamin-talukder.github.io/jolpai-keyboard/"); });
    button(L"Source code", D2D1::RectF(kLeft + 122, y, kLeft + 250, y + 34), false, [this] { link(L"https://github.com/Yeamin-Talukder/jolpai-keyboard"); });
    button(L"Report a problem", D2D1::RectF(kLeft + 262, y, kLeft + 420, y + 34), false, [this] { link(L"https://github.com/Yeamin-Talukder/jolpai-keyboard/issues"); });
}

// ---------------------------------------------------------------- What the buttons do

void JolpaiWindow::setKeyboard(keyboards::Which which, bool on) {
    if (!on && !on_[which == keyboards::Avro ? keyboards::Bijoy : keyboards::Avro]) {
        MessageBoxW(window, L"One Jolpai keyboard has to stay on. To remove Jolpai, uninstall it in Windows Settings → Apps.", L"Jolpai", MB_ICONINFORMATION);
        return;
    }
    if (!keyboards::setOn(which, on)) {
        MessageBoxW(window, L"Windows didn't change the keyboard list. You can do it in Settings → Time & language → Language & region.", L"Jolpai", MB_ICONWARNING);
    }
    refreshStatus();
}

void JolpaiWindow::forget() {
    if (MessageBoxW(window, L"Your Avro picks and learned words are removed from this PC. This can't be undone.\n\nForget the words Jolpai learned?",
                    L"Jolpai", MB_ICONWARNING | MB_YESNO | MB_DEFBUTTON2) == IDYES) engine::forgetLearned();
}

} // namespace

namespace window {

void open(HINSTANCE instance, Page page) {
    if (gWindow.create(instance)) gWindow.show(page);
}

bool translate(MSG& message) { return gWindow.translate(message); }

void engineLoaded() { gWindow.redraw(); }

} // namespace window
