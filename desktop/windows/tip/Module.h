#pragma once

#include <windows.h>

/// The DLL itself: its handle, and how many objects still need it loaded.
namespace module {
HINSTANCE instance();
void addRef();
void release();
} // namespace module
