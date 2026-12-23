#pragma once

#include <windows.h>

/// The Jolpai window: a welcome guide, the settings, and the Avro and Bijoy key guides.
namespace window {
enum Page { Welcome, Keyboards, AvroGuide, BijoyLayout, About, PageCount };

void open(HINSTANCE instance, Page page);
/// Tab, Enter and the like in the window. True when the message was used.
bool translate(MSG& message);
/// The dictionary finished loading: draw the guides again with it.
void engineLoaded();
} // namespace window
