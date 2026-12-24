#!/usr/bin/env python3
"""Types in ordinary text boxes with Jolpai, through a running IBus or Fcitx5, and checks what arrives.

Run by tests/run.sh: python3 typing_test.py ibus|fcitx5 [folder for pictures]
"""
import os
import subprocess
import sys
import time
import unicodedata

import gi

gi.require_version("Gtk", "3.0")
from gi.repository import Gtk  # noqa: E402

FRAMEWORK, PICTURES = sys.argv[1], sys.argv[2] if len(sys.argv) > 2 else None
KEYS = {" ": "space", "<": "BackSpace", "!": "Escape", ">": "Down", "{": "Left", "~": "Return", ",": "comma", ".": "period", "/": "slash"}
SETTINGS = os.path.expanduser("~/.config/jolpai/settings.conf")
LEARNED = os.path.expanduser("~/.local/share/jolpai/learned.tsv")
failed = 0


def pump(seconds):
    end = time.monotonic() + seconds
    while time.monotonic() < end:
        while Gtk.events_pending():
            Gtk.main_iteration_do(False)
        time.sleep(0.003)


def run(*command):
    """Runs a program while the text boxes stay alive: input methods talk to them meanwhile."""
    p = subprocess.Popen(command, stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True)
    while p.poll() is None:
        pump(0.01)
    return p.stdout.read().strip()


def keys(text):
    """Letters and digits as they are; see KEYS for the rest. Held-down Shift for capitals, by xdotool."""
    run("xdotool", "key", "--delay", "35", *[KEYS.get(c, c) for c in text])
    pump(0.25)


def choose(name):
    if FRAMEWORK == "ibus":
        run("ibus", "engine", name)
    else:
        run("fcitx5-remote", "-s", name)
        pump(0.2)
        if run("fcitx5-remote", "-n") != name:
            run("fcitx5-remote", "-o")
            run("fcitx5-remote", "-s", name)
    pump(0.4)
    now = run("ibus", "engine") if FRAMEWORK == "ibus" else run("fcitx5-remote", "-n")
    if now != name:
        print(f"FAIL  {FRAMEWORK} did not switch to {name}: {now}")
        sys.exit(2)


def check(what, got, want):
    global failed
    ok = unicodedata.normalize("NFD", got) == unicodedata.normalize("NFD", want)
    failed += not ok
    print(f"{'ok  ' if ok else 'FAIL'}  {what}: \"{got}\"" + ("" if ok else f', expected "{want}"'), flush=True)


def text(box):
    if isinstance(box, Gtk.Entry):
        return box.get_text()
    b = box.get_buffer()
    return b.get_text(b.get_start_iter(), b.get_end_iter(), False)


def clear(box):
    (box if isinstance(box, Gtk.Entry) else box.get_buffer()).set_text("")


def expect(what, box, typed, want):
    clear(box)
    box.grab_focus()
    pump(0.12)
    keys(typed)
    check(f"{what} ({typed})", text(box), want)


def picture(name):
    if PICTURES:
        run("import", "-window", "root", f"{PICTURES}/{FRAMEWORK}-{name}.png")


def click(box):
    _, x, y = window.get_window().get_origin()
    a = box.get_allocation() # its place in the window
    x, y = x + a.x, y + a.y
    run("xdotool", "mousemove", str(x + a.width - 20), str(y + 12), "click", "1")
    pump(0.3)


def setting(**values):
    os.makedirs(os.path.dirname(SETTINGS), exist_ok=True)
    with open(SETTINGS, "w") as f:
        f.writelines(f"{k.replace('_', '-')}={v}\n" for k, v in values.items())


window = Gtk.Window(title="Jolpai typing test")
window.set_default_size(620, 420)
column = Gtk.Box(orientation=Gtk.Orientation.VERTICAL, spacing=14, margin=20)
entry, other, view, password = Gtk.Entry(), Gtk.Entry(), Gtk.TextView(), Gtk.Entry(visibility=False)
password.set_input_purpose(Gtk.InputPurpose.PASSWORD)
view.set_size_request(-1, 70)
for w in (entry, other, view, password):
    column.add(w)
