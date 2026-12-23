#include "Server.h"

#include <windows.h>
#include <sddl.h>

#include <string>
#include <thread>
#include <vector>

#include "../common/Jolpai.h"
#include "Engine.h"
#include "Settings.h"

using namespace jolpai;

namespace {

/// Who may open the pipe: this user, and this user's Store apps ("AC", all app packages) with only
/// the rights to talk, not to stand in for Jolpai. The label lets sandboxed ("low") apps write.
PSECURITY_DESCRIPTOR pipeSecurity() {
    wchar_t access[16];
    wsprintfW(access, L"0x%x", kPipeClientAccess);
    std::wstring sddl = L"D:P(A;;GA;;;" + userSid() + L")(A;;" + access + L";;;AC)S:(ML;;NW;;;LW)";
    PSECURITY_DESCRIPTOR descriptor = nullptr;
    ConvertStringSecurityDescriptorToSecurityDescriptorW(sddl.c_str(), SDDL_REVISION_1, &descriptor, nullptr);
    return descriptor;
}

HANDLE createPipe(bool first) {
    static const std::wstring name = pipeName();
    static PSECURITY_DESCRIPTOR descriptor = pipeSecurity();
    if (!descriptor) return INVALID_HANDLE_VALUE;
    SECURITY_ATTRIBUTES security = {sizeof security, descriptor, FALSE};
    return CreateNamedPipeW(name.c_str(), PIPE_ACCESS_DUPLEX | (first ? FILE_FLAG_FIRST_PIPE_INSTANCE : 0),
                            PIPE_TYPE_MESSAGE | PIPE_READMODE_MESSAGE | PIPE_WAIT | PIPE_REJECT_REMOTE_CLIENTS,
                            PIPE_UNLIMITED_INSTANCES, 4096, 4096, 0, &security);
}

/// One app's connection: one typing session, until the app closes it.
void serve(HANDLE pipe) {
    int session = engine::openSession();
    try {
        std::vector<char> buffer(kMaxMessage);
        DWORD n = 0;
        while (session && ReadFile(pipe, buffer.data(), kMaxMessage, &n, nullptr) && n > 0) {
            std::string answer;
            if (!engine::request(session, std::string(buffer.data(), n), answer)) break;
            settings::Values v = settings::get();
            answer += static_cast<char>(kField) + toUtf8(v.fontName) + static_cast<char>(kField) + std::to_string(v.fontSize);
            if (!WriteFile(pipe, answer.data(), static_cast<DWORD>(answer.size()), &n, nullptr)) break;
        }
    } catch (...) { // out of memory: this app connects again
    }
    if (session) engine::closeSession(session);
    DisconnectNamedPipe(pipe);
    CloseHandle(pipe);
}

void acceptApps(HANDLE pipe) {
    for (;;) {
        if (pipe == INVALID_HANDLE_VALUE) {
            Sleep(200);
        } else if (ConnectNamedPipe(pipe, nullptr) || GetLastError() == ERROR_PIPE_CONNECTED) {
            try {
                std::thread(serve, pipe).detach();
            } catch (...) {
                CloseHandle(pipe);
            }
        } else {
            CloseHandle(pipe);
        }
        pipe = createPipe(false);
    }
}

} // namespace

bool server::start() {
    HANDLE pipe = createPipe(true);
    if (pipe == INVALID_HANDLE_VALUE) return false;
    std::thread(acceptApps, pipe).detach();
    return true;
}
