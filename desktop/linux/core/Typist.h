// What typing with Jolpai does in one text field, the same under IBus and Fcitx5. Each of them
// derives from Typist and says how its text fields are read and changed.
#pragma once

#include <cstdint>
#include <string>
#include <vector>

namespace jolpai {

struct KeyPress {
    uint32_t symbol = 0; ///< the X11 keysym
    uint32_t code = 0;   ///< the kernel's key number (evdev), 0 if unknown
    bool shift = false;
    bool capsLock = false;
    bool command = false; ///< Ctrl, Alt or Super is held
};

/// The unfinished word and the rows of the list to show under it.
struct Word {
    std::string text;
    bool underline = false;
    std::string typed;                ///< the Roman letters behind it
    std::vector<std::string> choices; ///< the rows on screen, 9 at most; empty: no list
    int first = 0;                    ///< the first row's place among all the choices
    int highlighted = 0;              ///< a row in `choices`
};

class Typist {
public:
    Typist();
    virtual ~Typist();
    Typist(const Typist&) = delete;
    Typist& operator=(const Typist&) = delete;

    void setBijoy(bool bijoy) { bijoy_ = bijoy; }

    /// Handles a key press; false when the app should have the key.
    bool key(const KeyPress& press);
    /// A click on a row of the list.
    void pick(int row);
    /// Ends the word and types it.
    void finish();
    /// The word ended without us: the app or the input framework already typed it as shown.
    void wordTaken();
    /// Another text field.
    void enterField();

    bool composing() const { return composing_; }

protected:
    /// The text before the cursor, up to about 100 characters; false when the app doesn't give it.
    virtual bool textBefore(std::string& text) = 0;
    /// Removes [characters] before the cursor.
    virtual void remove(int characters) = 0;
    virtual void commit(const std::string& text) = 0;
    virtual void show(const Word& word) = 0;
    virtual void hide() = 0;

private:
    struct Key {
        enum Kind { Ignore, Other, Printable, Edit } kind = Other;
        std::string name;
    };
    Key read(const KeyPress& press) const;
    void note(const Key& key);
    bool send(const std::string& key, bool starting);

    int session_ = 0;
    bool bijoy_ = false;
    bool composing_ = false;
    int first_ = 0;
    std::string notes_; ///< keys the app handled since the last message to the engine
};

} // namespace jolpai
