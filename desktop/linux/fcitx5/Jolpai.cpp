// Jolpai for Fcitx5: an add-on that Fcitx5 loads, with the "Jolpai Avro" and "Jolpai Bijoy-style"
// keyboards.
#include <fcitx-utils/capabilityflags.h>
#include <fcitx-utils/key.h>
#include <fcitx-utils/utf8.h>
#include <fcitx/addonfactory.h>
#include <fcitx/addonmanager.h>
#include <fcitx/candidatelist.h>
#include <fcitx/inputcontext.h>
#include <fcitx/inputcontextmanager.h>
#include <fcitx/inputcontextproperty.h>
#include <fcitx/inputmethodengine.h>
#include <fcitx/inputpanel.h>
#include <fcitx/instance.h>
#include <fcitx/surroundingtext.h>

#include <algorithm>
#include <memory>
#include <string>

#include "../core/Engine.h"
#include "../core/Typist.h"

namespace {

using fcitx::CapabilityFlag;

class FcitxTypist;

/// A row of the list; a click on it types the choice.
class Choice final : public fcitx::CandidateWord {
public:
    Choice(FcitxTypist* typist, int row, const std::string& text) : CandidateWord(fcitx::Text(text)), typist_(typist), row_(row) {}
    void select(fcitx::InputContext*) const override;

private:
    FcitxTypist* typist_;
    int row_;
};

/// The typing in one app's text fields; Fcitx5 keeps one for each input context.
class FcitxTypist final : public fcitx::InputContextProperty, public jolpai::Typist {
public:
    explicit FcitxTypist(fcitx::InputContext& context) : context_(context) {}

protected:
    bool textBefore(std::string& text) override {
        const fcitx::SurroundingText& around = context_.surroundingText();
        if (!context_.capabilityFlags().test(CapabilityFlag::SurroundingText) || !around.isValid()) return false;
        const std::string& all = around.text();
        const size_t length = fcitx::utf8::lengthValidated(all);
        if (length == fcitx::utf8::INVALID_LENGTH) return false;
        const size_t end = std::min<size_t>(std::min(around.cursor(), around.anchor()), length); // typing replaces a selection
        const auto from = fcitx::utf8::nextNChar(all.begin(), end > 100 ? end - 100 : 0);
        text.assign(from, fcitx::utf8::nextNChar(all.begin(), end));
        return true;
    }

    void remove(int characters) override { context_.deleteSurroundingText(-characters, static_cast<unsigned>(characters)); }

    void commit(const std::string& text) override { context_.commitString(text); }

    void show(const jolpai::Word& word) override {
        fcitx::InputPanel& panel = context_.inputPanel();
        panel.reset();
        fcitx::Text text(word.text, word.underline ? fcitx::TextFormatFlag::Underline : fcitx::TextFormatFlag::NoFlag);
        text.setCursor(static_cast<int>(word.text.size()));
        if (context_.capabilityFlags().test(CapabilityFlag::Preedit)) panel.setClientPreedit(text);
        else panel.setPreedit(text);
        if (!word.choices.empty()) {
            panel.setAuxUp(fcitx::Text(word.typed));
            auto list = std::make_unique<fcitx::CommonCandidateList>();
            list->setPageSize(static_cast<int>(word.choices.size()));
            list->setLayoutHint(fcitx::CandidateLayoutHint::Vertical);
            list->setLabels({"1. ", "2. ", "3. ", "4. ", "5. ", "6. ", "7. ", "8. ", "9. "});
            for (size_t i = 0; i < word.choices.size(); i++) list->append(std::make_unique<Choice>(this, static_cast<int>(i), word.choices[i]));
            list->setGlobalCursorIndex(word.highlighted);
            panel.setCandidateList(std::move(list));
        }
        refresh();
    }

    void hide() override {
        context_.inputPanel().reset();
        refresh();
    }

private:
    void refresh() {
        context_.updatePreedit();
        context_.updateUserInterface(fcitx::UserInterfaceComponent::InputPanel);
    }

    fcitx::InputContext& context_;
};

void Choice::select(fcitx::InputContext*) const {
    FcitxTypist* typist = typist_; // picking replaces the list, and this row with it
    const int row = row_;
    typist->pick(row);
}

class JolpaiAddon final : public fcitx::InputMethodEngine {
public:
    explicit JolpaiAddon(fcitx::Instance* instance)
        : instance_(instance), typists_([](fcitx::InputContext& context) { return new FcitxTypist(context); }) {
        if (!jolpai::engine::start()) throw std::runtime_error("Jolpai's Bangla engine could not start");
        jolpai::engine::loadInBackground();
        instance_->inputContextManager().registerProperty("jolpaiTypist", &typists_);
    }

    ~JolpaiAddon() override { jolpai::engine::finishLoading(); }

    void keyEvent(const fcitx::InputMethodEntry& entry, fcitx::KeyEvent& event) override {
        fcitx::InputContext* context = event.inputContext();
        const auto capabilities = context->capabilityFlags();
        if (event.isRelease() || capabilities.test(CapabilityFlag::Password)) return;
        FcitxTypist* typist = context->propertyFor(&typists_);
        typist->setBijoy(entry.uniqueName() == "jolpai-bijoy");
        jolpai::engine::setPrivate(capabilities.test(CapabilityFlag::Sensitive));

        const fcitx::Key key = event.rawKey();
        const fcitx::KeyStates states = key.states();
        jolpai::KeyPress press;
        press.symbol = static_cast<uint32_t>(key.sym());
        press.code = key.code() > 8 ? static_cast<uint32_t>(key.code() - 8) : 0;
        press.shift = states.test(fcitx::KeyState::Shift);
        press.capsLock = states.test(fcitx::KeyState::CapsLock);
        press.command = states.testAny(fcitx::KeyStates{fcitx::KeyState::Ctrl, fcitx::KeyState::Alt, fcitx::KeyState::Super});
        if (typist->key(press)) event.filterAndAccept();
    }

    void activate(const fcitx::InputMethodEntry& entry, fcitx::InputContextEvent& event) override {
        FcitxTypist* typist = event.inputContext()->propertyFor(&typists_);
        typist->setBijoy(entry.uniqueName() == "jolpai-bijoy");
        typist->enterField();
    }

    void deactivate(const fcitx::InputMethodEntry&, fcitx::InputContextEvent& event) override {
        FcitxTypist* typist = event.inputContext()->propertyFor(&typists_);
        // When the field loses the focus, the app or Fcitx5 types the word shown in the text.
        const bool shownInText = event.inputContext()->capabilityFlags().test(CapabilityFlag::Preedit);
        if (event.type() == fcitx::EventType::InputContextSwitchInputMethod || !shownInText) typist->finish();
        else typist->wordTaken();
    }

    void reset(const fcitx::InputMethodEntry&, fcitx::InputContextEvent& event) override {
        event.inputContext()->propertyFor(&typists_)->wordTaken();
    }

private:
    fcitx::Instance* instance_;
    fcitx::FactoryFor<FcitxTypist> typists_;
};

class JolpaiFactory final : public fcitx::AddonFactory {
    fcitx::AddonInstance* create(fcitx::AddonManager* manager) override { return new JolpaiAddon(manager->instance()); }
};

} // namespace

FCITX_ADDON_FACTORY(JolpaiFactory);
