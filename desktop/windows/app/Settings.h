#pragma once

#include <string>

/// The user's choices, kept in HKEY_CURRENT_USER\Software\Jolpai and applied at once.
namespace settings {

struct Values {
    bool aiRanking = true;
    bool learning = true;
    bool showChoices = true;
    int fontSize = 17;
    std::wstring fontName; // empty: Nirmala UI
};

/// Reads the saved values and gives them to the engine.
void load();
Values get();
void change(const Values& values);

} // namespace settings
