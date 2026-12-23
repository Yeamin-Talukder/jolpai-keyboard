#include "TextService.h"

#include <inputscope.h>

#include <algorithm>
#include <new>

#include "../common/Jolpai.h"
#include "DisplayAttributes.h"
#include "Module.h"

using jolpai::ComPtr;

namespace {

constexpr LONG kContextLength = 100;
constexpr size_t kMaxNotes = 200;
// From inputscope.h; not every SDK library has their values.
constexpr GUID kInputScopeProperty = {0x1713dd5a, 0x68e7, 0x4a5b, {0x9a, 0xf6, 0x59, 0x2a, 0x59, 0x5c, 0x77, 0x8d}};
constexpr IID kInputScope = {0xfde1eaee, 0x6924, 0x4cdf, {0x91, 0xe7, 0xda, 0x38, 0xcf, 0xf5, 0x55, 0x9d}};
constexpr wchar_t kMoved = 0x1B; // in the notes: the cursor may be anywhere now

/// Runs one function while Windows has the app's text locked for us.
class EditSession final : public ITfEditSession {
public:
    explicit EditSession(std::function<void(TfEditCookie)> work) : work_(std::move(work)) {}

    STDMETHODIMP QueryInterface(REFIID iid, void** object) override {
        if (!object) return E_INVALIDARG;
        *object = nullptr;
        if (!IsEqualIID(iid, IID_IUnknown) && !IsEqualIID(iid, IID_ITfEditSession)) return E_NOINTERFACE;
        *object = static_cast<ITfEditSession*>(this);
        AddRef();
        return S_OK;
    }
    STDMETHODIMP_(ULONG) AddRef() override { return static_cast<ULONG>(InterlockedIncrement(&references_)); }
    STDMETHODIMP_(ULONG) Release() override {
        long left = InterlockedDecrement(&references_);
        if (left == 0) delete this;
        return static_cast<ULONG>(left);
    }
    STDMETHODIMP DoEditSession(TfEditCookie cookie) override {
        try {
            work_(cookie);
            return S_OK;
        } catch (...) {
            return E_FAIL; // out of memory: never take the app down with us
        }
    }

private:
    ~EditSession() = default;
    std::function<void(TfEditCookie)> work_;
    long references_ = 1;
};

/// A number an app or Windows keeps with a text field or a thread; 0 when it isn't set.
LONG compartment(IUnknown* owner, REFGUID which) {
    ComPtr<ITfCompartmentMgr> manager;
    ComPtr<ITfCompartment> found;
    if (!owner || FAILED(owner->QueryInterface(IID_ITfCompartmentMgr, manager.outVoid()))) return 0;
    if (FAILED(manager->GetCompartment(which, found.out()))) return 0;
    VARIANT value;
    VariantInit(&value);
    LONG number = found->GetValue(&value) == S_OK && value.vt == VT_I4 ? value.lVal : 0;
    VariantClear(&value);
    return number;
}

DWORD advise(IUnknown* source, REFIID iid, IUnknown* sink) {
    ComPtr<ITfSource> from;
    DWORD cookie = TF_INVALID_COOKIE;
    if (source && SUCCEEDED(source->QueryInterface(IID_ITfSource, from.outVoid())) &&
        FAILED(from->AdviseSink(iid, sink, &cookie))) cookie = TF_INVALID_COOKIE;
    return cookie;
}

void unadvise(IUnknown* source, DWORD& cookie) {
    ComPtr<ITfSource> from;
    if (cookie != TF_INVALID_COOKIE && source && SUCCEEDED(source->QueryInterface(IID_ITfSource, from.outVoid()))) {
        from->UnadviseSink(cookie);
    }
    cookie = TF_INVALID_COOKIE;
}

void putCursorAfter(TfEditCookie cookie, ITfContext* context, ITfRange* range) {
    ComPtr<ITfRange> end;
    if (FAILED(range->Clone(end.out()))) return;
    end->Collapse(cookie, TF_ANCHOR_END);
    TF_SELECTION selection = {};
    selection.range = end.get();
    selection.style.ase = TF_AE_NONE;
    context->SetSelection(cookie, 1, &selection);
}

ComPtr<ITfRange> selectionRange(TfEditCookie cookie, ITfContext* context) {
    TF_SELECTION selection = {};
    ULONG count = 0;
    ComPtr<ITfRange> range;
    if (context->GetSelection(cookie, TF_DEFAULT_SELECTION, 1, &selection, &count) == S_OK && count == 1) {
        *range.out() = selection.range; // takes over the reference
    }
    return range;
}

} // namespace

