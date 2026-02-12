SUMMARY = "Chromium kiosk session for GDM"
DESCRIPTION = "Provides GDM session options for running Chromium in kiosk/fullscreen mode"
LICENSE = "MIT"
LIC_FILES_CHKSUM = "file://${COMMON_LICENSE_DIR}/MIT;md5=0835ade698e0bcf8506ecda2f7b4f302"

RDEPENDS:${PN} = "chromium-ozone-wayland cage"

SRC_URI = ""

inherit allarch

do_install() {
    install -d ${D}${datadir}/wayland-sessions
    install -d ${D}${bindir}

    # Chromium kiosk launcher script
    cat > ${D}${bindir}/chromium-kiosk << 'EOF'
#!/bin/sh
# Chromium Kiosk Mode Launcher
# Uses cage (wlroots kiosk compositor) to run Chromium fullscreen

URL="${1:-https://www.google.com}"

exec /usr/bin/cage -- /usr/bin/chromium \
    --ozone-platform=wayland \
    --enable-features=UseOzonePlatform \
    --kiosk \
    --no-first-run \
    --disable-translate \
    --disable-infobars \
    --disable-suggestions-service \
    --disable-save-password-bubble \
    --disable-session-crashed-bubble \
    --noerrdialogs \
    "$URL"
EOF
    chmod +x ${D}${bindir}/chromium-kiosk

    # GDM session file - Chromium Kiosk with cage
    cat > ${D}${datadir}/wayland-sessions/chromium-kiosk.desktop << 'EOF'
[Desktop Entry]
Name=Chromium Kiosk
Comment=Fullscreen Chromium browser (cage compositor)
Exec=/usr/bin/chromium-kiosk
Type=Application
DesktopNames=chromium-kiosk
EOF

    # Alternative: Chromium fullscreen on Weston
    cat > ${D}${datadir}/wayland-sessions/chromium-weston.desktop << 'EOF'
[Desktop Entry]
Name=Chromium (Weston)
Comment=Chromium browser on Weston compositor
Exec=/usr/bin/weston -- /usr/bin/chromium --ozone-platform=wayland --start-maximized
Type=Application
DesktopNames=weston
EOF
}

FILES:${PN} = "${bindir}/chromium-kiosk ${datadir}/wayland-sessions"
