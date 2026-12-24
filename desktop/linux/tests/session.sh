#!/bin/bash
# Inside a test computer with Jolpai installed: a small desktop with IBus or Fcitx5, and the typing test.
#   session.sh ibus|fcitx5 [folder for pictures]
set -uo pipefail
HERE="$(cd "$(dirname "$0")" && pwd)"
FRAMEWORK="$1" PICTURES="${2:-}"
if [[ -z "${JOLPAI_SESSION:-}" ]]; then
    export JOLPAI_SESSION=1 XDG_RUNTIME_DIR="$(mktemp -d)" HOME="$(mktemp -d)" LANG=C.UTF-8 NO_AT_BRIDGE=1
    exec timeout 170 dbus-run-session -- xvfb-run -a -s "-screen 0 1100x760x24" "$0" "$@"
fi
openbox > /dev/null 2>&1 &
if [[ "$FRAMEWORK" == ibus ]]; then
    export GTK_IM_MODULE=ibus XMODIFIERS=@im=ibus
    ibus-daemon --xim --panel=default > /tmp/ibus.log 2>&1 &
    for _ in $(seq 40); do ibus list-engine 2> /dev/null | grep -q jolpai && break; sleep 0.25; done
    ibus list-engine 2> /dev/null | grep jolpai || { echo "FAIL  IBus doesn't list Jolpai"; cat /tmp/ibus.log; exit 2; }
else
    export GTK_IM_MODULE=fcitx XMODIFIERS=@im=fcitx
    mkdir -p "$HOME/.config/fcitx5" # one keyboard for every text box, as the test switches it once
    printf '[Behavior]\nShareInputState=All\n' > "$HOME/.config/fcitx5/config"
    fcitx5 --disable=wayland > /tmp/fcitx5.log 2>&1 &
    sleep 2 # asking whether it runs would start another one
fi
jolpai --turn-on avro && jolpai --turn-on bijoy || { echo "FAIL  the keyboards could not be turned on"; exit 2; }
sleep 1
python3 "$HERE/typing_test.py" "$FRAMEWORK" ${PICTURES:+"$PICTURES"}
RESULT=$?
if [[ -n "$PICTURES" && "$FRAMEWORK" == ibus ]]; then # the Jolpai window
    for PAGE in welcome keyboards avro bijoy about; do
        GTK_A11Y=none jolpai --page "$PAGE" > "/tmp/window-$PAGE.log" 2>&1 & WINDOW=$!
        sleep 3
        import -window root "$PICTURES/window-$PAGE.png"
        # Still open, or handed over to the window that is: anything else is a crash
        if ! kill -0 "$WINDOW" 2> /dev/null && ! wait "$WINDOW"; then
            echo "FAIL  the Jolpai window stopped on the page $PAGE"; cat "/tmp/window-$PAGE.log"; RESULT=1
        fi
    done
    [[ $RESULT -eq 0 ]] && echo "ok    the Jolpai window opens"
fi
if [[ $RESULT -ne 0 ]]; then tail -30 "/tmp/$FRAMEWORK.log"; fi
exit $RESULT
