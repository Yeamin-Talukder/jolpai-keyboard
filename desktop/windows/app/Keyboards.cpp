#include "Keyboards.h"

#include <windows.h>

#include <string>
#include <vector>

#include "../common/Jolpai.h"

namespace {

// input.dll has these but the SDK has no header for them; they are documented under
// "InstallLayoutOrTip" and "EnumEnabledLayoutOrTip" (Text Services Framework).
struct LayoutOrTip {
    DWORD type; // 1: a text service
    LANGID language;
    CLSID service;
    GUID profile;
    GUID category;
    DWORD substitute;
    DWORD flags;
    WCHAR id[MAX_PATH];
};
using Install = BOOL(WINAPI*)(LPCWSTR list, DWORD flags);
using EnumEnabled = UINT(WINAPI*)(LPCWSTR user, LPCWSTR system, LPCWSTR software, LayoutOrTip* out, UINT count);
constexpr DWORD kUninstall = 1;

template <class F>
F function(const char* name) {
    static HMODULE dll = LoadLibraryExW(L"input.dll", nullptr, LOAD_LIBRARY_SEARCH_SYSTEM32);
    return dll ? reinterpret_cast<F>(reinterpret_cast<void*>(GetProcAddress(dll, name))) : nullptr;
}

const GUID& profile(keyboards::Which which) { return which == keyboards::Avro ? jolpai::kProfileAvro : jolpai::kProfileBijoy; }

} // namespace

namespace keyboards {

bool isOn(Which which) {
    auto list = function<EnumEnabled>("EnumEnabledLayoutOrTip");
    if (!list) return false;
    UINT count = list(nullptr, nullptr, nullptr, nullptr, 0);
    std::vector<LayoutOrTip> all(count);
    if (count) count = list(nullptr, nullptr, nullptr, all.data(), count);
    for (UINT i = 0; i < count && i < all.size(); i++) {
        if (all[i].type == 1 && IsEqualGUID(all[i].service, jolpai::kTextService) && IsEqualGUID(all[i].profile, profile(which))) return true;
    }
    return false;
}

bool setOn(Which which, bool on) {
    auto install = function<Install>("InstallLayoutOrTip");
    if (!install) return false;
    wchar_t service[40], guid[40], id[100];
    StringFromGUID2(jolpai::kTextService, service, 40);
    StringFromGUID2(profile(which), guid, 40);
    wsprintfW(id, L"%04x:%s%s", jolpai::kLanguage, service, guid);
    return install(id, on ? 0 : kUninstall) != FALSE;
}

} // namespace keyboards
