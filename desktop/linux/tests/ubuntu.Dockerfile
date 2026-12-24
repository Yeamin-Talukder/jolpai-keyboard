FROM ubuntu:24.04
ENV DEBIAN_FRONTEND=noninteractive
RUN apt-get update -qq && apt-get install -y -qq ibus ibus-gtk3 ibus-gtk4 fcitx5 fcitx5-frontend-gtk3 fcitx5-frontend-gtk4 xvfb xdotool openbox dbus-x11 python3-gi gir1.2-gtk-3.0 gir1.2-ibus-1.0 imagemagick fonts-noto-core libgtk-4-1 dconf-gsettings-backend gsettings-desktop-schemas x11-utils >/dev/null
