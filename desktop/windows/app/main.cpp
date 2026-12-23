// Jolpai for Windows: the process that holds the Bangla engine for the input method in every app
// (JolpaiTip.dll), and the Jolpai window.
//
//   Jolpai.exe                    opens the window
//   Jolpai.exe --background       only runs the engine (at sign-in, or started by the input method)
//   Jolpai.exe --enable           adds both keyboards to this user's language list (the installer)
//   Jolpai.exe --disable          takes them out (the uninstaller)
//   Jolpai.exe --quit             closes the running Jolpai (before an update)
//   Jolpai.exe --selftest <file>  checks the engine and its data, writing the results to a file
#include <windows.h>
#include <objbase.h>
#include <shellapi.h>

#include <string>
#include <thread>
#include <vector>

#include "../common/Jolpai.h"
#include "Engine.h"
#include "Keyboards.h"
#include "Server.h"
#include "Settings.h"
#include "Window.h"

namespace {

constexpr UINT kEngineLoaded = WM_APP + 10;
HINSTANCE gInstance;

LRESULT CALLBACK hostProc(HWND host, UINT message, WPARAM w, LPARAM l) {
    switch (message) {
    case jolpai::kHostOpenWindow:
        window::open(gInstance, w < window::PageCount ? static_cast<window::Page>(w) : window::Welcome);
        return 0;
    case kEngineLoaded:
        window::engineLoaded();
        return 0;
    case jolpai::kHostQuit:
    case WM_CLOSE:
        DestroyWindow(host);
        return 0;
    case WM_DESTROY:
        PostQuitMessage(0);
        return 0;
    default:
        return DefWindowProcW(host, message, w, l);
    }
}

int quitRunning() {
    HWND host = FindWindowW(jolpai::kHostWindowClass, nullptr);
    if (!host) return 0;
    DWORD id = 0;
    GetWindowThreadProcessId(host, &id);
    HANDLE process = OpenProcess(SYNCHRONIZE, FALSE, id);
    PostMessageW(host, jolpai::kHostQuit, 0, 0);
    DWORD waited = process ? WaitForSingleObject(process, 5000) : WAIT_TIMEOUT;
    if (process) CloseHandle(process);
    return waited == WAIT_OBJECT_0 ? 0 : 1;
}

int selfTest(const std::wstring& path) {
    std::wstring report, problem;
    bool ok = engine::start(false, problem);
    if (ok) {
        ULONGLONG started = GetTickCount64();
        ok = engine::load();
        report += L"loaded in " + std::to_wstring(GetTickCount64() - started) + L" ms, ready: " + (ok ? L"yes" : L"no") + L"\n";
        // Typed key by key, as the input method does: the dictionary must offer choices.
        const int session = engine::openSession();
        for (const auto& [roman, bangla] : {std::pair<std::wstring, std::wstring>{L"ami", L"আমি"}, {L"bangla", L"বাংলা"}}) {
            std::vector<std::wstring> reply;
            for (wchar_t c : roman) {
                std::string answer;
                engine::request(session, "K\x1F" "avro\x1F" + std::string(1, static_cast<char>(c)) + "\x1F" "1\x1F\x1F", answer);
                reply = jolpai::split(jolpai::fromUtf8(answer.data(), answer.size()), jolpai::kField);
            }
            std::string ignored;
            engine::request(session, "R", ignored);
            const size_t choices = reply.size() > 7 ? jolpai::split(reply[7], jolpai::kItem).size() : 0;
            const std::wstring got = reply.size() > 3 ? reply[3] : L"(no answer)";
            const bool right = got == bangla && choices > 1;
            ok = ok && right;
            report += roman + L" -> " + got + L" (" + std::to_wstring(choices) + L" choices)" + (right ? L"\n" : L"   WRONG\n");
        }
        engine::closeSession(session);
        report += L"bijoy j -> " + engine::bijoyKey(L'j') + L"\n";
        ok = ok && engine::bijoyKey(L'j') == L"ক";
    } else {
        report = problem + L"\n";
    }
    HANDLE file = CreateFileW(path.c_str(), GENERIC_WRITE, 0, nullptr, CREATE_ALWAYS, FILE_ATTRIBUTE_NORMAL, nullptr);
    if (file != INVALID_HANDLE_VALUE) {
        std::string text = jolpai::toUtf8(report);
        DWORD n = 0;
        WriteFile(file, text.data(), static_cast<DWORD>(text.size()), &n, nullptr);
        CloseHandle(file);
    }
    return ok ? 0 : 1;
}

} // namespace