// ---------------------------------------------------------------- COM

TextService::TextService() {
    module::addRef();
    list_.onPick = [this](int index) { pick(index); };
}

TextService::~TextService() {
    list_.destroy();
    module::release();
}

STDMETHODIMP TextService::QueryInterface(REFIID iid, void** object) {
    if (!object) return E_INVALIDARG;
    *object = nullptr;
    if (IsEqualIID(iid, IID_IUnknown) || IsEqualIID(iid, IID_ITfTextInputProcessor) || IsEqualIID(iid, IID_ITfTextInputProcessorEx)) {
        *object = static_cast<ITfTextInputProcessorEx*>(this);
    } else if (IsEqualIID(iid, IID_ITfThreadMgrEventSink)) {
        *object = static_cast<ITfThreadMgrEventSink*>(this);
    } else if (IsEqualIID(iid, IID_ITfThreadFocusSink)) {
        *object = static_cast<ITfThreadFocusSink*>(this);
    } else if (IsEqualIID(iid, IID_ITfKeyEventSink)) {
        *object = static_cast<ITfKeyEventSink*>(this);
    } else if (IsEqualIID(iid, IID_ITfCompositionSink)) {
        *object = static_cast<ITfCompositionSink*>(this);
    } else if (IsEqualIID(iid, IID_ITfTextLayoutSink)) {
        *object = static_cast<ITfTextLayoutSink*>(this);
    } else if (IsEqualIID(iid, IID_ITfActiveLanguageProfileNotifySink)) {
        *object = static_cast<ITfActiveLanguageProfileNotifySink*>(this);
    } else if (IsEqualIID(iid, IID_ITfDisplayAttributeProvider)) {
        *object = static_cast<ITfDisplayAttributeProvider*>(this);
    } else {
        return E_NOINTERFACE;
    }
    AddRef();
    return S_OK;
}

STDMETHODIMP_(ULONG) TextService::AddRef() { return static_cast<ULONG>(InterlockedIncrement(&references_)); }

STDMETHODIMP_(ULONG) TextService::Release() {
    long left = InterlockedDecrement(&references_);
    if (left == 0) delete this;
    return static_cast<ULONG>(left);
}

// ---------------------------------------------------------------- Turning on and off

STDMETHODIMP TextService::Activate(ITfThreadMgr* threadMgr, TfClientId client) { return ActivateEx(threadMgr, client, 0); }

STDMETHODIMP TextService::ActivateEx(ITfThreadMgr* threadMgr, TfClientId client, DWORD) {
    threadMgr_ = threadMgr;
    client_ = client;
    readProfile();

    ComPtr<ITfKeystrokeMgr> keys;
    if (FAILED(threadMgr->QueryInterface(IID_ITfKeystrokeMgr, keys.outVoid())) ||
        FAILED(keys->AdviseKeyEventSink(client, static_cast<ITfKeyEventSink*>(this), TRUE))) {
        Deactivate();
        return E_FAIL;
    }
    keysAdvised_ = true;
    IUnknown* self = static_cast<ITfTextInputProcessorEx*>(this);
    threadMgrCookie_ = advise(threadMgr, IID_ITfThreadMgrEventSink, self);
    threadFocusCookie_ = advise(threadMgr, IID_ITfThreadFocusSink, self);
    profileCookie_ = advise(threadMgr, IID_ITfActiveLanguageProfileNotifySink, self);

    ComPtr<ITfCategoryMgr> categories;
    if (SUCCEEDED(CoCreateInstance(CLSID_TF_CategoryMgr, nullptr, CLSCTX_INPROC_SERVER, IID_ITfCategoryMgr, categories.outVoid()))) {
        categories->RegisterGUID(kUnderlinedWord, &underlined_);
        categories->RegisterGUID(kPlainWord, &plain_);
    }
    engine_.ready(); // connect now (and start Jolpai if it isn't running), not at the first key
    return S_OK;
}

