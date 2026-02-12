SUMMARY = "Mozilla Firefox browser (pre-built ARM64 binary)"
HOMEPAGE = "https://www.mozilla.org/firefox/"
LICENSE = "MPL-2.0"
LIC_FILES_CHKSUM = "file://${COMMON_LICENSE_DIR}/MPL-2.0;md5=815ca599c9df247a0c7f619bab123dad"

# Pre-built binary — skip all compilation
INHIBIT_PACKAGE_STRIP = "1"
INHIBIT_SYSROOT_STRIP = "1"
INHIBIT_PACKAGE_DEBUG_SPLIT = "1"
INSANE_SKIP:${PN} = "already-stripped file-rdeps ldflags dev-so textrel"

# The Firefox binary tarball is already extracted at this path.
# Copy it in as a local file source.
FIREFOX_DIR = "/mnt/mac/brandin/firefox"

inherit mime-xdg

do_configure[noexec] = "1"
do_compile[noexec] = "1"

do_install() {
    # Install Firefox to /opt/firefox
    install -d ${D}/opt/firefox
    cp -r --no-preserve=ownership ${FIREFOX_DIR}/* ${D}/opt/firefox/
    chown -R root:root ${D}/opt/firefox
    chmod 755 ${D}/opt/firefox/firefox
    chmod 755 ${D}/opt/firefox/firefox-bin

    # Symlink into PATH
    install -d ${D}${bindir}
    ln -sf /opt/firefox/firefox ${D}${bindir}/firefox

    # Desktop file for GNOME
    install -d ${D}${datadir}/applications
    cat > ${D}${datadir}/applications/firefox.desktop << 'EOF'
[Desktop Entry]
Name=Firefox
Comment=Web Browser
Exec=firefox %u
Icon=firefox
Terminal=false
Type=Application
MimeType=text/html;text/xml;application/xhtml+xml;application/vnd.mozilla.xul+xml;text/mml;x-scheme-handler/http;x-scheme-handler/https;
Categories=Network;WebBrowser;
StartupNotify=true
StartupWMClass=firefox
EOF

    # Install icon
    install -d ${D}${datadir}/icons/hicolor/128x128/apps
    install -m 0644 ${FIREFOX_DIR}/browser/chrome/icons/default/default128.png \
        ${D}${datadir}/icons/hicolor/128x128/apps/firefox.png
}

FILES:${PN} = "/opt/firefox ${bindir}/firefox ${datadir}/applications ${datadir}/icons"

# Firefox bundles its own libs but needs some system libraries at runtime
RDEPENDS:${PN} = "gtk+3 pango atk at-spi2-atk dbus-lib libxkbcommon"
