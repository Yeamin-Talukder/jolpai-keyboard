#include "Settings.h"

#include <windows.h>

#include <algorithm>
#include <mutex>

#include "Engine.h"

namespace {

constexpr wchar_t kKey[] = L"Software\\Jolpai";
std::mutex gLock; // the pipe threads read while the window changes
settings::Values gValues;

int number(const wchar_t* name, int otherwise) {
    DWORD value = 0, size = sizeof value;
    return RegGetValueW(HKEY_CURRENT_USER, kKey, name, RRF_RT_REG_DWORD, nullptr, &value, &size) == ERROR_SUCCESS
        ? static_cast<int>(value) : otherwise;
}

void save(const wchar_t* name, int value) {
    DWORD v = static_cast<DWORD>(value);
    RegSetKeyValueW(HKEY_CURRENT_USER, kKey, name, REG_DWORD, &v, sizeof v);
}

void apply(const settings::Values& v) {
    engine::set("ai", v.aiRanking);
    engine::set("learning", v.learning);
    engine::set("choices", v.showChoices);
}

} // namespace

namespace settings {

void load() {
    Values v;
    v.aiRanking = number(L"AiRanking", 1) != 0;
    v.learning = number(L"Learning", 1) != 0;
    v.showChoices = number(L"ShowChoices", 1) != 0;
    v.fontSize = std::clamp(number(L"FontSize", 17), 12, 32);
    wchar_t font[LF_FACESIZE] = {};
    DWORD size = sizeof font;
    if (RegGetValueW(HKEY_CURRENT_USER, kKey, L"FontName", RRF_RT_REG_SZ, nullptr, font, &size) == ERROR_SUCCESS) v.fontName = font;
    {
        std::lock_guard<std::mutex> hold(gLock);
        gValues = v;
    }
    apply(v);
}

Values get() {
    std::lock_guard<std::mutex> hold(gLock);
    return gValues;
}

void change(const Values& v) {
    {
        std::lock_guard<std::mutex> hold(gLock);
        gValues = v;
    }
    save(L"AiRanking", v.aiRanking);
    save(L"Learning", v.learning);
    save(L"ShowChoices", v.showChoices);
    save(L"FontSize", v.fontSize);
    RegSetKeyValueW(HKEY_CURRENT_USER, kKey, L"FontName", REG_SZ, v.fontName.c_str(),
                    static_cast<DWORD>((v.fontName.size() + 1) * sizeof(wchar_t)));
    apply(v);
}

} // namespace settings