int WINAPI wWinMain(HINSTANCE instance, HINSTANCE, PWSTR, int) {
    gInstance = instance;
    std::vector<std::wstring> args;
    int count = 0;
    if (LPWSTR* list = CommandLineToArgvW(GetCommandLineW(), &count)) {
        for (int i = 1; i < count; i++) args.push_back(list[i]);
        LocalFree(list);
    }
    const std::wstring command = args.empty() ? L"" : args[0];

    if (command == L"--quit") return quitRunning();
    if (command == L"--selftest") return selfTest(args.size() > 1 ? args[1] : L"jolpai-selftest.txt");
    if (command == L"--enable" || command == L"--disable") {
        CoInitializeEx(nullptr, COINIT_APARTMENTTHREADED);
        bool on = command == L"--enable";
        bool avro = keyboards::setOn(keyboards::Avro, on), bijoy = keyboards::setOn(keyboards::Bijoy, on);
        CoUninitialize();
        return avro && bijoy ? 0 : 1;
    }

    const bool background = command == L"--background";
    int page = window::Welcome;
    if (command == L"--page" && args.size() > 1) page = _wtoi(args[1].c_str());

    // One Jolpai for each signed-in user: a second start only shows the first one's window.
    HANDLE only = CreateMutexW(nullptr, TRUE, L"Local\\JolpaiKeyboardHost");
    if (!only || GetLastError() == ERROR_ALREADY_EXISTS) {
        if (background) return 0;
        for (int i = 0; i < 20; i++) { // it may be starting right now
            if (HWND host = FindWindowW(jolpai::kHostWindowClass, nullptr)) {
                DWORD id = 0;
                GetWindowThreadProcessId(host, &id);
                AllowSetForegroundWindow(id);
                PostMessageW(host, jolpai::kHostOpenWindow, static_cast<WPARAM>(page), 0);
                return 0;
            }
            Sleep(100);
        }
        return 1;
    }

    CoInitializeEx(nullptr, COINIT_APARTMENTTHREADED);
    std::wstring problem;
    if (!engine::start(true, problem)) {
        if (!background) MessageBoxW(nullptr, (problem + L"\n\nInstall Jolpai again to fix this.").c_str(), L"Jolpai", MB_ICONERROR);
        return 1;
    }
    settings::load();
    if (!server::start()) {
        if (!background) MessageBoxW(nullptr, L"Another program is using Jolpai's connection. Sign out and back in.", L"Jolpai", MB_ICONERROR);
        return 1;
    }

    WNDCLASSW wc = {};
    wc.lpfnWndProc = hostProc;
    wc.hInstance = instance;
    wc.lpszClassName = jolpai::kHostWindowClass;
    RegisterClassW(&wc);
    HWND host = CreateWindowExW(0, jolpai::kHostWindowClass, L"Jolpai", WS_POPUP, 0, 0, 0, 0, nullptr, nullptr, instance, nullptr);
    if (!host) return 1;
    std::thread([host] {
        engine::load();
        PostMessageW(host, kEngineLoaded, 0, 0);
    }).detach();
    if (!background) PostMessageW(host, jolpai::kHostOpenWindow, static_cast<WPARAM>(page), 0);

    MSG message;
    while (GetMessageW(&message, nullptr, 0, 0) > 0) {
        if (window::translate(message)) continue;
        TranslateMessage(&message);
        DispatchMessageW(&message);
    }
    // Threads may still be answering apps: end without running their objects' destructors.
    ExitProcess(0);
}
