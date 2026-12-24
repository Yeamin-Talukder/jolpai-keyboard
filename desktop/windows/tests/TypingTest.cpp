// Types on a real Windows with Jolpai installed: switches this program to a Jolpai keyboard, presses
// keys with SendInput, and reads what arrived in ordinary text boxes. Run by test.ps1.
#include <windows.h>
#include <msctf.h>
#include <richedit.h>

#include <cstdio>
#include <string>
#include <vector>

#include "../common/ComPtr.h"
#include "../common/Jolpai.h"

using jolpai::ComPtr;

namespace {

void pump(DWORD ms) {
    ULONGLONG end = GetTickCount64() + ms;
    for (;;) {
        MSG m;
        while (PeekMessageW(&m, nullptr, 0, 0, PM_REMOVE)) {
            TranslateMessage(&m);
            DispatchMessageW(&m);
        }
        ULONGLONG now = GetTickCount64();
        if (now >= end) return;
        MsgWaitForMultipleObjects(0, nullptr, FALSE, static_cast<DWORD>(end - now), QS_ALLINPUT);
    }
}

void press(WORD key, bool shift) {
    std::vector<INPUT> in;
    auto add = [&in](WORD k, DWORD flags) {
        INPUT i = {};
        i.type = INPUT_KEYBOARD;
        i.ki.wVk = k;
        i.ki.wScan = static_cast<WORD>(MapVirtualKeyW(k, MAPVK_VK_TO_VSC));
        i.ki.dwFlags = flags | (k == VK_LEFT || k == VK_DOWN ? KEYEVENTF_EXTENDEDKEY : 0u);
        in.push_back(i);
    };
    if (shift) add(VK_SHIFT, 0);
    add(key, 0);
    add(key, KEYEVENTF_KEYUP);
    if (shift) add(VK_SHIFT, KEYEVENTF_KEYUP);
    SendInput(static_cast<UINT>(in.size()), in.data(), sizeof(INPUT));
    pump(60);
}

/// Letters, digits, space and comma; `<` is Backspace, `!` Esc, `>` the down arrow, `{` the left arrow, `~` Enter.
void type(const char* keys) {
    for (; *keys; keys++) {
        char c = *keys;
        if (c == '<') press(VK_BACK, false);
        else if (c == '!') press(VK_ESCAPE, false);
        else if (c == '>') press(VK_DOWN, false);
        else if (c == '{') press(VK_LEFT, false);
        else if (c == '~') press(VK_RETURN, false);
        else if (c == ',') press(VK_OEM_COMMA, false);
        else if (c >= 'A' && c <= 'Z') press(static_cast<WORD>(c), true);
        else if (c >= 'a' && c <= 'z') press(static_cast<WORD>(c - 32), false);
        else press(static_cast<WORD>(c), false); // digits and space
    }
    pump(150);
}

std::wstring textOf(HWND box) {
    std::wstring s(static_cast<size_t>(GetWindowTextLengthW(box)) + 1, L'\0');
    s.resize(static_cast<size_t>(GetWindowTextW(box, &s[0], static_cast<int>(s.size()))));
    return s;
}

/// Unicode spells some Bangla letters two ways; compare them as one.
std::wstring decomposed(const std::wstring& s) {
    wchar_t out[512];
    int n = NormalizeString(NormalizationD, s.c_str(), static_cast<int>(s.size()), out, 512);
    return n > 0 ? std::wstring(out, static_cast<size_t>(n)) : s;
}

int gFailed = 0;

void expect(const char* what, HWND box, const char* keys, const std::wstring& want) {
    SetWindowTextW(box, L"");
    SetFocus(box);
    pump(200);
    type(keys);
    std::wstring got = textOf(box);
    bool ok = decomposed(got) == decomposed(want);
    if (!ok) gFailed++;
    std::printf("%s  %s: \"%s\" -> \"%s\"%s%s%s\n", ok ? "ok  " : "FAIL", what, keys, jolpai::toUtf8(got).c_str(),
                ok ? "" : ", expected \"", ok ? "" : jolpai::toUtf8(want).c_str(), ok ? "" : "\"");
    std::fflush(stdout);
}

/// Switches this program to [profile], as Windows + Space does: the input language and the keyboard.
/// ActivateProfile alone sometimes leaves the language as it was (English). Text boxes that don't
/// know text services then get plain English keys, whatever Jolpai does.
bool choose(ITfInputProcessorProfileMgr* manager, const GUID& profile) {
    auto language = [] { return LOWORD(reinterpret_cast<ULONG_PTR>(GetKeyboardLayout(0))); };
    HRESULT hr = E_FAIL;
    for (int attempt = 1; attempt <= 5; attempt++) {
        hr = manager->ActivateProfile(TF_PROFILETYPE_INPUTPROCESSOR, jolpai::kLanguage, jolpai::kTextService, profile, nullptr,
                                      TF_IPPMF_FORSESSION | TF_IPPMF_ENABLEPROFILE | TF_IPPMF_DONTCARECURRENTINPUTLANGUAGE);
        pump(800);
        std::printf("keyboard chosen (try %d): 0x%08lx, layout underneath: %p\n", attempt, static_cast<unsigned long>(hr),
                    static_cast<void*>(GetKeyboardLayout(0)));
        if (SUCCEEDED(hr) && language() == jolpai::kLanguage) return true;
        wchar_t id[9];
        wsprintfW(id, L"%08x", jolpai::kLanguage);
        HKL layout = LoadKeyboardLayoutW(id, KLF_ACTIVATE);
        if (layout) ActivateKeyboardLayout(layout, KLF_SETFORPROCESS);
        pump(500);
    }
    std::printf("FAIL  Windows did not switch to the Jolpai keyboard's language\n");
    return false;
}

} // namespace