STDMETHODIMP TextService::Deactivate() {
    if (!threadMgr_) return S_OK;
    finishWord();
    list_.destroy();
    unadvise(threadMgr_.get(), threadMgrCookie_);
    unadvise(threadMgr_.get(), threadFocusCookie_);
    unadvise(threadMgr_.get(), profileCookie_);
    if (keysAdvised_) {
        ComPtr<ITfKeystrokeMgr> keys = threadMgr_.as<ITfKeystrokeMgr>(IID_ITfKeystrokeMgr);
        if (keys) keys->UnadviseKeyEventSink(client_);
        keysAdvised_ = false;
    }
    threadMgr_.reset();
    client_ = TF_CLIENTID_NULL;
    return S_OK;
}

/// Which of the two keyboards is on.
void TextService::readProfile() {
    ComPtr<ITfInputProcessorProfiles> profiles;
    if (FAILED(CoCreateInstance(CLSID_TF_InputProcessorProfiles, nullptr, CLSCTX_INPROC_SERVER,
                                IID_ITfInputProcessorProfiles, profiles.outVoid()))) return;
    LANGID language = 0;
    GUID profile = {};
    if (SUCCEEDED(profiles->GetActiveLanguageProfile(jolpai::kTextService, &language, &profile))) {
        bijoy_ = IsEqualGUID(profile, jolpai::kProfileBijoy);
    }
}

STDMETHODIMP TextService::OnActivated(REFCLSID service, REFGUID profile, BOOL activated) {
    if (!activated || !IsEqualCLSID(service, jolpai::kTextService)) return S_OK;
    finishWord();
    bijoy_ = IsEqualGUID(profile, jolpai::kProfileBijoy);
    return S_OK;
}

// ---------------------------------------------------------------- Focus

STDMETHODIMP TextService::OnSetFocus(ITfDocumentMgr* now, ITfDocumentMgr* before) {
    if (now == before) return S_OK;
    finishWord();
    engine_.reset();
    notes_.clear();
    return S_OK;
}

STDMETHODIMP TextService::OnKillThreadFocus() {
    list_.hide();
    return S_OK;
}

STDMETHODIMP TextService::OnSetThreadFocus() {
    if (composition_ && list_.hasContent()) {
        ComPtr<ITfContext> context = context_;
        edit(context.get(), TF_ES_READ | TF_ES_ASYNCDONTCARE, [this, context](TfEditCookie c) { placeList(c, context.get()); });
    }
    return S_OK;
}

// ---------------------------------------------------------------- Keys

/// False for fields that take no text, or where the app turned input methods off.
bool TextService::canType(ITfContext* context) {
    if (!context) return false;
    TF_STATUS status = {};
    if (SUCCEEDED(context->GetStatus(&status)) && (status.dwDynamicFlags & TF_SD_READONLY)) return false;
    return !compartment(context, GUID_COMPARTMENT_KEYBOARD_DISABLED) && !compartment(context, GUID_COMPARTMENT_EMPTYCONTEXT) &&
           !compartment(threadMgr_.get(), GUID_COMPARTMENT_KEYBOARD_DISABLED);
}

