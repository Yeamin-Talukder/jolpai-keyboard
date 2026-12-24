#include "Keyboards.h"

#include <gio/gio.h>

#include <algorithm>
#include <utility>
#include <vector>

namespace {

using keyboards::System;
using Pairs = std::vector<std::pair<std::string, std::string>>;

const char* id(keyboards::Which which) { return which == keyboards::Avro ? "jolpai-avro" : "jolpai-bijoy"; }

GDBusConnection* sessionBus() {
    static GDBusConnection* bus = g_bus_get_sync(G_BUS_TYPE_SESSION, nullptr, nullptr);
    return bus;
}

GVariant* call(const char* name, const char* path, const char* interface, const char* method, GVariant* arguments, const char* reply) {
    if (!sessionBus()) {
        if (arguments) g_variant_unref(g_variant_ref_sink(arguments));
        return nullptr;
    }
    return g_dbus_connection_call_sync(sessionBus(), name, path, interface, method, arguments, reply ? G_VARIANT_TYPE(reply) : nullptr,
                                       G_DBUS_CALL_FLAGS_NO_AUTO_START, 3000, nullptr, nullptr);
}

GVariant* fcitx(const char* method, GVariant* arguments, const char* reply) {
    return call("org.fcitx.Fcitx5", "/controller", "org.fcitx.Fcitx.Controller1", method, arguments, reply);
}

bool fcitxRuns() {
    GVariant* r = call("org.freedesktop.DBus", "/org/freedesktop/DBus", "org.freedesktop.DBus", "NameHasOwner",
                       g_variant_new("(s)", "org.fcitx.Fcitx5"), "(b)");
    gboolean owned = FALSE;
    if (r) {
        g_variant_get(r, "(b)", &owned);
        g_variant_unref(r);
    }
    return owned;
}

/// The settings [schema], or null when this computer doesn't have it (GSettings would end the program).
GSettings* settings(const char* schema) {
    GSettingsSchemaSource* source = g_settings_schema_source_get_default();
    GSettingsSchema* found = source ? g_settings_schema_source_lookup(source, schema, TRUE) : nullptr;
    if (!found) return nullptr;
    g_settings_schema_unref(found);
    return g_settings_new(schema);
}

const char* sourcesSchema(System system) {
    return system == System::Cinnamon ? "org.cinnamon.desktop.input-sources" : "org.gnome.desktop.input-sources";
}

bool desktopIs(const char* name) {
    const char* desktop = g_getenv("XDG_CURRENT_DESKTOP");
    if (!desktop) return false;
    gchar** parts = g_strsplit(desktop, ":", -1);
    bool found = false;
    for (gchar** p = parts; *p; p++) found = found || g_ascii_strcasecmp(*p, name) == 0;
    g_strfreev(parts);
    return found;
}

Pairs readPairs(GVariant* list) {
    Pairs pairs;
    GVariantIter iterator;
    const gchar *a, *b;
    g_variant_iter_init(&iterator, list);
    while (g_variant_iter_next(&iterator, "(&s&s)", &a, &b)) pairs.emplace_back(a, b);
    return pairs;
}

GVariant* writePairs(const Pairs& pairs) {
    GVariantBuilder builder;
    g_variant_builder_init(&builder, G_VARIANT_TYPE("a(ss)"));
    for (const auto& p : pairs) g_variant_builder_add(&builder, "(ss)", p.first.c_str(), p.second.c_str());
    return g_variant_builder_end(&builder);
}

/// The input methods of Fcitx5's current group.
bool readFcitx(std::string& group, std::string& layout, Pairs& methods) {
    GVariant* r = fcitx("CurrentInputMethodGroup", nullptr, "(s)");
    if (!r) return false;
    const gchar* name = nullptr;
    g_variant_get(r, "(&s)", &name);
    group = name;
    g_variant_unref(r);
    r = fcitx("InputMethodGroupInfo", g_variant_new("(s)", group.c_str()), "(sa(ss))");
    if (!r) return false;
    const gchar* keys = nullptr;
    GVariant* list = nullptr;
    g_variant_get(r, "(&s@a(ss))", &keys, &list);
    layout = keys;
    methods = readPairs(list);
    g_variant_unref(list);
    g_variant_unref(r);
    return true;
}

std::vector<std::string> readStrings(GSettings* from, const char* key) {
    std::vector<std::string> all;
    gchar** list = g_settings_get_strv(from, key);
    for (gchar** s = list; *s; s++) all.emplace_back(*s);
    g_strfreev(list);
    return all;
}

/// Whether the running IBus has read Jolpai's description yet.
bool ibusKnowsJolpai() {
    gchar* out = nullptr;
    const gchar* command[] = {"ibus", "list-engine", "--name-only", nullptr};
    const bool ran = g_spawn_sync(nullptr, const_cast<gchar**>(command), nullptr, G_SPAWN_SEARCH_PATH, nullptr, nullptr, &out, nullptr, nullptr, nullptr);
    const bool known = ran && out && g_strstr_len(out, -1, "jolpai-avro");
    g_free(out);
    return known;
}

void restartIBus() {
    const gchar* command[] = {"ibus", "restart", nullptr};
    g_spawn_sync(nullptr, const_cast<gchar**>(command), nullptr, static_cast<GSpawnFlags>(G_SPAWN_SEARCH_PATH | G_SPAWN_STDERR_TO_DEV_NULL),
                 nullptr, nullptr, nullptr, nullptr, nullptr, nullptr);
}

template <class List, class Item>
void change(List& list, const Item& item, bool on) {
    list.erase(std::remove(list.begin(), list.end(), item), list.end());
    if (on) list.push_back(item);
}

} // namespace

