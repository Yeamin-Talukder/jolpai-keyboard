// What the input method (JolpaiTip.dll, loaded into every app) and Jolpai.exe (the one process
// that holds the engine) have to agree on: identities, the pipe between them and text helpers.
#pragma once

#include <windows.h>
#include <sddl.h>

#include <string>
#include <vector>

namespace jolpai {

// {AFAB1D86-000B-430F-87AC-5C77998FC0AE}: the text service. Never change these: Windows keeps
// them in each user's list of keyboards.
inline constexpr GUID kTextService = {0xafab1d86, 0x000b, 0x430f, {0x87, 0xac, 0x5c, 0x77, 0x99, 0x8f, 0xc0, 0xae}};
// {60021710-C35B-4959-86C2-C1D5ADE3D262}: the Jolpai Avro keyboard
inline constexpr GUID kProfileAvro = {0x60021710, 0xc35b, 0x4959, {0x86, 0xc2, 0xc1, 0xd5, 0xad, 0xe3, 0xd2, 0x62}};
// {91E5200E-D93E-4147-9A3D-9E5C081427DA}: the Jolpai Bijoy-style keyboard
inline constexpr GUID kProfileBijoy = {0x91e5200e, 0xd93e, 0x4147, {0x9a, 0x3d, 0x9e, 0x5c, 0x08, 0x14, 0x27, 0xda}};

/// Bangla (Bangladesh)
inline constexpr LANGID kLanguage = 0x0845;

/// The hidden window of Jolpai.exe, and what can be posted to it.
inline constexpr wchar_t kHostWindowClass[] = L"JolpaiHost";
inline constexpr UINT kHostOpenWindow = WM_APP + 1;
inline constexpr UINT kHostQuit = WM_APP + 2;

// ---------------------------------------------------------------- The pipe

inline constexpr wchar_t kField = 0x1F; // between the fields of a message
inline constexpr wchar_t kItem = 0x1E;  // between the choices
inline constexpr DWORD kMaxMessage = 64 * 1024;

/// What a client may do with the pipe: read, write and set its mode. Not FILE_APPEND_DATA, which on
/// a pipe means "create another instance": only Jolpai.exe may stand at the other end.
inline constexpr DWORD kPipeClientAccess = FILE_GENERIC_READ | FILE_WRITE_DATA | FILE_WRITE_ATTRIBUTES;

/// The signed-in user's SID as text, or empty.
inline std::wstring userSid() {
    std::wstring sid;
    HANDLE token = nullptr;
    if (!OpenProcessToken(GetCurrentProcess(), TOKEN_QUERY, &token)) return sid;
    BYTE buffer[256];
    DWORD size = 0;
    if (GetTokenInformation(token, TokenUser, buffer, sizeof buffer, &size)) {
        LPWSTR text = nullptr;
        if (ConvertSidToStringSidW(reinterpret_cast<TOKEN_USER*>(buffer)->User.Sid, &text)) {
            sid = text;
            LocalFree(text);
        }
    }
    CloseHandle(token);
    return sid;
}

/// One pipe per user and sign-in session.
inline std::wstring pipeName() {
    DWORD session = 0;
    ProcessIdToSessionId(GetCurrentProcessId(), &session);
    return L"\\\\.\\pipe\\JolpaiKeyboard-" + std::to_wstring(session) + L"-" + userSid();
}

// ---------------------------------------------------------------- Text

inline std::string toUtf8(const std::wstring& s) {
    if (s.empty()) return {};
    int n = WideCharToMultiByte(CP_UTF8, 0, s.data(), static_cast<int>(s.size()), nullptr, 0, nullptr, nullptr);
    std::string out(static_cast<size_t>(n), '\0');
    WideCharToMultiByte(CP_UTF8, 0, s.data(), static_cast<int>(s.size()), &out[0], n, nullptr, nullptr);
    return out;
}

inline std::wstring fromUtf8(const char* s, size_t length) {
    if (length == 0) return {};
    int n = MultiByteToWideChar(CP_UTF8, 0, s, static_cast<int>(length), nullptr, 0);
    std::wstring out(static_cast<size_t>(n), L'\0');
    MultiByteToWideChar(CP_UTF8, 0, s, static_cast<int>(length), &out[0], n);
    return out;
}

inline std::vector<std::wstring> split(const std::wstring& s, wchar_t separator) {
    std::vector<std::wstring> parts;
    size_t start = 0;
    for (;;) {
        size_t end = s.find(separator, start);
        parts.push_back(s.substr(start, end == std::wstring::npos ? end : end - start));
        if (end == std::wstring::npos) return parts;
        start = end + 1;
    }
}

/// True when the user chose dark apps in Windows' settings.
inline bool darkMode() {
    DWORD light = 1, size = sizeof light;
    RegGetValueW(HKEY_CURRENT_USER, L"Software\\Microsoft\\Windows\\CurrentVersion\\Themes\\Personalize",
                 L"AppsUseLightTheme", RRF_RT_REG_DWORD, nullptr, &light, &size);
    return light == 0;
}

} // namespace jolpai
