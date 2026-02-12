SUMMARY = "Quake 1 SDL2/GLES1 Port"
DESCRIPTION = "Native OpenGL ES 1.1 port of Quake 1 using SDL2. \
No translation layer needed - runs directly on GLES hardware like Vivante GPU."
HOMEPAGE = "https://github.com/angjminer/QuakeSdlGles1"
LICENSE = "GPL-2.0-only"
LIC_FILES_CHKSUM = "file://origsrc/gnu.txt;md5=79c2cc4426b9e6f3b9098f02eb47aac1"

DEPENDS = "libsdl2 virtual/libgles1"

SRC_URI = "git://github.com/angjminer/QuakeSdlGles1.git;protocol=https;branch=master"
SRCREV = "284d86fa8e270c8ac9a32e86d909baf2a4da3293"

S = "${WORKDIR}/git"

inherit cmake pkgconfig

# Use system SDL2 instead of bundled one, link against GLES1
EXTRA_OECMAKE = " \
    -DCMAKE_BUILD_TYPE=Release \
"

# The CMakeLists.txt doesn't properly find GLES1, so we help it
# -fcommon is needed for old C code with global variables in headers
CFLAGS:append = " -DHAVE_OPENGLES -fcommon -Wno-error=implicit-function-declaration"
LDFLAGS:append = " -lGLESv1_CM -lEGL -lm"

# Modify CMakeLists.txt to use system SDL2 instead of bundled version
# The bundled SDL2 has x86-specific flags (-mfpmath=387) that fail on ARM
do_configure:prepend() {
    # Comment out bundled SDL2 in extlib/CMakeLists.txt
    sed -i 's/^add_subdirectory (SDL2)/#add_subdirectory (SDL2)/' ${S}/extlib/CMakeLists.txt

    # Add pkg-config SDL2 lookup after project() line
    sed -i '/^project(QSdlGles)/a# Use system SDL2 via pkg-config\ninclude(FindPkgConfig)\npkg_check_modules(SDL2 REQUIRED sdl2)' ${S}/CMakeLists.txt

    # Replace bundled SDL2 include path with pkg-config variable
    sed -i 's|"extlib/SDL2/include/"|\${SDL2_INCLUDE_DIRS}|' ${S}/CMakeLists.txt

    # Replace SDL2 library target with pkg-config libraries
    # Also add GLESv1_CM, EGL, and m which are needed for GLES rendering
    sed -i 's/	SDL2$/	\${SDL2_LIBRARIES}\n\tGLESv1_CM\n\tEGL\n\tm/' ${S}/CMakeLists.txt
}

do_install() {
    install -d ${D}${bindir}
    install -d ${D}${datadir}/games/quake/id1

    # Install the binary
    install -m 0755 ${B}/QSdlGles ${D}${bindir}/quakegles

    # Create wrapper script for Wayland
    cat > ${D}${bindir}/quake << 'EOF'
#!/bin/sh
# Quake GLES1 wrapper for Wayland
export SDL_VIDEODRIVER=wayland
cd /usr/share/games/quake
exec /usr/bin/quakegles "$@"
EOF
    chmod +x ${D}${bindir}/quake
}

FILES:${PN} = "${bindir} ${datadir}/games/quake"

RDEPENDS:${PN} = "libsdl2"

# Debug - keep work directory
RM_WORK_EXCLUDE += "${PN}"

# Game data (pak0.pak, pak1.pak) must be provided separately
# Shareware pak0.pak available from id Software
# Place in /usr/share/games/quake/id1/