/// Whether Jolpai takes this key rather than the app (the same rules as TypingSession).
bool TextService::wants(const Key& key) const {
    if (key.kind == Key::Printable) return true;
    if (key.kind != Key::Edit || !composition_) return false;
    return !bijoy_ || key.name == L"space" || key.name == L"back";
}

/// Remembers a key the app handles itself, for apps that don't show input methods their text.
void TextService::note(const Key& key) {
    if (key.kind == Key::Edit && key.name == L"space") notes_ += L' ';
    else if (key.kind == Key::Edit && key.name == L"enter") notes_ += L'\n';
    else if (key.kind == Key::Edit && key.name == L"back") notes_ += L'\b';
    else notes_ = kMoved;
    if (notes_.size() > kMaxNotes) notes_ = kMoved;
}

STDMETHODIMP TextService::OnTestKeyDown(ITfContext* context, WPARAM virtualKey, LPARAM info, BOOL* eaten) {
    if (!eaten) return E_INVALIDARG;
    *eaten = FALSE;
    Key key = readKey(virtualKey, info);
    if (key.kind == Key::Ignore || !canType(context)) return S_OK;
    if (wants(key) && engine_.ready()) {
        *eaten = TRUE;
        return S_OK;
    }
    // An arrow, Ctrl+S, Enter after a Bijoy word: finish the word, then the app has the key.
    finishWord();
    note(key);
    return S_OK;
}

STDMETHODIMP TextService::OnKeyDown(ITfContext* context, WPARAM virtualKey, LPARAM info, BOOL* eaten) {
    if (!eaten) return E_INVALIDARG;
    *eaten = FALSE;
    Key key = readKey(virtualKey, info);
    if (key.kind == Key::Ignore || !canType(context) || !wants(key) || !engine_.ready()) return S_OK;
    if (composition_ && context_.get() != context) finishWord(); // the word is in another field

    ComPtr<ITfContext> here(context);
    std::wstring name = key.name;
    *eaten = edit(context, TF_ES_ASYNCDONTCARE | TF_ES_READWRITE, [this, here, name](TfEditCookie c) { typeKey(c, here.get(), name); });
    return S_OK;
}

STDMETHODIMP TextService::OnTestKeyUp(ITfContext*, WPARAM, LPARAM, BOOL* eaten) {
    if (eaten) *eaten = FALSE;
    return S_OK;
}
STDMETHODIMP TextService::OnKeyUp(ITfContext*, WPARAM, LPARAM, BOOL* eaten) {
    if (eaten) *eaten = FALSE;
    return S_OK;
}
STDMETHODIMP TextService::OnPreservedKey(ITfContext*, REFGUID, BOOL* eaten) {
    if (eaten) *eaten = FALSE;
    return S_OK;
}

// ---------------------------------------------------------------- Changing the text

bool TextService::edit(ITfContext* context, DWORD flags, Edit work) {
    if (!context) return false;
    ComPtr<TextService> alive(this); // the app may let go of us while the work waits
    auto* session = new (std::nothrow) EditSession([alive, work = std::move(work)](TfEditCookie c) { work(c); });
    if (!session) return false;
    HRESULT done = E_FAIL;
    HRESULT asked = context->RequestEditSession(client_, session, flags, &done);
    session->Release();
    return SUCCEEDED(asked) && SUCCEEDED(done);
}

void TextService::typeKey(TfEditCookie cookie, ITfContext* context, const std::wstring& name) {
    const bool printable = name.size() == 1;
    const bool starting = !composition_;
    if (starting && printable && isPassword(cookie, context)) {
        insert(cookie, context, name, 0); // a password is typed as it is; Jolpai never sees it
        return;
    }
    std::wstring before;
    const bool readable = starting && textBefore(cookie, context, before);
    Reply reply;
    const bool answered = engine_.key(layout(), name, readable ? &before : nullptr, notes_, reply);
    notes_.clear();
    if (answered && reply.handled) {
        apply(cookie, context, reply);
        return;
    }
    // Jolpai.exe was closed or updated mid-word: keep what is there and type the key as it is.
    if (composition_) {
        dropWord();
        composition_->EndComposition(cookie);
        composition_.reset();
        context_.reset();
    }
    if (printable) insert(cookie, context, name, 0);
    else if (name == L"space") insert(cookie, context, L" ", 0);
}

