#pragma once

#include <string>

/// JolpaiEngine.dll: the Android keyboard's Bangla engines, compiled for Windows (desktop/engine).
/// Any thread may call these.
namespace engine {

/// Loads the DLL and starts the engine on `<this folder>\engine`. [remember] false: nothing
/// is learned or saved (for checks). False with [problem] set when a file is missing.
bool start(bool remember, std::wstring& problem);

/// Loads the dictionary and the AI model. Takes a moment; typing works by the rules until then.
bool load();

/// `ai`, `learning` or `choices`
void set(const char* name, bool on);
void forgetLearned();

int openSession();
void closeSession(int session);
/// Answers a message of the input method (UTF-8). False when it isn't one.
bool request(int session, const std::string& message, std::string& answer);

/// The Bangla for [roman] by the Avro rules alone (for the guide).
std::wstring convert(const std::wstring& roman);
/// What Bijoy types for a key of a US keyboard; empty for none.
std::wstring bijoyKey(wchar_t key);

} // namespace engine
