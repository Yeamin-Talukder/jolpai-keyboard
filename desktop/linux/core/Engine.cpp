#include "Engine.h"

#include <sys/stat.h>

#include <atomic>
#include <cstdlib>
#include <filesystem>
#include <fstream>
#include <mutex>
#include <thread>
#include <vector>

// See desktop/engine/src/cApiMain/kotlin/com/yeamin/jolpai/desktop/CApi.kt
extern "C" {
int jolpai_start(const char* data, const char* history);
int jolpai_load();
void jolpai_set(const char* name, int on);
void jolpai_forget();
int jolpai_open();
void jolpai_close(int session);
int jolpai_request(int session, const char* text, char* out, int capacity);
int jolpai_convert(const char* text, char* out, int capacity);
int jolpai_bijoy_key(int key, char* out, int capacity);
}

namespace {

namespace fs = std::filesystem;

/// $[variable]/jolpai, or ~/[otherwise]/jolpai. Empty when there is no home folder.
fs::path folder(const char* variable, const char* otherwise) {
    const char* base = std::getenv(variable);
    if (base && base[0] == '/') return fs::path(base) / "jolpai";
    const char* home = std::getenv("HOME");
    if (home && home[0] == '/') return fs::path(home) / otherwise / "jolpai";
    return {};
}

/// Makes a folder only this user can open: what is learned from typing is private.
bool makeFolder(const fs::path& path) {
    std::error_code error;
    if (path.empty()) return false;
    if (fs::is_directory(path, error)) return true;
    fs::create_directories(path.parent_path(), error);
    return mkdir(path.c_str(), 0700) == 0 || fs::is_directory(path, error);
}

fs::path settingsFile() {
    fs::path dir = folder("XDG_CONFIG_HOME", ".config");
    return dir.empty() ? dir : dir / "settings.conf";
}

std::string historyFile() {
    fs::path dir = folder("XDG_DATA_HOME", ".local/share");
    return makeFolder(dir) ? (dir / "learned.tsv").string() : std::string();
}

std::thread gLoader;
std::atomic<bool> gReady{false};
bool gPrivate = false;
jolpai::Settings gSettings;
bool gSettingsRead = false;
struct timespec gStamp = {};
long long gSize = -1;

template <class Call>
std::string text(Call call) {
    char out[4096];
    int n = call(out, static_cast<int>(sizeof out));
    return n < 0 ? std::string() : std::string(out, static_cast<size_t>(n));
}

} // namespace

namespace jolpai {

Settings readSettings() {
    Settings s;
    std::ifstream file(settingsFile());
    for (std::string line; std::getline(file, line);) {
        size_t equals = line.find('=');
        if (equals == std::string::npos) continue;
        std::string name = line.substr(0, equals), value = line.substr(equals + 1);
        if (name == "ai-ranking") s.aiRanking = value != "0";
        else if (name == "learning") s.learning = value != "0";
        else if (name == "show-choices") s.showChoices = value != "0";
        else if (name == "forgotten") s.forgotten = std::strtol(value.c_str(), nullptr, 10);
    }
    return s;
}

bool writeSettings(const Settings& s) {
    fs::path path = settingsFile();
    if (path.empty() || !makeFolder(path.parent_path())) return false;
    fs::path fresh = path;
    fresh += ".tmp";
    {
        std::ofstream file(fresh, std::ios::trunc);
        file << "ai-ranking=" << s.aiRanking << "\nlearning=" << s.learning << "\nshow-choices=" << s.showChoices
             << "\nforgotten=" << s.forgotten << "\n";
        file.flush();
        if (!file) return false;
    }
    std::error_code error;
    fs::rename(fresh, path, error); // in one step: a keyboard never reads half a file
    return !error;
}

namespace engine {

bool start() {
    static const bool started = [] {
        std::string history = historyFile();
        if (!jolpai_start(JOLPAI_ENGINE_DATA, history.empty() ? nullptr : history.c_str())) return false;
        refreshSettings();
        return true;
    }();
    return started;
}

void loadInBackground() {
    static std::once_flag once;
    std::call_once(once, [] { gLoader = std::thread([] { gReady = jolpai_load() != 0; }); });
}

void finishLoading() {
    if (gLoader.joinable()) gLoader.join();
}

bool ready() { return gReady; }

void refreshSettings() {
    struct stat info = {};
    fs::path path = settingsFile();
    const bool there = !path.empty() && stat(path.c_str(), &info) == 0;
    const long long size = there ? static_cast<long long>(info.st_size) : -1;
    if (gSettingsRead && size == gSize && info.st_mtim.tv_sec == gStamp.tv_sec && info.st_mtim.tv_nsec == gStamp.tv_nsec) return;
    gSize = size;
    gStamp = info.st_mtim;
    Settings now = readSettings();
    if (gSettingsRead && now.forgotten != gSettings.forgotten) jolpai_forget();
    gSettings = now;
    gSettingsRead = true;
    jolpai_set("ai", now.aiRanking);
    jolpai_set("choices", now.showChoices);
    jolpai_set("learning", now.learning && !gPrivate);
}

void setPrivate(bool on) {
    if (on == gPrivate) return;
    gPrivate = on;
    jolpai_set("learning", gSettings.learning && !gPrivate);
}

void forgetLearned() { jolpai_forget(); }
int openSession() { return jolpai_open(); }
void closeSession(int session) { jolpai_close(session); }

bool request(int session, const std::string& message, std::string& answer) {
    static thread_local std::vector<char> out(64 * 1024);
    int n = jolpai_request(session, message.c_str(), out.data(), static_cast<int>(out.size()));
    if (n < 0) return false;
    answer.assign(out.data(), static_cast<size_t>(n));
    return true;
}

std::string convert(const std::string& roman) {
    return text([&](char* out, int size) { return jolpai_convert(roman.c_str(), out, size); });
}

std::string bijoyKey(char key) {
    return text([&](char* out, int size) { return jolpai_bijoy_key(key, out, size); });
}

} // namespace engine
} // namespace jolpai
