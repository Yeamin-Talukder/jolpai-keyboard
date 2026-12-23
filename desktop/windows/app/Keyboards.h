#pragma once

/// Jolpai's two keyboards in the user's Windows language list (Settings → Time & language).
namespace keyboards {
enum Which { Avro, Bijoy };

bool isOn(Which which);
/// Adds the keyboard to the list, or takes it out. No administrator rights are needed.
bool setOn(Which which, bool on);
} // namespace keyboards
