#pragma once

#include "../common/Jolpai.h"

/// The changes Jolpai's engine asks for after a key (TypingReply in desktop/engine).
struct Reply {
    bool handled = false;
    int deleteBefore = 0;
    std::wstring commit;
    std::wstring composing;
    bool underline = false;
    int selected = 0;
    std::wstring typed;
    std::vector<std::wstring> choices;
    std::wstring fontName;
    int fontSize = 17;
};

/// One connection to Jolpai.exe, which is one typing session there. Every wait has a limit, so a
/// problem in Jolpai never freezes the app being typed in.
class EngineClient {
public:
    EngineClient() = default;
    EngineClient(const EngineClient&) = delete;
    EngineClient& operator=(const EngineClient&) = delete;
    ~EngineClient() { disconnect(); }

    /// Connected, or connects now. Starts Jolpai.exe if it isn't running.
    bool ready();

    /// Sends a key and reads what to do. False when Jolpai can't be reached.
    bool key(const wchar_t* layout, const std::wstring& key, const std::wstring* textBefore,
             const std::wstring& notes, Reply& reply);

    /// Forgets the word being typed (another text field).
    void reset();

private:
    bool ask(const std::wstring& request, std::vector<std::wstring>& fields);
    bool transfer(bool write, void* data, DWORD size, DWORD& done);
    void disconnect();
    void startHost();

    HANDLE pipe_ = INVALID_HANDLE_VALUE;
    HANDLE event_ = nullptr;
    ULONGLONG retryAt_ = 0;
    ULONGLONG startAt_ = 0;
};
