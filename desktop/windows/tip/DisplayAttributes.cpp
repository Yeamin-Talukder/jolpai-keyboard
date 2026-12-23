#include "DisplayAttributes.h"

#include <oleauto.h>

#include <new>

#include "TextService.h"

namespace {

template <class Interface>
class Counted : public Interface {
public:
    explicit Counted(REFIID iid) : iid_(iid) {}
    STDMETHODIMP QueryInterface(REFIID iid, void** object) override {
        if (!object) return E_INVALIDARG;
        *object = nullptr;
        if (!IsEqualIID(iid, IID_IUnknown) && !IsEqualIID(iid, iid_)) return E_NOINTERFACE;
        *object = static_cast<Interface*>(this);
        AddRef();
        return S_OK;
    }
    STDMETHODIMP_(ULONG) AddRef() override { return static_cast<ULONG>(InterlockedIncrement(&references_)); }
    STDMETHODIMP_(ULONG) Release() override {
        long left = InterlockedDecrement(&references_);
        if (left == 0) delete this;
        return static_cast<ULONG>(left);
    }

protected:
    virtual ~Counted() = default;

private:
    const IID iid_;
    long references_ = 1;
};

class WordStyle final : public Counted<ITfDisplayAttributeInfo> {
public:
    explicit WordStyle(REFGUID guid) : Counted(IID_ITfDisplayAttributeInfo), guid_(guid) {}
    STDMETHODIMP GetGUID(GUID* guid) override {
        if (!guid) return E_INVALIDARG;
        *guid = guid_;
        return S_OK;
    }
    STDMETHODIMP GetDescription(BSTR* text) override {
        if (!text) return E_INVALIDARG;
        *text = SysAllocString(L"Jolpai word");
        return *text ? S_OK : E_OUTOFMEMORY;
    }
    STDMETHODIMP GetAttributeInfo(TF_DISPLAYATTRIBUTE* style) override {
        if (!style) return E_INVALIDARG;
        *style = {};
        style->crText.type = TF_CT_NONE;
        style->crBk.type = TF_CT_NONE;
        style->crLine.type = TF_CT_NONE;
        style->lsStyle = IsEqualGUID(guid_, kUnderlinedWord) ? TF_LS_SOLID : TF_LS_NONE;
        style->fBoldLine = FALSE;
        style->bAttr = IsEqualGUID(guid_, kUnderlinedWord) ? TF_ATTR_INPUT : TF_ATTR_FIXEDCONVERTED;
        return S_OK;
    }
    STDMETHODIMP SetAttributeInfo(const TF_DISPLAYATTRIBUTE*) override { return E_NOTIMPL; }
    STDMETHODIMP Reset() override { return S_OK; }

private:
    const GUID guid_;
};

class WordStyles final : public Counted<IEnumTfDisplayAttributeInfo> {
public:
    explicit WordStyles(ULONG at) : Counted(IID_IEnumTfDisplayAttributeInfo), at_(at) {}
    STDMETHODIMP Clone(IEnumTfDisplayAttributeInfo** copy) override {
        if (!copy) return E_INVALIDARG;
        *copy = new (std::nothrow) WordStyles(at_);
        return *copy ? S_OK : E_OUTOFMEMORY;
    }
    STDMETHODIMP Next(ULONG count, ITfDisplayAttributeInfo** infos, ULONG* fetched) override {
        if (!infos) return E_INVALIDARG;
        ULONG n = 0;
        while (n < count && at_ < 2) {
            if (FAILED(createDisplayAttribute(at_ == 0 ? kUnderlinedWord : kPlainWord, &infos[n]))) break;
            n++;
            at_++;
        }
        if (fetched) *fetched = n;
        return n == count ? S_OK : S_FALSE;
    }
    STDMETHODIMP Reset() override {
        at_ = 0;
        return S_OK;
    }
    STDMETHODIMP Skip(ULONG count) override {
        if (count > 2 - at_) {
            at_ = 2;
            return S_FALSE;
        }
        at_ += count;
        return S_OK;
    }

private:
    ULONG at_;
};

} // namespace

HRESULT createDisplayAttribute(REFGUID guid, ITfDisplayAttributeInfo** info) {
    if (!info) return E_INVALIDARG;
    *info = nullptr;
    if (!IsEqualGUID(guid, kUnderlinedWord) && !IsEqualGUID(guid, kPlainWord)) return E_INVALIDARG;
    *info = new (std::nothrow) WordStyle(guid);
    return *info ? S_OK : E_OUTOFMEMORY;
}

HRESULT createDisplayAttributeEnum(IEnumTfDisplayAttributeInfo** all) {
    if (!all) return E_INVALIDARG;
    *all = new (std::nothrow) WordStyles(0);
    return *all ? S_OK : E_OUTOFMEMORY;
}

STDMETHODIMP TextService::EnumDisplayAttributeInfo(IEnumTfDisplayAttributeInfo** all) { return createDisplayAttributeEnum(all); }

STDMETHODIMP TextService::GetDisplayAttributeInfo(REFGUID guid, ITfDisplayAttributeInfo** info) {
    return createDisplayAttribute(guid, info);
}
