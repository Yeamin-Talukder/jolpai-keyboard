// The DLL's entry points: Windows makes a TextService through these in each app, and the installer
// calls DllRegisterServer (regsvr32) once to add Jolpai's two keyboards to Windows.
#include "Module.h"

#include <msctf.h>
#include <olectl.h>

#include <new>
#include <string>

#include "../common/ComPtr.h"
#include "../common/Jolpai.h"
#include "TextService.h"

using namespace jolpai;

namespace {

HINSTANCE gInstance = nullptr;
long gObjects = 0;

class Factory final : public IClassFactory {
public:
    // One static object, alive as long as the DLL.
    STDMETHODIMP QueryInterface(REFIID iid, void** object) override {
        if (!object) return E_INVALIDARG;
        *object = nullptr;
        if (!IsEqualIID(iid, IID_IUnknown) && !IsEqualIID(iid, IID_IClassFactory)) return E_NOINTERFACE;
        *object = static_cast<IClassFactory*>(this);
        AddRef();
        return S_OK;
    }
    STDMETHODIMP_(ULONG) AddRef() override {
        module::addRef();
        return 2;
    }
    STDMETHODIMP_(ULONG) Release() override {
        module::release();
        return 1;
    }
    STDMETHODIMP CreateInstance(IUnknown* outer, REFIID iid, void** object) override {
        if (!object) return E_INVALIDARG;
        *object = nullptr;
        if (outer) return CLASS_E_NOAGGREGATION;
        auto* service = new (std::nothrow) TextService();
        if (!service) return E_OUTOFMEMORY;
        HRESULT result = service->QueryInterface(iid, object);
        service->Release();
        return result;
    }
    STDMETHODIMP LockServer(BOOL lock) override {
        if (lock) module::addRef();
        else module::release();
        return S_OK;
    }
};

Factory gFactory;

std::wstring guidText(REFGUID guid) {
    wchar_t text[40] = {};
    StringFromGUID2(guid, text, 40);
    return text;
}

std::wstring classKey() { return L"CLSID\\" + guidText(kTextService); }

bool setValue(const std::wstring& key, const wchar_t* name, const std::wstring& value) {
    return RegSetKeyValueW(HKEY_CLASSES_ROOT, key.c_str(), name, REG_SZ, value.c_str(),
                           static_cast<DWORD>((value.size() + 1) * sizeof(wchar_t))) == ERROR_SUCCESS;
}

struct Keyboard { const GUID& profile; const wchar_t* title; int icon; };
const Keyboard kKeyboards[] = {
    {kProfileAvro, L"Jolpai Avro", 101},
    {kProfileBijoy, L"Jolpai Bijoy-style", 102},
};

/// What Jolpai can do: be a keyboard, style its text, and work in Store apps and the taskbar.
/// Not listed for the sign-in and administrator-prompt screens (TIPCAP_SECUREMODE), on purpose.
const GUID* const kCategories[] = {
    &GUID_TFCAT_TIP_KEYBOARD,
    &GUID_TFCAT_DISPLAYATTRIBUTEPROVIDER,
    &GUID_TFCAT_TIPCAP_IMMERSIVESUPPORT,
    &GUID_TFCAT_TIPCAP_SYSTRAYSUPPORT,
};

HRESULT registerKeyboards(const std::wstring& dll) {
    ComPtr<ITfInputProcessorProfiles> profiles;
    HRESULT hr = CoCreateInstance(CLSID_TF_InputProcessorProfiles, nullptr, CLSCTX_INPROC_SERVER, IID_ITfInputProcessorProfiles, profiles.outVoid());
    if (FAILED(hr)) return hr;
    if (FAILED(hr = profiles->Register(kTextService))) return hr;
    ComPtr<ITfInputProcessorProfileMgr> manager = profiles.as<ITfInputProcessorProfileMgr>(IID_ITfInputProcessorProfileMgr);
    if (!manager) return E_NOINTERFACE;
    for (const Keyboard& k : kKeyboards) {
        hr = manager->RegisterProfile(kTextService, kLanguage, k.profile, k.title, static_cast<ULONG>(wcslen(k.title)),
                                      dll.c_str(), static_cast<ULONG>(dll.size()), static_cast<ULONG>(-k.icon),
                                      nullptr, 0, TRUE, 0);
        if (FAILED(hr)) return hr;
    }
    ComPtr<ITfCategoryMgr> categories;
    hr = CoCreateInstance(CLSID_TF_CategoryMgr, nullptr, CLSCTX_INPROC_SERVER, IID_ITfCategoryMgr, categories.outVoid());
    if (FAILED(hr)) return hr;
    for (const GUID* category : kCategories) {
        if (FAILED(hr = categories->RegisterCategory(kTextService, *category, kTextService))) return hr;
    }
    return S_OK;
}

void unregisterKeyboards() {
    ComPtr<ITfCategoryMgr> categories;
    if (SUCCEEDED(CoCreateInstance(CLSID_TF_CategoryMgr, nullptr, CLSCTX_INPROC_SERVER, IID_ITfCategoryMgr, categories.outVoid()))) {
        for (const GUID* category : kCategories) categories->UnregisterCategory(kTextService, *category, kTextService);
    }
    ComPtr<ITfInputProcessorProfiles> profiles;
    if (SUCCEEDED(CoCreateInstance(CLSID_TF_InputProcessorProfiles, nullptr, CLSCTX_INPROC_SERVER, IID_ITfInputProcessorProfiles, profiles.outVoid()))) {
        profiles->Unregister(kTextService);
    }
}

/// regsvr32 has COM ready; other callers may not.
struct ComScope {
    HRESULT started = CoInitializeEx(nullptr, COINIT_APARTMENTTHREADED);
    ~ComScope() { if (SUCCEEDED(started)) CoUninitialize(); }
};

} // namespace