int main(int argc, char** argv) {
    SetConsoleOutputCP(CP_UTF8);
    CoInitializeEx(nullptr, COINIT_APARTMENTTHREADED);
    LoadLibraryW(L"msftedit.dll");
    WNDCLASSW wc = {};
    wc.lpfnWndProc = DefWindowProcW;
    wc.hInstance = GetModuleHandleW(nullptr);
    wc.hbrBackground = reinterpret_cast<HBRUSH>(COLOR_WINDOW + 1);
    wc.lpszClassName = L"JolpaiTypingTest";
    RegisterClassW(&wc);
    HWND window = CreateWindowExW(WS_EX_TOPMOST, wc.lpszClassName, L"Jolpai typing test", WS_OVERLAPPEDWINDOW | WS_VISIBLE,
                                  60, 60, 700, 420, nullptr, nullptr, wc.hInstance, nullptr);
    auto box = [&](const wchar_t* kind, DWORD style, int y) {
        HWND h = CreateWindowExW(WS_EX_CLIENTEDGE, kind, L"", WS_CHILD | WS_VISIBLE | style, 20, y, 620, 50, window, nullptr, wc.hInstance, nullptr);
        SendMessageW(h, WM_SETFONT, reinterpret_cast<WPARAM>(CreateFontW(-26, 0, 0, 0, 400, 0, 0, 0, DEFAULT_CHARSET, 0, 0, 0, 0, L"Nirmala UI")), TRUE);
        return h;
    };
    HWND rich = box(L"RICHEDIT50W", ES_MULTILINE, 20);
    SendMessageW(rich, EM_SETEDITSTYLE, SES_USECTF, SES_USECTF); // a text box that knows text services
    HWND plain = box(L"EDIT", ES_AUTOHSCROLL, 90);               // one that doesn't: Windows translates
    HWND password = box(L"EDIT", ES_AUTOHSCROLL | ES_PASSWORD, 160);

    SetForegroundWindow(window);
    pump(500);
    if (GetForegroundWindow() != window) {
        std::printf("FAIL  the test window can't come to the front, so no keys can be sent\n");
        return 2;
    }

    ComPtr<ITfInputProcessorProfileMgr> manager;
    CoCreateInstance(CLSID_TF_InputProcessorProfiles, nullptr, CLSCTX_INPROC_SERVER, IID_ITfInputProcessorProfileMgr, manager.outVoid());
    SetFocus(rich);
    if (!manager || !choose(manager.get(), jolpai::kProfileAvro)) {
        std::printf("FAIL  Windows doesn't offer Jolpai Avro\n");
        return 2;
    }

    struct Place { const char* name; HWND box; } places[] = {{"rich", rich}, {"plain", plain}};
    for (auto& p : places) {
        std::printf("-- Avro, %s text box\n", p.name);
        expect("sentence", p.box, "ami banglay gan gai ", L"আমি বাংলায় গান গাই ");
        expect("backspace in a word", p.box, "amii< ", L"আমি ");
        expect("backspace to nothing", p.box, "am<<", L"");
        expect("Esc keeps the letters", p.box, "Dhaka!", L"Dhaka");
        expect("an arrow finishes the word", p.box, "ami{", L"আমি");
        expect("a number key picks from the list", p.box, "ami1", L"আমি");
        expect("numbers are typed", p.box, "123 ", L"১২৩ ");
    }
    std::printf("-- passwords\n");
    expect("password", password, "ami1", L"ami1");

    if (argc > 1) { // leave a word and its list on screen for a picture
        SetWindowTextW(rich, L"");
        SetFocus(rich);
        pump(200);
        type("ami kotha");
        FILE* ready = nullptr;
        if (fopen_s(&ready, argv[1], "w") == 0 && ready) std::fclose(ready);
        pump(3000);
        type(" ");
    }

    if (!choose(manager.get(), jolpai::kProfileBijoy)) {
        DestroyWindow(window);
        return 2;
    }
    for (auto& p : places) {
        std::printf("-- Bijoy-style, %s text box\n", p.name);
        expect("vowel signs and reph", p.box, "djgN jmDA ", L"ক্ষি কর্মী ");
        expect("o-kar", p.box, "cjf ", L"কো ");
        // Ended with a space: a plain text box doesn't report a word that is still being typed.
        expect("backspace in a word", p.box, "jf< ", L"ক ");
        expect("comma ends the word", p.box, "jf,", L"কা,");
    }

    std::printf(gFailed ? "%d FAILED\n" : "all passed\n", gFailed);
    DestroyWindow(window);
    return gFailed ? 1 : 0;
}
