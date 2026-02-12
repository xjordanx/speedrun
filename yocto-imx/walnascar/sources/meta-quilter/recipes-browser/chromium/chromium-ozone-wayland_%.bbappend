# Quilter customizations for Chromium
# V4L2 HW encode patches for Hantro H1 on i.MX8MM

FILESEXTRAPATHS:prepend := "${THISDIR}/files:"

# V4L2 MMAP encode support + stride fix (core HW encode functionality)
SRC_URI += "file://chromium-v4l2-hw-encode-129.patch"

# Codec filter debug flags (--webrtc-disable-vp8, --webrtc-disable-h264, etc.)
SRC_URI += "file://chromium-v4l2-hw-encode-codec-filter-129.patch"

# Fix chrome://gpu crash on GLES 2.0 drivers (Vivante GC NanoUltra)
# NULL glGetStringi function pointer causes SIGSEGV during extension enumeration
SRC_URI += "file://chromium-gles2-glgetstringi-null-check-129.patch"
