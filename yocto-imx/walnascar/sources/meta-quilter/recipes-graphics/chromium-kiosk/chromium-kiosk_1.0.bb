SUMMARY = "Chromium kiosk session for GDM"
DESCRIPTION = "Launches Chromium in fullscreen kiosk mode using Weston's kiosk shell"
LICENSE = "MIT"
LIC_FILES_CHKSUM = "file://${COMMON_LICENSE_DIR}/MIT;md5=0835ade698e0bcf8506ecda2f7b4f302"

RDEPENDS:${PN} = "weston chromium-ozone-wayland"

SRC_URI = "file://chromium-kiosk.desktop \
           file://chromium-kiosk-start \
           file://weston-kiosk.ini"

S = "${WORKDIR}/sources-unpack"

do_install() {
    # GDM session file
    install -d ${D}${datadir}/wayland-sessions
    install -m 0644 ${S}/chromium-kiosk.desktop ${D}${datadir}/wayland-sessions/

    # Kiosk launcher script
    install -d ${D}${bindir}
    install -m 0755 ${S}/chromium-kiosk-start ${D}${bindir}/

    # Weston kiosk config
    install -d ${D}${sysconfdir}/xdg/weston
    install -m 0644 ${S}/weston-kiosk.ini ${D}${sysconfdir}/xdg/weston/
}

FILES:${PN} = "${datadir}/wayland-sessions ${bindir} ${sysconfdir}/xdg/weston"
