#include "EngineClient.h"

#include <aclapi.h>

#include "Module.h"

using namespace jolpai;

namespace {

constexpr DWORD kTimeoutMs = 700;
constexpr DWORD kRetryMs = 1000;
constexpr DWORD kStartAgainMs = 15000;

/// Whether this user (or, for a service of the computer, its administrators) owns the other end:
/// another account on this computer can't stand in for Jolpai.exe and read what is typed.
bool ownedByUser(HANDLE pipe) {
    PSID owner = nullptr;
    PSECURITY_DESCRIPTOR descriptor = nullptr;
    if (GetSecurityInfo(pipe, SE_KERNEL_OBJECT, OWNER_SECURITY_INFORMATION, &owner, nullptr, nullptr, nullptr,
                        &descriptor) != ERROR_SUCCESS) return false;
    LPWSTR text = nullptr;
    bool ok = false;
    if (ConvertSidToStringSidW(owner, &text)) {
        ok = userSid() == text || wcscmp(text, L"S-1-5-32-544") == 0;
        LocalFree(text);
    }
    LocalFree(descriptor);
    return ok;
}

bool tokenFlag(TOKEN_INFORMATION_CLASS which) {
    HANDLE token = nullptr;
    if (!OpenProcessToken(GetCurrentProcess(), TOKEN_QUERY, &token)) return false;
    DWORD value = 0, size = 0;
    BOOL ok = GetTokenInformation(token, which, &value, sizeof value, &size);
    CloseHandle(token);
    return ok && value != 0;
}

/// A message field may not hold the separators or a zero.
std::wstring clean(std::wstring s) {
    for (wchar_t& c : s) if (c == 0 || c == kField || c == kItem) c = L' ';
    return s;
}

} // namespace

bool EngineClient::ready() {
    if (pipe_ != INVALID_HANDLE_VALUE) return true;
    ULONGLONG now = GetTickCount64();
    if (now < retryAt_) return false;
    retryAt_ = now + kRetryMs;

    if (!event_) event_ = CreateEventW(nullptr, TRUE, FALSE, nullptr);
    if (!event_) return false;

    static const std::wstring name = pipeName();
    // Identification only: Jolpai.exe never needs to act as the app.
    HANDLE pipe = CreateFileW(name.c_str(), kPipeClientAccess, 0, nullptr, OPEN_EXISTING,
                              FILE_FLAG_OVERLAPPED | SECURITY_SQOS_PRESENT | SECURITY_IDENTIFICATION, nullptr);
    if (pipe == INVALID_HANDLE_VALUE) {
        if (GetLastError() == ERROR_PIPE_BUSY) retryAt_ = now + 20; // between two connections: next key
        else startHost();
        return false;
    }
    DWORD mode = PIPE_READMODE_MESSAGE;
    if (!ownedByUser(pipe) || !SetNamedPipeHandleState(pipe, &mode, nullptr, nullptr)) {
        CloseHandle(pipe);
        return false;
    }
    pipe_ = pipe;
    retryAt_ = 0;
    return true;
}

/// Jolpai.exe starts when the user signs in; this is for when it was closed or stopped.
void EngineClient::startHost() {
    ULONGLONG now = GetTickCount64();
    if (now < startAt_) return;
    startAt_ = now + kStartAgainMs;
    // A Store app may not start programs, and an app running as administrator must not start
    // Jolpai as one: it would keep those rights and the user's learned words would get mixed up.
    if (tokenFlag(TokenIsAppContainer) || tokenFlag(TokenElevation)) return;

    wchar_t path[MAX_PATH];
    DWORD n = GetModuleFileNameW(module::instance(), path, MAX_PATH);
    if (n == 0 || n >= MAX_PATH) return;
    std::wstring exe(path, n);
    exe.resize(exe.find_last_of(L'\\') + 1);
    std::wstring folder = exe;
    exe += L"Jolpai.exe";
    std::wstring command = L"\"" + exe + L"\" --background";
    STARTUPINFOW startup = {};
    startup.cb = sizeof startup;
    PROCESS_INFORMATION process = {};
    if (CreateProcessW(exe.c_str(), &command[0], nullptr, nullptr, FALSE, 0, nullptr, folder.c_str(), &startup, &process)) {
        CloseHandle(process.hThread);
        CloseHandle(process.hProcess);
        retryAt_ = now + 100; // it answers almost at once; the dictionary loads behind it
    }
}

void EngineClient::disconnect() {
    if (pipe_ != INVALID_HANDLE_VALUE) CloseHandle(pipe_);
    pipe_ = INVALID_HANDLE_VALUE;
    if (event_) CloseHandle(event_);
    event_ = nullptr;
}

/// Reads or writes one message, waiting at most kTimeoutMs.
bool EngineClient::transfer(bool write, void* data, DWORD size, DWORD& done) {
    OVERLAPPED overlapped = {};
    overlapped.hEvent = event_;
    ResetEvent(event_);
    BOOL ok = write ? WriteFile(pipe_, data, size, nullptr, &overlapped) : ReadFile(pipe_, data, size, nullptr, &overlapped);
    if (!ok && GetLastError() != ERROR_IO_PENDING) return false;
    if (WaitForSingleObject(event_, kTimeoutMs) != WAIT_OBJECT_0) {
        CancelIoEx(pipe_, &overlapped);
        GetOverlappedResult(pipe_, &overlapped, &done, TRUE); // `overlapped` must outlive the operation
        return false;
    }
    return GetOverlappedResult(pipe_, &overlapped, &done, FALSE) != FALSE;
}

bool EngineClient::ask(const std::wstring& request, std::vector<std::wstring>& fields) {
    if (!ready()) return false;
    std::string out = toUtf8(request);
    if (out.size() >= kMaxMessage) return false;
    std::vector<char> in(kMaxMessage);
    DWORD done = 0;
    if (!transfer(true, &out[0], static_cast<DWORD>(out.size()), done) || done != out.size() ||
        !transfer(false, in.data(), kMaxMessage, done)) {
        disconnect(); // a late answer must not be taken for the next one
        return false;
    }
    fields = split(fromUtf8(in.data(), done), kField);
    return true;
}

bool EngineClient::key(const wchar_t* layout, const std::wstring& key, const std::wstring* textBefore,
                       const std::wstring& notes, Reply& reply) {
    std::wstring request = L"K";
    request += kField;
    request += layout;
    request += kField;
    request += key;
    request += kField;
    request += textBefore ? L"1" : L"0";
    request += kField;
    if (textBefore) request += clean(*textBefore);
    request += kField;
    request += clean(notes);

    std::vector<std::wstring> f;
    if (!ask(request, f) || f.size() < 10) return false;
    reply.handled = f[0] == L"1";
    reply.deleteBefore = _wtoi(f[1].c_str());
    reply.commit = f[2];
    reply.composing = f[3];
    reply.underline = f[4] == L"1";
    reply.selected = _wtoi(f[5].c_str());
    reply.typed = f[6];
    reply.choices.clear();
    if (!f[7].empty()) reply.choices = split(f[7], kItem);
    reply.fontName = f[8];
    int size = _wtoi(f[9].c_str());
    reply.fontSize = size >= 8 && size <= 48 ? size : 17;
    return true;
}

void EngineClient::reset() {
    if (pipe_ == INVALID_HANDLE_VALUE) return; // a new connection starts afresh anyway
    std::vector<std::wstring> ignored;
    ask(L"R", ignored);
}
