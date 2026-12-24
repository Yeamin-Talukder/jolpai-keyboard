// Jolpai for IBus: the program ibus-daemon starts for the "Jolpai Avro" and "Jolpai Bijoy-style"
// keyboards. One process for the whole desktop session.
#include <ibus.h>

#include <cstring>
#include <memory>
#include <string>

#include "../core/Engine.h"
#include "../core/Typist.h"

namespace {

class IBusTypist final : public jolpai::Typist {
public:
    explicit IBusTypist(IBusEngine* engine) : engine_(engine) {}

    guint capabilities = 0;
    bool secret = false; ///< a password or PIN: keys go straight to the app

protected:
    bool textBefore(std::string& text) override {
        if (!(capabilities & IBUS_CAP_SURROUNDING_TEXT)) return false;
        IBusText* all = nullptr;
        guint cursor = 0, anchor = 0;
        ibus_engine_get_surrounding_text(engine_, &all, &cursor, &anchor);
        if (!all) return false;
        const char* s = ibus_text_get_text(all);
        const glong length = g_utf8_strlen(s, -1);
        const glong end = MIN(static_cast<glong>(MIN(cursor, anchor)), length); // typing replaces a selection
        const gchar *from = g_utf8_offset_to_pointer(s, MAX(0, end - 100)), *to = g_utf8_offset_to_pointer(s, end);
        text.assign(from, static_cast<size_t>(to - from));
        g_object_unref(all);
        return true;
    }

    void remove(int characters) override {
        ibus_engine_delete_surrounding_text(engine_, -characters, static_cast<guint>(characters));
    }

    void commit(const std::string& text) override { ibus_engine_commit_text(engine_, ibus_text_new_from_string(text.c_str())); }

    void show(const jolpai::Word& word) override {
        IBusText* text = ibus_text_new_from_string(word.text.c_str());
        const guint length = ibus_text_get_length(text);
        ibus_text_append_attribute(text, IBUS_ATTR_TYPE_UNDERLINE, word.underline ? IBUS_ATTR_UNDERLINE_SINGLE : IBUS_ATTR_UNDERLINE_NONE,
                                   0, static_cast<gint>(length));
        // COMMIT: a click elsewhere types the word as it is shown, rather than dropping it.
        ibus_engine_update_preedit_text_with_mode(engine_, text, length, TRUE, IBUS_ENGINE_PREEDIT_COMMIT);

        if (word.choices.empty()) {
            ibus_engine_hide_lookup_table(engine_);
            ibus_engine_hide_auxiliary_text(engine_);
            return;
        }
        IBusLookupTable* table = ibus_lookup_table_new(9, static_cast<guint>(word.highlighted), TRUE, FALSE);
        ibus_lookup_table_set_orientation(table, IBUS_ORIENTATION_VERTICAL);
        for (const std::string& choice : word.choices) ibus_lookup_table_append_candidate(table, ibus_text_new_from_string(choice.c_str()));
        ibus_engine_update_lookup_table(engine_, table, TRUE);
        ibus_engine_update_auxiliary_text(engine_, ibus_text_new_from_string(word.typed.c_str()), TRUE);
    }

