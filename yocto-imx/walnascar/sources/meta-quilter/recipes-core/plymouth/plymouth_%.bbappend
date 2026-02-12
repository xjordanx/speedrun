# Enable DRM/KMS backend for ARM (only enabled for x86 by default)
# Required for proper display on i.MX8MM with Wayland/KMS
PACKAGECONFIG:append = " drm"

# Disable initrd support (requires dracut which is not available)
PACKAGECONFIG:remove = "initrd"

# Use spinner theme (GNOME default, seamless handoff to GDM)
PLYMOUTH_DEFAULT_THEME ?= "spinner"

# Custom watermark logo for spinner theme
FILESEXTRAPATHS:prepend := "${THISDIR}/files:"
SRC_URI += "file://watermark.png"

# Include systemd drop-in directories for plymouth-quit ordering
FILES:${PN} += " \
    ${systemd_system_unitdir}/plymouth-quit.service.d \
    ${systemd_system_unitdir}/plymouth-quit-wait.service.d \
"

do_install:append() {
    if [ -e ${D}${datadir}/plymouth/plymouthd.defaults ]; then
        sed -i 's/^Theme=.*/Theme=${PLYMOUTH_DEFAULT_THEME}/' \
            ${D}${datadir}/plymouth/plymouthd.defaults
    fi

    # Delay plymouth-quit until the display manager (GDM) is running.
    # Without this, plymouth-quit fires after systemd-user-sessions.service
    # (seconds before GDM renders), leaving a black screen gap.
    install -d ${D}${systemd_system_unitdir}/plymouth-quit.service.d
    printf '[Unit]\nAfter=display-manager.service\n' > \
        ${D}${systemd_system_unitdir}/plymouth-quit.service.d/after-display-manager.conf

    install -d ${D}${systemd_system_unitdir}/plymouth-quit-wait.service.d
    printf '[Unit]\nAfter=display-manager.service\n' > \
        ${D}${systemd_system_unitdir}/plymouth-quit-wait.service.d/after-display-manager.conf

    # Install custom watermark logo into the spinner theme
    install -m 0644 ${UNPACKDIR}/watermark.png \
        ${D}${datadir}/plymouth/themes/spinner/watermark.png
}
