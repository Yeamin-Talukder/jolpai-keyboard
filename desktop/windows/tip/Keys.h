#pragma once

#include <windows.h>

#include <string>

/// What a key press means to Jolpai.
struct Key {
    enum Kind {
        Ignore,    // Shift and the like on their own: nothing happens
        Printable, // `name` is the one character
        Edit,      // `name` is space, back, enter, esc, up, down, tab or backtab
        Other,     // arrows, function keys, anything with Ctrl, Alt or the Windows key
    };
    Kind kind = Other;
    std::wstring name;

    /// The key as on a US keyboard, whatever layout Windows has underneath (Avro and Bijoy are
    /// both laid out on it). [bijoy]: Caps Lock is ignored, since Bijoy's capitals are other letters.
    static Key read(WPARAM virtualKey, LPARAM info, bool bijoy);
};