namespace module {
HINSTANCE instance() { return gInstance; }
void addRef() { InterlockedIncrement(&gObjects); }
void release() { InterlockedDecrement(&gObjects); }
} // namespace module

BOOL WINAPI DllMain(HINSTANCE instance, DWORD reason, LPVOID) {
    if (reason == DLL_PROCESS_ATTACH) {
        gInstance = instance;
        DisableThreadLibraryCalls(instance);
    } else if (reason == DLL_PROCESS_DETACH) {
        CandidateList::unregisterClass();
    }
    return TRUE;
}

STDAPI DllGetClassObject(REFCLSID service, REFIID iid, void** object) {
    if (!object) return E_INVALIDARG;
    *object = nullptr;
    if (!IsEqualCLSID(service, kTextService)) return CLASS_E_CLASSNOTAVAILABLE;
    return gFactory.QueryInterface(iid, object);
}

STDAPI DllCanUnloadNow() { return gObjects == 0 ? S_OK : S_FALSE; }

STDAPI DllUnregisterServer() {
    ComScope com;
    unregisterKeyboards();
    RegDeleteTreeW(HKEY_CLASSES_ROOT, classKey().c_str());
    return S_OK;
}

STDAPI DllRegisterServer() {
    ComScope com;
    wchar_t path[MAX_PATH];
    DWORD n = GetModuleFileNameW(gInstance, path, MAX_PATH);
    if (n == 0 || n >= MAX_PATH) return E_FAIL;
    std::wstring server = classKey() + L"\\InprocServer32";
    if (!setValue(classKey(), nullptr, L"Jolpai Keyboard") || !setValue(server, nullptr, path) ||
        !setValue(server, L"ThreadingModel", L"Apartment")) return SELFREG_E_CLASS;
    HRESULT hr = registerKeyboards(path);
    if (FAILED(hr)) DllUnregisterServer();
    return hr;
}
