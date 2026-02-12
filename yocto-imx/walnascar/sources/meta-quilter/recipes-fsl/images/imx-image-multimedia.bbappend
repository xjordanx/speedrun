# Remove tensorflow-dependent audio packages (ML layer not included)
IMAGE_INSTALL:remove = "packagegroup-fsl-tools-audio xterm"

# Create speedrun user account
inherit extrausers
EXTRA_USERS_PARAMS = "useradd -m -s /bin/bash -G video,audio,input,render -p '\$6\$4jmDOfNT27czQp9A\$BO2aTA/xoFDrWe0BRv1f28uXP69z93tKQhGfBBPbjQTASCRUBjCQjDI6ydramWYHTkkv7iBqidDd8ElKJP2dl.' speedrun;"

# Use GDM instead of Weston as the default display manager
SYSTEMD_DEFAULT_TARGET = "graphical.target"

disable_weston_enable_gdm() {
    # Disable weston service - remove enable symlinks
    rm -f ${IMAGE_ROOTFS}${sysconfdir}/systemd/system/graphical.target.wants/weston.service
    rm -f ${IMAGE_ROOTFS}${sysconfdir}/systemd/system/graphical.target.wants/weston@*.service
    rm -f ${IMAGE_ROOTFS}${sysconfdir}/systemd/system/multi-user.target.wants/weston*.service
    rm -f ${IMAGE_ROOTFS}${sysconfdir}/systemd/system/sockets.target.wants/weston.socket
    rm -f ${IMAGE_ROOTFS}${systemd_system_unitdir}/graphical.target.wants/weston*.service
    rm -f ${IMAGE_ROOTFS}${systemd_system_unitdir}/multi-user.target.wants/weston*.service

    # Mask weston so it can't be started
    ln -sf /dev/null ${IMAGE_ROOTFS}${sysconfdir}/systemd/system/weston.service
    ln -sf /dev/null ${IMAGE_ROOTFS}${sysconfdir}/systemd/system/weston@.service
    ln -sf /dev/null ${IMAGE_ROOTFS}${sysconfdir}/systemd/system/weston.socket

    # Enable GDM
    install -d ${IMAGE_ROOTFS}${sysconfdir}/systemd/system/graphical.target.wants
    ln -sf ${systemd_system_unitdir}/gdm.service ${IMAGE_ROOTFS}${sysconfdir}/systemd/system/graphical.target.wants/gdm.service
}

set_hostname() {
    echo "speedrun" > ${IMAGE_ROOTFS}${sysconfdir}/hostname
}

ROOTFS_POSTPROCESS_COMMAND:append = " disable_weston_enable_gdm; set_hostname;"
