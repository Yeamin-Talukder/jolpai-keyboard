// Turning the two keyboards on and off in the desktop's own list of input sources.
#pragma once

#include <string>

namespace keyboards {

enum Which { Avro, Bijoy };
/// Which list this desktop uses.
enum class System { None, Gnome, Cinnamon, IBus, Fcitx5 };

System system();
bool isOn(Which which);
/// Adds or removes a keyboard. On failure [problem] says what to do by hand.
bool setOn(Which which, bool on, std::string& problem);

} // namespace keyboards
