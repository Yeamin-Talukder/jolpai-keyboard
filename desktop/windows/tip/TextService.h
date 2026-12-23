#pragma once

#include <msctf.h>

#include <functional>
#include <string>

#include "../common/ComPtr.h"
#include "CandidateList.h"
#include "EngineClient.h"
#include "Keys.h"

/// Jolpai in one thread of an app: Windows gives it the keys, it asks Jolpai.exe what they mean
/// (TypingSession in desktop/engine holds the rules) and changes the app's text.
class TextService final : public ITfTextInputProcessorEx,
                          public ITfThreadMgrEventSink,
                          public ITfThreadFocusSink,
                          public ITfKeyEventSink,
                          public ITfCompositionSink,
                          public ITfTextLayoutSink,
                          public ITfActiveLanguageProfileNotifySink,
                          public ITfDisplayAttributeProvider {
public:
    TextService();

    // IUnknown
    STDMETHODIMP QueryInterface(REFIID iid, void** object) override;
    STDMETHODIMP_(ULONG) AddRef() override;
    STDMETHODIMP_(ULONG) Release() override;

    // ITfTextInputProcessorEx
    STDMETHODIMP Activate(ITfThreadMgr* threadMgr, TfClientId client) override;
    STDMETHODIMP ActivateEx(ITfThreadMgr* threadMgr, TfClientId client, DWORD flags) override;
    STDMETHODIMP Deactivate() override;

    // ITfThreadMgrEventSink
    STDMETHODIMP OnInitDocumentMgr(ITfDocumentMgr*) override { return S_OK; }
    STDMETHODIMP OnUninitDocumentMgr(ITfDocumentMgr*) override { return S_OK; }
    STDMETHODIMP OnSetFocus(ITfDocumentMgr* now, ITfDocumentMgr* before) override;
    STDMETHODIMP OnPushContext(ITfContext*) override { return S_OK; }
    STDMETHODIMP OnPopContext(ITfContext*) override { return S_OK; }

    // ITfThreadFocusSink
    STDMETHODIMP OnSetThreadFocus() override;
    STDMETHODIMP OnKillThreadFocus() override;

    // ITfKeyEventSink
    STDMETHODIMP OnSetFocus(BOOL) override { return S_OK; }
    STDMETHODIMP OnTestKeyDown(ITfContext* context, WPARAM key, LPARAM info, BOOL* eaten) override;
    STDMETHODIMP OnKeyDown(ITfContext* context, WPARAM key, LPARAM info, BOOL* eaten) override;
    STDMETHODIMP OnTestKeyUp(ITfContext*, WPARAM, LPARAM, BOOL* eaten) override;
    STDMETHODIMP OnKeyUp(ITfContext*, WPARAM, LPARAM, BOOL* eaten) override;
    STDMETHODIMP OnPreservedKey(ITfContext*, REFGUID, BOOL* eaten) override;

    // ITfCompositionSink
    STDMETHODIMP OnCompositionTerminated(TfEditCookie cookie, ITfComposition* composition) override;

    // ITfTextLayoutSink
    STDMETHODIMP OnLayoutChange(ITfContext* context, TfLayoutCode code, ITfContextView* view) override;

    // ITfActiveLanguageProfileNotifySink
    STDMETHODIMP OnActivated(REFCLSID service, REFGUID profile, BOOL activated) override;

    // ITfDisplayAttributeProvider
    STDMETHODIMP EnumDisplayAttributeInfo(IEnumTfDisplayAttributeInfo** all) override;
    STDMETHODIMP GetDisplayAttributeInfo(REFGUID guid, ITfDisplayAttributeInfo** info) override;

private:
    ~TextService();

    using Edit = std::function<void(TfEditCookie)>;
    bool edit(ITfContext* context, DWORD flags, Edit work);

    bool canType(ITfContext* context);
    bool wants(const Key& key) const;
    void note(const Key& key);
    Key readKey(WPARAM key, LPARAM info) const { return Key::read(key, info, bijoy_); }
    const wchar_t* layout() const { return bijoy_ ? L"bijoy" : L"avro"; }

    // Inside an edit session
    void typeKey(TfEditCookie cookie, ITfContext* context, const std::wstring& name);
    void apply(TfEditCookie cookie, ITfContext* context, const Reply& reply);
    bool startComposition(TfEditCookie cookie, ITfContext* context);
    void setWord(TfEditCookie cookie, ITfContext* context, const std::wstring& text, bool underline);
    void endWord(TfEditCookie cookie, ITfContext* context, const std::wstring& text);
    void insert(TfEditCookie cookie, ITfContext* context, const std::wstring& text, int deleteBefore);
    bool textBefore(TfEditCookie cookie, ITfContext* context, std::wstring& text);
    bool isPassword(TfEditCookie cookie, ITfContext* context);
    void placeList(TfEditCookie cookie, ITfContext* context);

    /// Types the unfinished word as it stands.
    void finishWord();
    void pick(int index);
    void dropWord();
    void readProfile();
    void watchLayout(ITfContext* context);
    void stopWatchingLayout();

    long references_ = 1;
    jolpai::ComPtr<ITfThreadMgr> threadMgr_;
    TfClientId client_ = TF_CLIENTID_NULL;
    DWORD threadMgrCookie_ = TF_INVALID_COOKIE;
    DWORD threadFocusCookie_ = TF_INVALID_COOKIE;
    DWORD profileCookie_ = TF_INVALID_COOKIE;
    DWORD layoutCookie_ = TF_INVALID_COOKIE;
    bool keysAdvised_ = false;
    TfGuidAtom underlined_ = TF_INVALID_GUIDATOM;
    TfGuidAtom plain_ = TF_INVALID_GUIDATOM;

    bool bijoy_ = false;
    EngineClient engine_;
    CandidateList list_;

    /// The unfinished word in the app's text, and where it is.
    jolpai::ComPtr<ITfComposition> composition_;
    jolpai::ComPtr<ITfContext> context_;

    /// Keys the app handled itself since the engine was last asked (see TypingSession.noteTyped).
    std::wstring notes_;
};
