#include "Engine.h"

#include <windows.h>
#include <shlobj.h>

#include <vector>

#include "../common/Jolpai.h"

namespace {

// See desktop/engine/src/mingwMain/kotlin/com/yeamin/jolpai/desktop/WindowsApi.kt
int (*gStart)(const char* data, const char* history);
int (*gLoad)();
void (*gSet)(const char* name, int on);
void (*gForget)();
int (*gOpen)();
void (*gClose)(int session);
int (*gRequest)(int session, const char* text, char* out, int capacity);
int (*gConvert)(const char* text, char* out, int capacity);
int (*gBijoyKey)(int key, char* out, int capacity);

template <class F>
bool find(HMODULE dll, const char* name, F& function) {
    function = reinterpret_cast<F>(reinterpret_cast<void*>(GetProcAddress(dll, name)));
    return function != nullptr;
}

std::wstring appFolder() {
    std::wstring path(32768, L'\0');
    path.resize(GetModuleFileNameW(nullptr, &path[0], static_cast<DWORD>(path.size())));
    return path.substr(0, path.find_last_of(L'\\') + 1);
}

/// %LOCALAPPDATA%\Jolpai\learned.tsv, or empty when the folder can't be made.
std::wstring historyFile() {
    PWSTR base = nullptr;
    std::wstring file;
    if (SUCCEEDED(SHGetKnownFolderPath(FOLDERID_LocalAppData, KF_FLAG_CREATE, nullptr, &base))) {
        std::wstring folder = std::wstring(base) + L"\\Jolpai";
        if (CreateDirectoryW(folder.c_str(), nullptr) || GetLastError() == ERROR_ALREADY_EXISTS) file = folder + L"\\learned.tsv";
    }
    CoTaskMemFree(base);
    return file;
}

} // namespace

namespace engine {

bool start(bool remember, std::wstring& problem) {
    std::wstring folder = appFolder();
    std::wstring dllPath = folder + L"JolpaiEngine.dll";
    HMODULE dll = LoadLibraryExW(dllPath.c_str(), nullptr, LOAD_LIBRARY_SEARCH_DLL_LOAD_DIR | LOAD_LIBRARY_SEARCH_SYSTEM32);
    if (!dll) {
        problem = L"JolpaiEngine.dll could not be loaded (error " + std::to_wstring(GetLastError()) + L").";
        return false;
    }
    if (!find(dll, "jolpai_start", gStart) || !find(dll, "jolpai_load", gLoad) || !find(dll, "jolpai_set", gSet) ||
        !find(dll, "jolpai_forget", gForget) || !find(dll, "jolpai_open", gOpen) || !find(dll, "jolpai_close", gClose) ||
        !find(dll, "jolpai_request", gRequest) || !find(dll, "jolpai_convert", gConvert) ||
        !find(dll, "jolpai_bijoy_key", gBijoyKey)) {
        problem = L"JolpaiEngine.dll is from another version of Jolpai.";
        return false;
    }
    std::string data = jolpai::toUtf8(folder + L"engine");
    std::string history = remember ? jolpai::toUtf8(historyFile()) : std::string();
    if (!gStart(data.c_str(), history.empty() ? nullptr : history.c_str())) {
        problem = L"The Bangla engine could not start.";
        return false;
    }
    return true;
}

bool load() { return gLoad() != 0; }
void set(const char* name, bool on) { gSet(name, on ? 1 : 0); }
void forgetLearned() { gForget(); }
int openSession() { return gOpen(); }
void closeSession(int session) { gClose(session); }

bool request(int session, const std::string& message, std::string& answer) {
    std::vector<char> out(jolpai::kMaxMessage);
    int n = gRequest(session, message.c_str(), out.data(), static_cast<int>(out.size()));
    if (n < 0) return false;
    answer.assign(out.data(), static_cast<size_t>(n));
    return true;
}

std::wstring convert(const std::wstring& roman) {
    char out[4096];
    int n = gConvert(jolpai::toUtf8(roman).c_str(), out, sizeof out);
    return n < 0 ? std::wstring() : jolpai::fromUtf8(out, static_cast<size_t>(n));
}

std::wstring bijoyKey(wchar_t key) {
    char out[64];
    int n = gBijoyKey(key, out, sizeof out);
    return n < 0 ? std::wstring() : jolpai::fromUtf8(out, static_cast<size_t>(n));
}

} // namespace engine
