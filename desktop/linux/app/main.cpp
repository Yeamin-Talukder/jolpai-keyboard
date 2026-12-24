// The Jolpai window: turn the keyboards on, change the settings, and look up the keys.
#include <gtk/gtk.h>

#include <cstring>
#include <functional>
#include <string>
#include <vector>

#include "../core/Engine.h"
#include "Keyboards.h"

namespace {

using keyboards::System;

constexpr char kStyle[] = R"(
.jolpai-side { background: alpha(currentColor, .05); }
.jolpai-side list { background: none; }
.jolpai-side row { border-radius: 8px; margin: 2px 10px; padding: 8px 12px; }
.jolpai-side row:selected { background: alpha(#a3b84a, .38); color: inherit; }
.jolpai-page { padding: 26px 30px; }
.jolpai-title { font-size: 25px; font-weight: 700; }
.jolpai-hero { background: #5f7826; color: white; border-radius: 16px; padding: 18px 24px; }
.jolpai-card { border: 1px solid alpha(currentColor, .13); border-radius: 13px; padding: 14px 18px; background: alpha(currentColor, .03); }
.jolpai-name { font-weight: 600; font-size: 15px; }
.jolpai-faint { opacity: .72; }
.jolpai-badge { background: #6e8a2c; color: white; border-radius: 11px; min-width: 42px; min-height: 42px; font-size: 21px; font-weight: 600; }
.jolpai-badge.bijoy { background: #3f521a; }
.jolpai-heading { font-size: 12px; font-weight: 700; opacity: .72; letter-spacing: .5px; }
.jolpai-tile { border: 1px solid alpha(currentColor, .13); border-radius: 8px; padding: 3px 0; min-width: 48px; }
.jolpai-bangla { font-size: 18px; }
.jolpai-roman { font-family: monospace; font-size: 12px; opacity: .72; }
.jolpai-key { border: 1px solid alpha(currentColor, .13); border-radius: 7px; min-width: 42px; min-height: 64px; }
button.jolpai-go { background: #5f7826; color: white; border-radius: 99px; padding: 6px 20px; }
.jolpai-try { font-size: 19px; padding: 8px; border-radius: 8px; border: 1px solid alpha(currentColor, .2); }
)";

const struct { const char *name, *title; } kPages[] = {
    {"welcome", "Welcome"}, {"keyboards", "Keyboards"}, {"avro", "Avro guide"}, {"bijoy", "Bijoy-style layout"}, {"about", "About"},
};

struct Window {
    GtkWidget* window = nullptr;
    GtkWidget* list = nullptr;
    GtkWidget* pages = nullptr;
    GtkWidget* statusTitle = nullptr;
    GtkWidget* statusText = nullptr;
    GtkWidget* turnOn = nullptr;
    GtkWidget* switches[2] = {nullptr, nullptr};
    bool showing = false; ///< the switches are being set to what is on, not clicked
} w;

// ---------------------------------------------------------------- Small pieces

GtkWidget* box(GtkOrientation direction, int gap) { return gtk_box_new(direction, gap); }

GtkWidget* add(GtkWidget* parent, GtkWidget* child) {
    gtk_box_append(GTK_BOX(parent), child);
    return child;
}

GtkWidget* label(const std::string& text, const char* style = nullptr, bool wrap = true) {
    GtkWidget* l = gtk_label_new(text.c_str());
    gtk_label_set_xalign(GTK_LABEL(l), 0);
    gtk_label_set_wrap(GTK_LABEL(l), wrap);
    if (style) gtk_widget_add_css_class(l, style);
    return l;
}

GtkWidget* centered(const std::string& text, const char* style) {
    GtkWidget* l = label(text, style, false);
    gtk_label_set_xalign(GTK_LABEL(l), .5f);
    return l;
}

GtkWidget* card(GtkOrientation direction, int gap) {
    GtkWidget* c = box(direction, gap);
    gtk_widget_add_css_class(c, "jolpai-card");
    return c;
}

void run(std::function<void()>* action) { (*action)(); }

GtkWidget* button(const char* text, bool strong, std::function<void()> action) {
    GtkWidget* b = gtk_button_new_with_label(text);
    if (strong) gtk_widget_add_css_class(b, "jolpai-go");
    gtk_widget_set_valign(b, GTK_ALIGN_CENTER);
    gtk_widget_set_halign(b, GTK_ALIGN_START);
    g_signal_connect_data(b, "clicked", G_CALLBACK(+[](GtkButton*, gpointer data) { run(static_cast<std::function<void()>*>(data)); }),
                          new std::function<void()>(std::move(action)),
                          [](gpointer data, GClosure*) { delete static_cast<std::function<void()>*>(data); }, static_cast<GConnectFlags>(0));
    return b;
}

/// A dialog over the window; [confirm] adds that button, which runs [action].
void message(const char* title, const std::string& text, const char* confirm = nullptr, std::function<void()> action = {}) {
    GtkWidget* d = gtk_window_new();
    gtk_window_set_title(GTK_WINDOW(d), title);
    gtk_window_set_transient_for(GTK_WINDOW(d), GTK_WINDOW(w.window));
    gtk_window_set_modal(GTK_WINDOW(d), TRUE);
    gtk_window_set_resizable(GTK_WINDOW(d), FALSE);
    GtkWidget* content = box(GTK_ORIENTATION_VERTICAL, 18);
    gtk_widget_add_css_class(content, "jolpai-page");
    GtkWidget* l = add(content, label(text));
    gtk_label_set_max_width_chars(GTK_LABEL(l), 52);
    GtkWidget* row = add(content, box(GTK_ORIENTATION_HORIZONTAL, 8));
    gtk_widget_set_halign(row, GTK_ALIGN_END);
    GtkWidget* close = add(row, button(confirm ? "Cancel" : "OK", false, [d] { gtk_window_destroy(GTK_WINDOW(d)); }));
    if (confirm) add(row, button(confirm, true, [d, action] {
        action();
        gtk_window_destroy(GTK_WINDOW(d));
    }));
    gtk_window_set_child(GTK_WINDOW(d), content);
    gtk_window_set_focus(GTK_WINDOW(d), close);
    gtk_window_present(GTK_WINDOW(d));
}

GtkWidget* page(const char* title, const char* subtitle) {
    GtkWidget* p = box(GTK_ORIENTATION_VERTICAL, 12);
    gtk_widget_add_css_class(p, "jolpai-page");
    if (title) add(p, label(title, "jolpai-title"));
    if (subtitle) add(p, label(subtitle, "jolpai-faint"));
    return p;
}

// ---------------------------------------------------------------- The keyboards

std::string howToSwitch(System system) {
    switch (system) {
    case System::Fcitx5: return "Press Ctrl + Space, or click the keyboard in the panel, and choose Jolpai.";
    case System::IBus: return "Press Super + Space, or click the keyboard in the panel, and choose Jolpai.";
    default: return "Press Super + Space, or click the language in the top bar or panel, and choose Jolpai.";
    }
}

void refresh() {
    const System system = keyboards::system();
    const bool on[2] = {keyboards::isOn(keyboards::Avro), keyboards::isOn(keyboards::Bijoy)};
    const bool any = on[0] || on[1];
    gtk_label_set_text(GTK_LABEL(w.statusTitle), any ? "Jolpai is ready" : system == System::None ? "One thing is missing" : "Turn on Jolpai");
    gtk_label_set_text(GTK_LABEL(w.statusText),
        any ? howToSwitch(system).c_str()
            : system == System::None ? "Jolpai types through IBus or Fcitx5. Install one from your app store, then sign out and back in."
                                     : "Adds Jolpai Avro and Jolpai Bijoy-style to your keyboards.");
    gtk_widget_set_visible(w.turnOn, !any && system != System::None);
    w.showing = true;
    for (int i = 0; i < 2; i++) {
        gtk_switch_set_active(GTK_SWITCH(w.switches[i]), on[i]);
        gtk_widget_set_sensitive(w.switches[i], system != System::None);
    }
    w.showing = false;
}

void turn(std::vector<keyboards::Which> which, bool on) {
    std::string problem;
    bool done = true;
    for (auto k : which) done = done && keyboards::setOn(k, on, problem);
    refresh();
    if (!done) message("Jolpai", problem);
}

GtkWidget* welcomePage() {
    GtkWidget* p = page(nullptr, nullptr);
    GtkWidget* hero = add(p, box(GTK_ORIENTATION_VERTICAL, 2));
    gtk_widget_add_css_class(hero, "jolpai-hero");
    add(hero, label("স্বাগতম"));
    add(hero, label("Welcome to Jolpai", "jolpai-title"));
    add(hero, label("Bangla in every app on this computer."));

    GtkWidget* status = add(p, card(GTK_ORIENTATION_HORIZONTAL, 12));
    GtkWidget* words = add(status, box(GTK_ORIENTATION_VERTICAL, 3));
    gtk_widget_set_hexpand(words, TRUE);
    w.statusTitle = add(words, label("", "jolpai-name"));
    w.statusText = add(words, label("", "jolpai-faint"));
    w.turnOn = add(status, button("Turn on", true, [] { turn({keyboards::Avro, keyboards::Bijoy}, true); }));

    GtkWidget* tips = add(p, box(GTK_ORIENTATION_HORIZONTAL, 12));
    gtk_box_set_homogeneous(GTK_BOX(tips), TRUE);
    const char* const texts[][2] = {
        {"Pick a keyboard", "Jolpai Avro or Jolpai Bijoy-style, from your keyboard menu."},
        {"Type", "Avro: Bangla in English letters. Bijoy-style: the classic Bijoy keys."},
        {"Choose", "Space types the first choice. ↑ ↓ or a number pick another, Esc keeps English."},
    };
    for (const auto& t : texts) {
        GtkWidget* c = add(tips, card(GTK_ORIENTATION_VERTICAL, 4));
        add(c, label(t[0], "jolpai-name"));
        add(c, label(t[1], "jolpai-faint"));
    }
    add(p, label("Private: everything runs on this computer. Nothing you type is sent anywhere.", "jolpai-faint"));
    add(p, label("Try it here", "jolpai-name"));
    GtkWidget* entry = add(p, gtk_entry_new());
    gtk_widget_add_css_class(entry, "jolpai-try");
    return p;
}

GtkWidget* settingRow(const char* name, const char* detail, bool jolpai::Settings::*which) {
    GtkWidget* row = box(GTK_ORIENTATION_HORIZONTAL, 12);
    GtkWidget* words = add(row, box(GTK_ORIENTATION_VERTICAL, 2));
    gtk_widget_set_hexpand(words, TRUE);
    add(words, label(name));
    add(words, label(detail, "jolpai-faint"));
    GtkWidget* s = add(row, gtk_switch_new());
    gtk_widget_set_valign(s, GTK_ALIGN_CENTER);
    gtk_switch_set_active(GTK_SWITCH(s), jolpai::readSettings().*which);
    gtk_accessible_update_property(GTK_ACCESSIBLE(s), GTK_ACCESSIBLE_PROPERTY_LABEL, name, -1);
    g_signal_connect_data(s, "notify::active", G_CALLBACK(+[](GtkSwitch* s, GParamSpec*, gpointer data) {
        jolpai::Settings now = jolpai::readSettings();
        now.*(*static_cast<bool jolpai::Settings::**>(data)) = gtk_switch_get_active(s);
        if (!jolpai::writeSettings(now)) message("Jolpai", "The setting could not be saved in ~/.config/jolpai.");
    }), new (bool jolpai::Settings::*)(which), [](gpointer data, GClosure*) { delete static_cast<bool jolpai::Settings::**>(data); }, static_cast<GConnectFlags>(0));
    return row;
}

void forget() {
    message("Forget learned words", "Your Avro picks and learned words are removed from this computer. This can't be undone.\n\nForget the words Jolpai learned?", "Forget", [] {
        jolpai::engine::forgetLearned(); // clears the file
        jolpai::Settings now = jolpai::readSettings();
        now.forgotten++; // and tells the running keyboard
        jolpai::writeSettings(now);
    });
}

GtkWidget* keyboardsPage() {
    GtkWidget* p = page("Keyboards", "Keep both keyboards and switch between them, or keep just one.");
    GtkWidget* both = add(p, box(GTK_ORIENTATION_HORIZONTAL, 14));
    gtk_box_set_homogeneous(GTK_BOX(both), TRUE);
    const char* const texts[2][3] = {
        {"অ", "Jolpai Avro", "Type the way it sounds:\nami → আমি"},
        {"ক", "Jolpai Bijoy-style", "The classic Bijoy key\narrangement, in Unicode"},
    };
    for (int i = 0; i < 2; i++) {
        GtkWidget* c = add(both, card(GTK_ORIENTATION_HORIZONTAL, 12));
        GtkWidget* badge = add(c, centered(texts[i][0], "jolpai-badge"));
        if (i) gtk_widget_add_css_class(badge, "bijoy");
        gtk_widget_set_valign(badge, GTK_ALIGN_START);
        GtkWidget* words = add(c, box(GTK_ORIENTATION_VERTICAL, 3));
        gtk_widget_set_hexpand(words, TRUE);
        add(words, label(texts[i][1], "jolpai-name"));
        add(words, label(texts[i][2], "jolpai-faint"));
        w.switches[i] = add(c, gtk_switch_new());
        gtk_widget_set_valign(w.switches[i], GTK_ALIGN_START);
        gtk_accessible_update_property(GTK_ACCESSIBLE(w.switches[i]), GTK_ACCESSIBLE_PROPERTY_LABEL, texts[i][1], -1);
        g_signal_connect(w.switches[i], "notify::active", G_CALLBACK(+[](GtkSwitch* s, GParamSpec*, gpointer which) {
            if (!w.showing) turn({static_cast<keyboards::Which>(GPOINTER_TO_INT(which))}, gtk_switch_get_active(s));
        }), GINT_TO_POINTER(i));
    }
    GtkWidget* c = add(p, card(GTK_ORIENTATION_VERTICAL, 14));
    add(c, settingRow("Rank choices with the Bangla AI model", "The model reads the sentence so far and puts the likeliest word first.", &jolpai::Settings::aiRanking));
    add(c, settingRow("Show the list of choices", "Off: the best word is typed, with no list under it.", &jolpai::Settings::showChoices));
    add(c, settingRow("Learn from my typing", "Words you pick and type come first next time. Kept only on this computer.", &jolpai::Settings::learning));
    add(p, button("Forget learned words…", false, forget));
    return p;
}

// ---------------------------------------------------------------- The guides

void tiles(GtkWidget* p, const char* heading, const std::vector<const char*>& roman) {
    add(p, label(heading, "jolpai-heading"));
    GtkWidget* grid = add(p, gtk_grid_new());
    gtk_grid_set_row_spacing(GTK_GRID(grid), 6);
    gtk_grid_set_column_spacing(GTK_GRID(grid), 6);
    gtk_grid_set_column_homogeneous(GTK_GRID(grid), TRUE);
    for (size_t i = 0; i < roman.size(); i++) {
        GtkWidget* tile = box(GTK_ORIENTATION_VERTICAL, 0);
        gtk_widget_add_css_class(tile, "jolpai-tile");
        add(tile, centered(jolpai::engine::convert(roman[i]), "jolpai-bangla"));
        add(tile, centered(roman[i], "jolpai-roman"));
        gtk_grid_attach(GTK_GRID(grid), tile, static_cast<int>(i % 11), static_cast<int>(i / 11), 1, 1);
    }
}

GtkWidget* avroPage() {
    GtkWidget* p = page("Avro guide", "Type Bangla the way it sounds. Every example is converted by Jolpai's engine.");
    tiles(p, "VOWELS", {"o", "a", "i", "I", "u", "U", "rri", "e", "OI", "O", "OU"});
    tiles(p, "CONSONANTS AND SIGNS", {"k", "kh", "g", "gh", "Ng", "c", "ch", "j", "jh", "NG", "T", "Th", "D", "Dh",
                                      "N", "t", "th", "d", "dh", "n", "p", "ph", "b", "bh", "m", "z", "r", "l", "sh",
                                      "Sh", "s", "h", "R", "Rh", "y", "t``", "ng", ":", "^", "."});
    tiles(p, "CONJUNCTS AND WORDS", {"kk", "kSh", "ndr", "str", "jNG", "rk", "kr", "ky", "ami", "bangla", "shuvo"});
    add(p, label("Capitals matter: t → ত, T → ট; n → ন, N → ণ. A backtick (`) keeps letters apart.", "jolpai-faint"));
    return p;
}

GtkWidget* bijoyPage() {
    GtkWidget* p = page("Bijoy-style layout", "Each key shows what it types, and above it what it types with Shift.");
    const struct { int indent; const char *plain, *shift; } rows[] = {
        {0, "`1234567890-=", "~!@#$%^&*()_+"},
        {24, "qwertyuiop[]\\", "QWERTYUIOP{}|"},
        {34, "asdfghjkl;'", "ASDFGHJKL:\""},
        {54, "zxcvbnm,./", "ZXCVBNM<>?"},
    };
    GtkWidget* chart = add(p, box(GTK_ORIENTATION_VERTICAL, 4));
    gtk_widget_set_vexpand(chart, FALSE); // the keys' own expanding stays inside
    for (const auto& r : rows) {
        GtkWidget* row = add(chart, box(GTK_ORIENTATION_HORIZONTAL, 4));
        gtk_widget_set_margin_start(row, r.indent);
        for (size_t i = 0; r.plain[i]; i++) {
            GtkWidget* key = add(row, box(GTK_ORIENTATION_VERTICAL, 0));
            gtk_widget_add_css_class(key, "jolpai-key");
            add(key, centered(jolpai::engine::bijoyKey(r.shift[i]), "jolpai-faint"));
            add(key, centered(jolpai::engine::bijoyKey(r.plain[i]), "jolpai-bangla"));
            GtkWidget* name = add(key, centered(std::string(1, r.plain[i]), "jolpai-roman"));
            gtk_widget_set_vexpand(name, TRUE);
            gtk_widget_set_valign(name, GTK_ALIGN_END);
        }
    }
    GtkWidget* notes = add(p, gtk_grid_new());
    gtk_grid_set_column_spacing(GTK_GRID(notes), 22);
    gtk_grid_set_row_spacing(GTK_GRID(notes), 4);
    const char* const texts[][3] = {
        {"d j", "কি", "ি ে ৈ come before their letter"},
        {"c j f", "কো", "ে, the letter, then া for ো (ৗ for ৌ)"},
        {"j m A", "কর্ম", "reph after its letter"},
        {"g f", "আ", "g joins letters; before a vowel sign it gives the full vowel"},
    };
    for (int i = 0; i < 4; i++) {
        gtk_grid_attach(GTK_GRID(notes), label(texts[i][0], "jolpai-roman"), 0, i, 1, 1);
        gtk_grid_attach(GTK_GRID(notes), label(texts[i][1], "jolpai-bangla"), 1, i, 1, 1);
        gtk_grid_attach(GTK_GRID(notes), label(texts[i][2], "jolpai-faint"), 2, i, 1, 1);
    }
    return p;
}

void link(const char* address) { gtk_show_uri(GTK_WINDOW(w.window), address, GDK_CURRENT_TIME); }

GtkWidget* aboutPage() {
    GtkWidget* p = page("About", "Free and open source Bangla typing, for Android, Mac, Windows and Linux.");
    GtkWidget* c = add(p, card(GTK_ORIENTATION_VERTICAL, 10));
    add(c, label("Jolpai for Linux " JOLPAI_VERSION, "jolpai-name"));
    add(c, label("Made by Md Yeamin Talukder. Apache License 2.0.", "jolpai-faint"));
    add(c, label("The Avro rules come from the Avro Phonetic project (MPL 2.0). The dictionary, the next-word lists and the Bangla AI "
                 "model are built from open data; their licences and credits are in " JOLPAI_ENGINE_DATA ".", "jolpai-faint"));
    add(c, label("Jolpai has no account, no ads and no analytics, and never connects to the internet.", "jolpai-faint"));
    GtkWidget* row = add(p, box(GTK_ORIENTATION_HORIZONTAL, 10));
    add(row, button("Website", true, [] { link("https://yeamin-talukder.github.io/jolpai-keyboard/"); }));
    add(row, button("Source code", false, [] { link("https://github.com/Yeamin-Talukder/jolpai-keyboard"); }));
    add(row, button("Report a problem", false, [] { link("https://github.com/Yeamin-Talukder/jolpai-keyboard/issues"); }));
    return p;
}

// ---------------------------------------------------------------- The window

void build(GtkApplication* app) {
    GtkCssProvider* css = gtk_css_provider_new();
    gtk_css_provider_load_from_data(css, kStyle, -1);
    gtk_style_context_add_provider_for_display(gdk_display_get_default(), GTK_STYLE_PROVIDER(css), GTK_STYLE_PROVIDER_PRIORITY_APPLICATION);
    g_object_unref(css);

    w.window = gtk_application_window_new(app);
    gtk_window_set_title(GTK_WINDOW(w.window), "Jolpai");
    gtk_window_set_icon_name(GTK_WINDOW(w.window), "jolpai");
    gtk_window_set_default_size(GTK_WINDOW(w.window), 900, 660);

    GtkWidget* all = box(GTK_ORIENTATION_HORIZONTAL, 0);
    GtkWidget* side = add(all, box(GTK_ORIENTATION_VERTICAL, 14));
    gtk_widget_add_css_class(side, "jolpai-side");
    gtk_widget_set_size_request(side, 204, -1);
    GtkWidget* brand = add(side, box(GTK_ORIENTATION_HORIZONTAL, 10));
    gtk_widget_set_margin_top(brand, 20);
    gtk_widget_set_margin_start(brand, 18);
    GtkWidget* logo = add(brand, gtk_image_new_from_icon_name("jolpai"));
    gtk_image_set_pixel_size(GTK_IMAGE(logo), 40);
    GtkWidget* name = add(brand, box(GTK_ORIENTATION_VERTICAL, 0));
    add(name, label("Jolpai", "jolpai-name"));
    add(name, label("জলপাই কিবোর্ড", "jolpai-faint"));

    w.list = add(side, gtk_list_box_new());
    gtk_widget_set_vexpand(w.list, TRUE);
    gtk_widget_remove_css_class(w.list, "view");
    gtk_widget_add_css_class(w.list, "navigation-sidebar");
    w.pages = add(all, gtk_stack_new());
    gtk_widget_set_hexpand(w.pages, TRUE);
    GtkWidget* const contents[] = {welcomePage(), keyboardsPage(), avroPage(), bijoyPage(), aboutPage()};
    for (size_t i = 0; i < G_N_ELEMENTS(kPages); i++) {
        gtk_list_box_append(GTK_LIST_BOX(w.list), label(kPages[i].title));
        GtkWidget* scroll = gtk_scrolled_window_new();
        gtk_scrolled_window_set_policy(GTK_SCROLLED_WINDOW(scroll), GTK_POLICY_AUTOMATIC, GTK_POLICY_AUTOMATIC);
        gtk_scrolled_window_set_child(GTK_SCROLLED_WINDOW(scroll), contents[i]);
        gtk_stack_add_named(GTK_STACK(w.pages), scroll, kPages[i].name);
    }
    g_signal_connect(w.list, "row-selected", G_CALLBACK(+[](GtkListBox*, GtkListBoxRow* row, gpointer) {
        if (row) gtk_stack_set_visible_child_name(GTK_STACK(w.pages), kPages[gtk_list_box_row_get_index(row)].name);
    }), nullptr);
    gtk_window_set_child(GTK_WINDOW(w.window), all);
    // The keyboards can also be changed in the desktop's settings meanwhile.
    g_signal_connect(w.window, "notify::is-active", G_CALLBACK(+[](GtkWindow* window, GParamSpec*, gpointer) {
        if (gtk_window_is_active(window)) refresh();
    }), nullptr);
    refresh();
}

void open(const char* name) {
    for (size_t i = 0; i < G_N_ELEMENTS(kPages); i++) {
        if (std::strcmp(kPages[i].name, name) == 0) {
            gtk_list_box_select_row(GTK_LIST_BOX(w.list), gtk_list_box_get_row_at_index(GTK_LIST_BOX(w.list), static_cast<int>(i)));
        }
    }
}

int commandLine(GApplication* app, GApplicationCommandLine* line, gpointer) {
    if (!w.window) {
        build(GTK_APPLICATION(app));
        g_object_add_weak_pointer(G_OBJECT(w.window), reinterpret_cast<gpointer*>(&w.window));
        open("welcome");
    }
    const char* name = nullptr;
    if (g_variant_dict_lookup(g_application_command_line_get_options_dict(line), "page", "&s", &name)) open(name);
    gtk_window_present(GTK_WINDOW(w.window));
    return 0;
}

} // namespace

int main(int argc, char** argv) {
    if (argc > 1 && std::strcmp(argv[1], "--version") == 0) {
        g_print("Jolpai for Linux %s\n", JOLPAI_VERSION);
        return 0;
    }
    if (argc > 2 && (std::strcmp(argv[1], "--turn-on") == 0 || std::strcmp(argv[1], "--turn-off") == 0)) { // without the window
        std::string problem;
        const auto which = std::strcmp(argv[2], "bijoy") == 0 ? keyboards::Bijoy : keyboards::Avro;
        if (keyboards::setOn(which, std::strcmp(argv[1], "--turn-on") == 0, problem)) return 0;
        g_printerr("%s\n", problem.c_str());
        return 1;
    }
    if (!jolpai::engine::start()) {
        g_printerr("Jolpai: the Bangla engine could not start (%s).\n", JOLPAI_ENGINE_DATA);
        return 1;
    }
    GtkApplication* app = gtk_application_new("com.yeamin.jolpai", G_APPLICATION_HANDLES_COMMAND_LINE);
    g_application_add_main_option(G_APPLICATION(app), "page", 0, G_OPTION_FLAG_NONE, G_OPTION_ARG_STRING,
                                  "Open a page: welcome, keyboards, avro, bijoy or about", "PAGE");
    g_signal_connect(app, "command-line", G_CALLBACK(commandLine), nullptr);
    const int status = g_application_run(G_APPLICATION(app), argc, argv);
    g_object_unref(app);
    return status;
}