void TextService::apply(TfEditCookie cookie, ITfContext* context, const Reply& reply) {
    if (!reply.composing.empty()) {
        if (!composition_ && !startComposition(cookie, context)) {
            engine_.reset(); // the app takes no unfinished text here
            insert(cookie, context, reply.typed.empty() ? reply.composing : reply.typed, 0);
            return;
        }
        setWord(cookie, context, reply.composing, reply.underline);
        if (reply.choices.empty()) {
            list_.clear();
        } else {
            list_.setContent(reply.choices, reply.selected, reply.typed, reply.fontName, reply.fontSize);
            placeList(cookie, context);
        }
        return;
    }
    if (composition_) {
        const bool elsewhere = reply.deleteBefore > 0;
        endWord(cookie, context, elsewhere ? std::wstring() : reply.commit);
        if (elsewhere) insert(cookie, context, reply.commit, reply.deleteBefore);
    } else if (!reply.commit.empty() || reply.deleteBefore > 0) {
        insert(cookie, context, reply.commit, reply.deleteBefore);
    }
}

bool TextService::startComposition(TfEditCookie cookie, ITfContext* context) {
    ComPtr<ITfInsertAtSelection> inserter;
    ComPtr<ITfContextComposition> compositions;
    ComPtr<ITfRange> range;
    if (FAILED(context->QueryInterface(IID_ITfInsertAtSelection, inserter.outVoid())) ||
        FAILED(context->QueryInterface(IID_ITfContextComposition, compositions.outVoid())) ||
        FAILED(inserter->InsertTextAtSelection(cookie, TF_IAS_QUERYONLY, nullptr, 0, range.out())) || !range) return false;
    if (FAILED(compositions->StartComposition(cookie, range.get(), static_cast<ITfCompositionSink*>(this), composition_.out())) ||
        !composition_) return false;
    context_ = ComPtr<ITfContext>(context);
    watchLayout(context);
    return true;
}

void TextService::setWord(TfEditCookie cookie, ITfContext* context, const std::wstring& text, bool underline) {
    ComPtr<ITfRange> range;
    if (FAILED(composition_->GetRange(range.out()))) return;
    if (FAILED(range->SetText(cookie, 0, text.c_str(), static_cast<LONG>(text.size())))) return;
    ComPtr<ITfProperty> attribute;
    TfGuidAtom atom = underline ? underlined_ : plain_;
    if (atom != TF_INVALID_GUIDATOM && SUCCEEDED(context->GetProperty(GUID_PROP_ATTRIBUTE, attribute.out()))) {
        VARIANT value;
        VariantInit(&value);
        value.vt = VT_I4;
        value.lVal = static_cast<LONG>(atom);
        attribute->SetValue(cookie, range.get(), &value);
    }
    putCursorAfter(cookie, context, range.get());
}

/// Ends the unfinished word as [text].
void TextService::endWord(TfEditCookie cookie, ITfContext* context, const std::wstring& text) {
    dropWord();
    ComPtr<ITfComposition> composition = std::move(composition_);
    context_.reset();
    ComPtr<ITfRange> range;
    if (SUCCEEDED(composition->GetRange(range.out()))) {
        ComPtr<ITfProperty> attribute;
        if (SUCCEEDED(context->GetProperty(GUID_PROP_ATTRIBUTE, attribute.out()))) attribute->Clear(cookie, range.get());
        range->SetText(cookie, 0, text.c_str(), static_cast<LONG>(text.size()));
        putCursorAfter(cookie, context, range.get());
    }
    composition->EndComposition(cookie);
}