    void hide() override {
        ibus_engine_update_preedit_text_with_mode(engine_, ibus_text_new_from_static_string(""), 0, FALSE, IBUS_ENGINE_PREEDIT_CLEAR);
        ibus_engine_hide_lookup_table(engine_);
        ibus_engine_hide_auxiliary_text(engine_);
    }

private:
    IBusEngine* engine_;
};

struct JolpaiEngine {
    IBusEngine parent;
    IBusTypist* typist;
    IBusPropList* menu;
};
struct JolpaiEngineClass {
    IBusEngineClass parent;
};

G_DEFINE_TYPE(JolpaiEngine, jolpai_engine, IBUS_TYPE_ENGINE)

JolpaiEngine* self(IBusEngine* engine) { return reinterpret_cast<JolpaiEngine*>(engine); }

void constructed(GObject* object) {
    G_OBJECT_CLASS(jolpai_engine_parent_class)->constructed(object);
    JolpaiEngine* e = reinterpret_cast<JolpaiEngine*>(object);
    const gchar* name = ibus_engine_get_name(&e->parent);
    e->typist->setBijoy(name && std::strcmp(name, "jolpai-bijoy") == 0);
}

void destroy(IBusObject* object) {
    JolpaiEngine* e = reinterpret_cast<JolpaiEngine*>(object);
    delete e->typist;
    e->typist = nullptr;
    g_clear_object(&e->menu);
    IBUS_OBJECT_CLASS(jolpai_engine_parent_class)->destroy(object);
}

gboolean processKey(IBusEngine* engine, guint symbol, guint code, guint state) {
    JolpaiEngine* e = self(engine);
    if (!e->typist || (state & IBUS_RELEASE_MASK) || e->typist->secret) return FALSE;
    jolpai::KeyPress press;
    press.symbol = symbol;
    press.code = code;
    press.shift = state & IBUS_SHIFT_MASK;
    press.capsLock = state & IBUS_LOCK_MASK;
    press.command = state & (IBUS_CONTROL_MASK | IBUS_MOD1_MASK | IBUS_MOD4_MASK | IBUS_SUPER_MASK | IBUS_META_MASK);
    return e->typist->key(press);
}

void enable(IBusEngine* engine) {
    ibus_engine_get_surrounding_text(engine, nullptr, nullptr, nullptr); // tells the app we want its text
}

void focusIn(IBusEngine* engine) {
    JolpaiEngine* e = self(engine);
    if (!e->typist) return;
    e->typist->enterField();
    ibus_engine_register_properties(engine, e->menu);
}

/// IBus has typed the word as it was shown (IBUS_ENGINE_PREEDIT_COMMIT).
void wordTaken(IBusEngine* engine) {
    if (self(engine)->typist) self(engine)->typist->wordTaken();
}

void setCapabilities(IBusEngine* engine, guint capabilities) {
    if (self(engine)->typist) self(engine)->typist->capabilities = capabilities;
}

void setContentType(IBusEngine* engine, guint purpose, guint hints) {
    JolpaiEngine* e = self(engine);
    if (!e->typist) return;
    e->typist->secret = purpose == IBUS_INPUT_PURPOSE_PASSWORD || purpose == IBUS_INPUT_PURPOSE_PIN;
    jolpai::engine::setPrivate(hints & IBUS_INPUT_HINT_PRIVATE);
}

void candidateClicked(IBusEngine* engine, guint index, guint, guint) {
    if (self(engine)->typist) self(engine)->typist->pick(static_cast<int>(index));
}

void propertyActivate(IBusEngine*, const gchar* name, guint) {
    if (std::strcmp(name, "open") == 0) g_spawn_command_line_async("jolpai", nullptr);
}

void jolpai_engine_init(JolpaiEngine* e) {
    e->typist = new IBusTypist(&e->parent);
    e->menu = ibus_prop_list_new();
    g_object_ref_sink(e->menu);
    ibus_prop_list_append(e->menu, ibus_property_new("open", PROP_TYPE_NORMAL, ibus_text_new_from_static_string("Open Jolpai…"), "jolpai",
                                                     nullptr, TRUE, TRUE, PROP_STATE_UNCHECKED, nullptr));
}

void jolpai_engine_class_init(JolpaiEngineClass* type) {
    G_OBJECT_CLASS(type)->constructed = constructed;
    IBUS_OBJECT_CLASS(type)->destroy = destroy;
    IBusEngineClass* engine = IBUS_ENGINE_CLASS(type);
    engine->process_key_event = processKey;
    engine->enable = enable;
    engine->focus_in = focusIn;
    engine->focus_out = wordTaken;
    engine->reset = wordTaken;
    engine->disable = wordTaken;
    engine->set_capabilities = setCapabilities;
    engine->set_content_type = setContentType;
    engine->candidate_clicked = candidateClicked;
    engine->property_activate = propertyActivate;
}

} // namespace

int main(int argc, char** argv) {
    if (argc > 1 && std::strcmp(argv[1], "--version") == 0) {
        g_print("Jolpai for Linux %s (IBus)\n", JOLPAI_VERSION);
        return 0;
    }
    ibus_init();
    IBusBus* bus = ibus_bus_new();
    if (!ibus_bus_is_connected(bus)) {
        g_printerr("Jolpai: IBus isn't running. IBus starts this program itself; choose Jolpai in your input sources.\n");
        return 1;
    }
    if (!jolpai::engine::start()) {
        g_printerr("Jolpai: the Bangla engine could not start.\n");
        return 1;
    }
    jolpai::engine::loadInBackground();
    g_signal_connect(bus, "disconnected", G_CALLBACK(+[](IBusBus*, gpointer) { ibus_quit(); }), nullptr);

    IBusFactory* factory = ibus_factory_new(ibus_bus_get_connection(bus));
    g_object_ref_sink(factory);
    ibus_factory_add_engine(factory, "jolpai-avro", jolpai_engine_get_type());
    ibus_factory_add_engine(factory, "jolpai-bijoy", jolpai_engine_get_type());
    ibus_bus_request_name(bus, "org.freedesktop.IBus.Jolpai", 0);
    ibus_main();

    jolpai::engine::finishLoading();
    g_object_unref(factory);
    g_object_unref(bus);
    return 0;
}
