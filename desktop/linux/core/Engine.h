// The Bangla engine (libJolpaiEngine.so) and the settings, shared by the IBus and Fcitx5 keyboards
// and the Jolpai window.
#pragma once

#include <string>

namespace jolpai {

/// ~/.config/jolpai/settings.conf
struct Settings {
    bool aiRanking = true;
    bool learning = true;
    bool showChoices = true;
    /// Goes up each time "Forget learned words" is used, so a running keyboard forgets them too.
    long forgotten = 0;
};
Settings readSettings();
bool writeSettings(const Settings& settings);

namespace engine {

/// Starts the engine once for this process; later calls only give the first one's result.
bool start();
/// Loads the dictionary and the AI model on a thread of its own; typing works by the rules meanwhile.
void loadInBackground();
/// Waits for that thread: call it before the process or the add-on goes away.
void finishLoading();
bool ready();

/// Applies the settings if the file changed since the last call. Cheap enough for every word.
void refreshSettings();
/// Nothing is learned while on (private browsing and the like).
void setPrivate(bool on);
void forgetLearned();

int openSession();
void closeSession(int session);
/// One TypingProtocol message (TypingSession.kt). False when it can't be answered.
bool request(int session, const std::string& message, std::string& answer);

/// By the Avro rules alone, for the guide.
std::string convert(const std::string& roman);
/// What the Bijoy-style keyboard types for a US key; empty for nothing.
std::string bijoyKey(char key);

} // namespace engine
} // namespace jolpai