namespace keyboards {

System system() {
    if (fcitxRuns()) return System::Fcitx5;
    for (System s : {System::Gnome, System::Cinnamon}) {
        const bool here = s == System::Gnome ? desktopIs("GNOME") || desktopIs("Unity") : desktopIs("X-Cinnamon");
        GSettings* found = here ? settings(sourcesSchema(s)) : nullptr;
        if (!found) continue;
        g_object_unref(found);
        return s;
    }
    gchar* program = g_find_program_in_path("ibus");
    GSettings* ibus = program ? settings("org.freedesktop.ibus.general") : nullptr;
    g_free(program);
    if (!ibus) return System::None;
    g_object_unref(ibus);
    return System::IBus;
}

bool isOn(Which which) {
    const System s = system();
    if (s == System::None) return false;
    if (s == System::Fcitx5) {
        std::string group, layout;
        Pairs methods;
        return readFcitx(group, layout, methods) &&
            std::any_of(methods.begin(), methods.end(), [&](const auto& m) { return m.first == id(which); });
    }
    GSettings* from = settings(s == System::IBus ? "org.freedesktop.ibus.general" : sourcesSchema(s));
    bool on = false;
    if (s == System::IBus) {
        const auto engines = readStrings(from, "preload-engines");
        on = std::find(engines.begin(), engines.end(), id(which)) != engines.end();
    } else {
        GVariant* list = g_settings_get_value(from, "sources");
        const Pairs sources = readPairs(list);
        on = std::find(sources.begin(), sources.end(), std::make_pair(std::string("ibus"), std::string(id(which)))) != sources.end();
        g_variant_unref(list);
    }
    g_object_unref(from);
    return on;
}

bool setOn(Which which, bool on, std::string& problem) {
    const System s = system();
    if (s == System::None) {
        problem = "Jolpai needs IBus or Fcitx5, the programs Linux uses for typing other languages. Install one from your app store, sign out and back in, and open Jolpai again.";
        return false;
    }
    if (s == System::Fcitx5) {
        problem = "Open Fcitx5 Configuration, and add Jolpai under Bangla there. If it isn't in the list, sign out and back in first.";
        std::string group, layout;
        Pairs methods;
        if (!readFcitx(group, layout, methods)) return false;
        auto known = [] {
            GVariant* r = fcitx("AvailableInputMethods", nullptr, nullptr);
            gchar* all = r ? g_variant_print(r, FALSE) : nullptr;
            const bool found = all && g_strstr_len(all, -1, "'jolpai-avro'");
            g_free(all);
            if (r) g_variant_unref(r);
            return found;
        };
        if (on && !known()) return false; // Fcitx5 started before Jolpai was installed
        methods.erase(std::remove_if(methods.begin(), methods.end(), [&](const auto& m) { return m.first == id(which); }), methods.end());
        if (on) methods.emplace_back(id(which), "");
        GVariant* r = fcitx("SetInputMethodGroupInfo", g_variant_new("(ss@a(ss))", group.c_str(), layout.c_str(), writePairs(methods)), nullptr);
        if (r) g_variant_unref(r);
        return isOn(which) == on;
    }

    problem = "Open your desktop's keyboard settings and add Jolpai under Bangla there. If it isn't in the list, sign out and back in first.";
    if (on && !ibusKnowsJolpai()) restartIBus(); // IBus started before Jolpai was installed
    GSettings* to = settings(s == System::IBus ? "org.freedesktop.ibus.general" : sourcesSchema(s));
    bool saved = false;
    if (s == System::IBus) {
        auto engines = readStrings(to, "preload-engines");
        change(engines, std::string(id(which)), on);
        std::vector<const gchar*> list;
        for (const auto& e : engines) list.push_back(e.c_str());
        list.push_back(nullptr);
        saved = g_settings_set_strv(to, "preload-engines", list.data());
    } else {
        GVariant* list = g_settings_get_value(to, "sources");
        Pairs sources = readPairs(list);
        g_variant_unref(list);
        change(sources, std::make_pair(std::string("ibus"), std::string(id(which))), on);
        saved = g_settings_set_value(to, "sources", writePairs(sources));
    }
    g_settings_sync();
    g_object_unref(to);
    return saved;
}

} // namespace keyboards
