#pragma once

#include <windows.h>

#include <functional>
#include <string>
#include <vector>

/// The list of Avro choices under the word being typed, in Jolpai's olive colours. It lives in the
/// app being typed in, never takes the focus, and a click on a choice types it.
class CandidateList {
public:
    std::function<void(int)> onPick;

    CandidateList() = default;
    CandidateList(const CandidateList&) = delete;
    CandidateList& operator=(const CandidateList&) = delete;
    ~CandidateList() { destroy(); }

    void setContent(std::vector<std::wstring> choices, int selected, std::wstring typed, std::wstring fontName, int fontSize);
    /// Shows the list under [word] (screen pixels), or above it near the bottom of the screen.
    void show(HWND owner, const RECT& word);
    void hide();
    void destroy();
    bool hasContent() const { return !choices_.empty(); }
    void clear();

    static void unregisterClass();

private:
    static LRESULT CALLBACK windowProc(HWND, UINT, WPARAM, LPARAM);
    LRESULT handle(UINT message, WPARAM w, LPARAM l);
    bool create(HWND owner);
    SIZE measure();
    void paint(HDC dc, const RECT& area);
    int rowAt(int y) const;
    int scaled(int v) const { return MulDiv(v, dpi_, 96); }
    void makeFonts();
    void dropFonts();

    HWND window_ = nullptr;
    HWND owner_ = nullptr;
    std::vector<std::wstring> choices_;
    std::wstring typed_;
    std::wstring fontName_;
    int fontSize_ = 17;
    int selected_ = 0;
    int first_ = 0; // the first choice shown, when there are more than fit
    int dpi_ = 96;
    int rowHeight_ = 0;
    int headHeight_ = 0;
    int numberWidth_ = 0;
    HFONT wordFont_ = nullptr;
    HFONT smallFont_ = nullptr;
};