void TextService::insert(TfEditCookie cookie, ITfContext* context, const std::wstring& text, int deleteBefore) {
    if (deleteBefore > 0) {
        ComPtr<ITfRange> range = selectionRange(cookie, context);
        if (range) {
            LONG moved = 0;
            range->ShiftStart(cookie, -deleteBefore, &moved, nullptr);
            if (SUCCEEDED(range->SetText(cookie, 0, text.c_str(), static_cast<LONG>(text.size())))) {
                putCursorAfter(cookie, context, range.get());
                return;
            }
        }
    }
    ComPtr<ITfInsertAtSelection> inserter;
    ComPtr<ITfRange> range;
    if (SUCCEEDED(context->QueryInterface(IID_ITfInsertAtSelection, inserter.outVoid())) &&
        SUCCEEDED(inserter->InsertTextAtSelection(cookie, 0, text.c_str(), static_cast<LONG>(text.size()), range.out())) && range) {
        putCursorAfter(cookie, context, range.get());
    }
}

/// The text before the cursor; false when the app keeps it to itself.
bool TextService::textBefore(TfEditCookie cookie, ITfContext* context, std::wstring& text) {
    TF_STATUS status = {};
    // Older apps give only the word being typed ("transitory"), which looks like an empty field.
    if (SUCCEEDED(context->GetStatus(&status)) && (status.dwStaticFlags & TF_SS_TRANSITORY)) return false;
    ComPtr<ITfRange> range = selectionRange(cookie, context);
    if (!range) return false;
    LONG moved = 0;
    range->Collapse(cookie, TF_ANCHOR_START);
    if (FAILED(range->ShiftStart(cookie, -kContextLength, &moved, nullptr))) return false;
    wchar_t buffer[kContextLength + 1];
    ULONG length = 0;
    if (FAILED(range->GetText(cookie, 0, buffer, kContextLength, &length))) return false;
    text.assign(buffer, std::min<ULONG>(length, kContextLength));
    return true;
}

bool TextService::isPassword(TfEditCookie cookie, ITfContext* context) {
    ComPtr<ITfReadOnlyProperty> property;
    ComPtr<ITfRange> range = selectionRange(cookie, context);
    if (!range || FAILED(context->GetAppProperty(kInputScopeProperty, property.out())) || !property) return false;
    VARIANT value;
    VariantInit(&value);
    bool password = false;
    if (property->GetValue(cookie, range.get(), &value) == S_OK && value.vt == VT_UNKNOWN && value.punkVal) {
        ComPtr<ITfInputScope> scope;
        InputScope* scopes = nullptr;
        UINT count = 0;
        if (SUCCEEDED(value.punkVal->QueryInterface(kInputScope, scope.outVoid())) &&
            SUCCEEDED(scope->GetInputScopes(&scopes, &count))) {
            for (UINT i = 0; i < count; i++) {
                int s = static_cast<int>(scopes[i]);
                if (s == IS_PASSWORD || s == 63 || s == 64) password = true; // 63, 64: numeric PINs
            }
            CoTaskMemFree(scopes);
        }
    }
    VariantClear(&value);
    return password;
}

// ---------------------------------------------------------------- Finishing a word

void TextService::dropWord() {
    list_.clear();
    stopWatchingLayout();
}

void TextService::finishWord() {
    if (!composition_) return;
    ComPtr<ITfContext> context = context_;
    Edit work = [this, context](TfEditCookie c) {
        if (!composition_) return;
        Reply reply;
        if (engine_.key(layout(), L"commit", nullptr, L"", reply) && !reply.commit.empty()) {
            endWord(c, context.get(), reply.commit);
        } else { // Jolpai.exe is gone: the word stays as it is shown
            dropWord();
            ComPtr<ITfComposition> composition = std::move(composition_);
            context_.reset();
            composition->EndComposition(c);
        }
    };
    // At once if the app lets us, so the word is typed before the key that ended it.
    if (!edit(context.get(), TF_ES_SYNC | TF_ES_READWRITE, work)) edit(context.get(), TF_ES_ASYNC | TF_ES_READWRITE, work);
}