window.add(column)
window.show_all()
window.present()
pump(1.5)
entry.grab_focus()
pump(0.3)

choose("jolpai-avro")
# Until the dictionary is loaded typing goes by the rules alone; the model's load takes a moment.
pump(4)

for name, box in (("entry", entry), ("text view", view)):
    print(f"-- Avro, {name}")
    expect("sentence", box, "ami banglay gan gai ", "আমি বাংলায় গান গাই ")
    expect("backspace in a word", box, "amii< ", "আমি ")
    expect("backspace to nothing", box, "am<<", "")
    expect("Esc keeps the letters", box, "Dhaka!", "Dhaka")
    expect("an arrow finishes the word", box, "ami{", "আমি")
    expect("a number key picks from the list", box, "ami1", "আমি")
    expect("numbers are typed", box, "123 ", "১২৩ ")
    expect("Enter types the word only", box, "ami~", "আমি")

print("-- the end of a word")
clear(entry), clear(other)
entry.grab_focus()
pump(0.15)
keys("ami")
click(other)
check("a click elsewhere types the word once", text(entry), "আমি")
check("and not in the other box", text(other), "")
clear(entry)
entry.grab_focus()
pump(0.15)
keys("ami")
run("xdotool", "key", "ctrl+a")
pump(0.2)
check("Ctrl+A finishes the word", text(entry), "আমি")
check("and still selects", str(entry.get_selection_bounds()), "(0, 3)")
clear(entry)
keys("ami")
choose("jolpai-bijoy")
check("switching the keyboard types the word", text(entry), "আমি")
choose("jolpai-avro")

print("-- the list")
clear(entry)
entry.grab_focus()
pump(0.15)
keys("ami kotha")
picture("avro")
first = entry.get_text()
keys(">")
picture("avro-second")
keys(" ")
second = entry.get_text()
print(f"      down arrow: \"{second}\"")
check("the down arrow picks another choice", str(second not in ("", first, "আমি কথা ")), "True")

print("-- passwords")
expect("password", password, "ami1", "ami1")

print("-- settings")
setting(show_choices=0)
clear(entry)
entry.grab_focus()
pump(0.15)
keys("ami")
picture("no-list")
keys(" ")
check("no list: the best word is typed", entry.get_text(), "আমি ")
check("words are learned", str(os.path.exists(LEARNED) and "আমি" in open(LEARNED, encoding="utf-8").read()), "True")
size = os.path.getsize(LEARNED)
setting(learning=0)
expect("learning off", entry, "ami ", "আমি ")
check("nothing is learned", str(os.path.getsize(LEARNED) - size), "0")
setting(forgotten=1)
expect("after forgetting", entry, "ami ", "আমি ")
check("the running keyboard forgets", str("\nC\n" in open(LEARNED, encoding="utf-8").read()), "True")

choose("jolpai-bijoy")
for name, box in (("entry", entry), ("text view", view)):
    print(f"-- Bijoy-style, {name}")
    expect("vowel signs and reph", box, "djgN jmDA ", "ক্ষি কর্মী ")
    expect("o-kar", box, "cjf ", "কো ")
    expect("backspace in a word", box, "jf< ", "ক ")
    expect("comma ends the word", box, "jf,", "কা,")
    expect("Enter after a word", box, "jf~", "কা" + ("\n" if box is view else ""))
run("xdotool", "key", "Caps_Lock")
expect("Caps Lock is ignored", entry, "jf ", "কা ")
run("xdotool", "key", "Caps_Lock")
clear(entry)
entry.grab_focus()
keys("jf")
run("xdotool", "key", "Left", "Right")
keys("jmA ")
print(f"      a word joined to one before it: \"{entry.get_text()}\"")
clear(entry)
entry.grab_focus()
keys("djgN")
picture("bijoy")

print(f"{failed} FAILED" if failed else "all passed")
sys.exit(1 if failed else 0)
