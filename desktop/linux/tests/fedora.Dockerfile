FROM fedora:43
RUN dnf install -y -q ibus ibus-gtk3 ibus-panel fcitx5 fcitx5-gtk3 xorg-x11-server-Xvfb xdotool openbox dbus-x11 python3-gobject gtk3 gtk4 ImageMagick google-noto-sans-bengali-fonts dejavu-sans-fonts procps-ng >/dev/null