void TextService::pick(int index) {
    if (!composition_) return;
    ComPtr<ITfContext> context = context_;
    edit(context.get(), TF_ES_ASYNCDONTCARE | TF_ES_READWRITE, [this, context, index](TfEditCookie c) {
        if (!composition_) return;
        Reply reply;
        if (engine_.key(layout(), L"pick:" + std::to_wstring(index), nullptr, L"", reply) && reply.handled) apply(c, context.get(), reply);
    });
}

/// The app ended the word itself (a click elsewhere, a page closing): it stays as shown.
STDMETHODIMP TextService::OnCompositionTerminated(TfEditCookie cookie, ITfComposition* composition) {
    if (!composition_) return S_OK;
    ComPtr<ITfContext> context = context_;
    dropWord();
    composition_.reset();
    context_.reset();
    ComPtr<ITfRange> range;
    ComPtr<ITfProperty> attribute;
    if (composition && context && SUCCEEDED(composition->GetRange(range.out())) &&
        SUCCEEDED(context->GetProperty(GUID_PROP_ATTRIBUTE, attribute.out()))) attribute->Clear(cookie, range.get());
    Reply ignored;
    engine_.key(layout(), L"commit", nullptr, L"", ignored); // learned like any typed word
    notes_ = kMoved;
    return S_OK;
}

// ---------------------------------------------------------------- The list's place

void TextService::watchLayout(ITfContext* context) {
    stopWatchingLayout();
    layoutCookie_ = advise(context, IID_ITfTextLayoutSink, static_cast<ITfTextLayoutSink*>(this));
}

void TextService::stopWatchingLayout() {
    if (context_) unadvise(context_.get(), layoutCookie_);
    layoutCookie_ = TF_INVALID_COOKIE;
}

/// The page scrolled, or the app only now knows where the word is.
STDMETHODIMP TextService::OnLayoutChange(ITfContext* context, TfLayoutCode code, ITfContextView*) {
    if (!composition_ || context != context_.get() || !list_.hasContent()) return S_OK;
    if (code == TF_LC_DESTROY) {
        list_.hide();
        return S_OK;
    }
    ComPtr<ITfContext> here(context);
    edit(context, TF_ES_ASYNCDONTCARE | TF_ES_READ, [this, here](TfEditCookie c) { placeList(c, here.get()); });
    return S_OK;
}

void TextService::placeList(TfEditCookie cookie, ITfContext* context) {
    if (!composition_ || !list_.hasContent()) return;
    ComPtr<ITfRange> range;
    ComPtr<ITfContextView> view;
    if (FAILED(composition_->GetRange(range.out())) || FAILED(context->GetActiveView(view.out())) || !view) return;
    HWND owner = nullptr;
    if (FAILED(view->GetWnd(&owner)) || !owner) owner = GetFocus();

    RECT word = {};
    BOOL clipped = FALSE;
    HRESULT found = view->GetTextExt(cookie, range.get(), &word, &clipped);
    if (found == TF_E_NOLAYOUT) return; // OnLayoutChange follows when the app knows
    if (FAILED(found) || IsRectEmpty(&word)) {
        if (word.bottom > word.top) {
            word.right = word.left + 1; // a height is all the list needs
        } else {
            GUITHREADINFO info = {};
            info.cbSize = sizeof info;
            if (GetGUIThreadInfo(GetCurrentThreadId(), &info) && info.hwndCaret) {
                word = info.rcCaret;
                MapWindowPoints(info.hwndCaret, nullptr, reinterpret_cast<POINT*>(&word), 2);
            } else {
                POINT mouse = {};
                GetCursorPos(&mouse);
                word = {mouse.x, mouse.y, mouse.x + 1, mouse.y + 16};
            }
        }
    }
    list_.show(owner, word);
}
