# GNOME Desktop Build for NXP i.MX8M Mini EVK - Walnascar Release

This document describes the Walnascar-based GNOME desktop build for the NXP i.MX8M Mini EVK.

## Overview

**Target Hardware**: imx8mmevk (i.MX8M Mini EVK)
**Distro**: fsl-imx-xwayland
**Yocto Release**: Walnascar (6.12)
**Key Upgrade**: Mutter 48.0 (native triple buffering support)
**BSP**: NXP i.MX BSP for Walnascar

## Why Walnascar?

The Scarthgap build (mutter 46.x) had persistent screen flickering issues due to:
1. Mutter's multi-GPU detection treating i.MX8MM's split architecture incorrectly
2. Lack of native triple buffering (required Ubuntu backport patch)
3. GPU panel preference issues with KMS-only display devices

Walnascar provides:
- **Mutter 48.0**: Native triple buffering merged upstream
- **GLib 2.84**: Required by mutter 48
- **GNOME 48 stack**: Better ARM GPU support
- **Improved GPU handling**: Fixes for KMS-only display devices

## Change Log

### [2026-02-05 ~09:00] Initial Walnascar Build Setup

**Purpose**: Migrate from Scarthgap to Walnascar for better GNOME/mutter support

**Build Configuration**:
- Machine: imx8mmevk
- Distro: fsl-imx-xwayland
- Key packages: GNOME desktop, Chromium, gzdoom, quakesdlgles1

**Layers Added**:
- meta-quilter (custom layer for user modifications)
- meta-doom (GZDoom game engine)
- All standard NXP i.MX layers

**Initial Issues Fixed**:
1. Docker container mount - moved walnascar into yocto-imx directory
2. S = ${WORKDIR} no longer supported in Walnascar - removed from recipes
3. meta-imx-ml broken neutron recipe - removed layer from bblayers.conf
4. pulseaudio missing - commented out NXP's DISTRO_FEATURES:remove in fsl-imx-base.inc
5. tensorflow-lite dependency - created bbappend to remove packagegroup-fsl-tools-audio

### [2026-02-05 ~16:30] Disk Space Issue

**Issue**: Host system (Mac) ran out of disk space due to sstate-cache (35GB) and downloads (48GB) on network mount at /mnt/mac/brandin

**Solution**: User syncing downloads directory to external USB drive to free space

### [2026-02-05 ~16:50] Systemd Patch Failure

**Issue**: `0001-binfmt-Don-t-install-dependency-links-at-install-tim.patch` from poky doesn't apply to systemd 257.6

**Error**:
```
patching file units/meson.build
Hunk #1 FAILED at 156.
Hunk #2 FAILED at 258.
2 out of 2 hunks FAILED
```

**Root Cause**: Walnascar has systemd 257.6 but the binfmt patch was written for older versions. The patch modifies systemd's binfmt handling for cross-compilation - delays creating dependency symlinks until first boot instead of install time.

**Solution**: Created bbappend to remove the incompatible patch:
```bitbake
# meta-quilter/recipes-core/systemd/systemd_%.bbappend
SRC_URI:remove = "file://0001-binfmt-Don-t-install-dependency-links-at-install-tim.patch"
```

**Files Created**:
- `sources/meta-quilter/recipes-core/systemd/systemd_%.bbappend`

**Result**: systemd do_patch now succeeds

### [2026-02-05 ~17:15] Build Resumed Successfully

**Status**: Build progressing after systemd fix
- Task 1859/18212 (~10% complete)
- systemd-1_257.6-r0 do_patch: Succeeded

### [2026-02-05 ~22:30] unicode-ucd License Checksum Mismatch

**Issue**: unicode-ucd recipe failed due to changed license file checksum at unicode.org

**Solution**: Created bbappend with updated checksum:
```bitbake
# meta-quilter/recipes-support/unicode-ucd/unicode-ucd_%.bbappend
SRC_URI[ucd-license.sha256sum] = "e7a93b009565cfce55919a381437ac4db883e9da2126fa28b91d12732bc53d96"
```

**Files Created**:
- `sources/meta-quilter/recipes-support/unicode-ucd/unicode-ucd_%.bbappend`

### [2026-02-05 ~22:45] libcanberra X11 Header Failure

**Issue**: libcanberra failed looking for gdk/gdkx.h (X11 header) because NXP removed x11 from GTK3

**Root Cause**: NXP's meta-imx-bsp removes x11 from GTK3 PACKAGECONFIG for imxgpu machines, so libcanberra's gtk/gtk3 modules couldn't find X11 headers.

**Solution**: Created bbappend to disable GTK modules:
```bitbake
# meta-quilter/recipes-support/libcanberra/libcanberra_%.bbappend
PACKAGECONFIG:remove = "gtk gtk3"
```

**Files Created**:
- `sources/meta-quilter/recipes-support/libcanberra/libcanberra_%.bbappend`

### [2026-02-06 ~00:30] Re-enable libcanberra GTK3 Module

**Issue**: After patching NXP source to re-enable x11 in GTK3, gnome-settings-daemon now finds gtk+-x11-3.0 but fails on libcanberra-gtk3 (which our bbappend had disabled).

**Root Cause**: The original libcanberra bbappend removed both gtk and gtk3 because GTK3 lacked x11. Now that GTK3 has x11 re-enabled via the NXP source patch, libcanberra's GTK3 module can build — and gnome-settings-daemon requires it.

**Solution**: Updated bbappend to only remove gtk (GTK2), keeping gtk3 enabled:
```bitbake
# meta-quilter/recipes-support/libcanberra/libcanberra_%.bbappend
PACKAGECONFIG:remove = "gtk"
```

**Files Modified**:
- `sources/meta-quilter/recipes-support/libcanberra/libcanberra_%.bbappend`

### [2026-02-06 ~03:00] libdisplay-info Version Too Old for Mutter 48

**Issue**: mutter 48.0 requires `libdisplay-info >= 0.2` but NXP's meta-imx-bsp pins it to 0.1.1

**Error**:
```
Dependency lookup for libdisplay-info with method 'pkgconfig' failed: Invalid version, need 'libdisplay-info' ['>= 0.2'] found '0.1.1'.
```

**Root Cause**: NXP's `meta-imx-bsp/recipes-extended/libdisplay-info/libdisplay-info_git.bb` pins PV=0.1.1 with a specific SRCREV. The `_git.bb` recipe takes priority over poky's `_0.2.0.bb`. Mutter 48 needs >= 0.2.

**Solution**: Created bbappend to bump version and SRCREV to match poky's 0.2.0:
```bitbake
# meta-quilter/recipes-extended/libdisplay-info/libdisplay-info_git.bbappend
PV = "0.2.0"
SRCREV = "66b802d05b374cd8f388dc6ad1e7ae4f08cb3300"
```

**Files Created**:
- `sources/meta-quilter/recipes-extended/libdisplay-info/libdisplay-info_git.bbappend`

### [2026-02-05 ~23:35] xserver-xorg Patch Failure

**Issue**: `0001-glamor-Fix-fbo-pixmap-format-with-GL_BGRA_EXT.patch` from meta-imx-bsp fails to apply

**Error**:
```
patching file glamor/glamor.c
Hunk #1 FAILED at 574.
1 out of 1 hunk FAILED
```

**Root Cause**: The NXP patch that added GL_BGRA_EXT support for GLES is **now obsolete** - the fix has been integrated upstream in xserver 21.1.18. Lines 587-592 of glamor.c already use GL_BGRA for the GLES path.

**Solution**: Created bbappend to remove the obsolete patch:
```bitbake
# meta-quilter/recipes-graphics/xorg-xserver/xserver-xorg_%.bbappend
SRC_URI:remove:imxgpu = "file://0001-glamor-Fix-fbo-pixmap-format-with-GL_BGRA_EXT.patch"
```

**Files Created**:
- `sources/meta-quilter/recipes-graphics/xorg-xserver/xserver-xorg_%.bbappend`

### [2026-02-06 ~05:00] Mutter 48 eglmesaext.h Fix

**Issue**: Mutter 48 unconditionally includes `<EGL/eglmesaext.h>` which is a Mesa-specific header not provided by Vivante EGL.

**Solution**: Created bbappend that injects a stub header into the sysroot:
```bitbake
# meta-quilter/recipes-gnome/mutter/mutter_%.bbappend
do_configure:prepend() {
    if [ ! -f ${RECIPE_SYSROOT}/usr/include/EGL/eglmesaext.h ]; then
        cat > ${RECIPE_SYSROOT}/usr/include/EGL/eglmesaext.h << 'EOFSTUB'
/* Stub eglmesaext.h for non-Mesa EGL implementations (e.g. Vivante) */
#ifndef __eglmesaext_h_
#define __eglmesaext_h_
#endif
EOFSTUB
    fi
}
```

**Result**: do_configure and do_compile both succeeded.

**Files Created**:
- `sources/meta-quilter/recipes-gnome/mutter/mutter_%.bbappend`

### [2026-02-06 ~08:00] gnome-session Vivante EGL Type Mismatch

**Issue**: gnome-session-check-accelerated-gles-helper.c passes X11 types to EGL functions, but Vivante EGL uses different native types than Mesa (e.g., `EGLNativeDisplayType` is `struct wl_display*` not `void*`).

**Error**:
```
incompatible pointer types passing 'Display *' to parameter of type 'EGLNativeDisplayType' (aka 'struct wl_display *')
```

**Solution**: Created bbappend to relax type checking:
```bitbake
# meta-quilter/recipes-gnome/gnome-session/gnome-session_%.bbappend
CFLAGS:append = " -Wno-error=incompatible-pointer-types -Wno-error=int-conversion"
```

**Files Created**:
- `sources/meta-quilter/recipes-gnome/gnome-session/gnome-session_%.bbappend`

### [2026-02-06 ~09:00] quakesdlgles1 GCC 14 Implicit Function Declaration

**Issue**: GCC 14 makes `-Wimplicit-function-declaration` an error by default. `SV_RecursiveHullCheck` is defined in `world.c` but called from `chase.c` with no prototype in any header — classic 90s C code.

**Solution**: Added `-Wno-error=implicit-function-declaration` to CFLAGS in `quakesdlgles1_git.bb`.

**Files Modified**:
- `sources/meta-quilter/recipes-games/quakesdlgles1/quakesdlgles1_git.bb`

### [2026-02-06 ~10:00] gnome-tweaks and gzdoom buildpaths QA Failures

**Issue**: Python bytecode (.pyc) files in gnome-tweaks and generated C source debug info in gzdoom embed TMPDIR paths, triggering buildpaths QA errors.

**Solution**: Created bbappends to skip buildpaths QA:
```bitbake
# gnome-tweaks_%.bbappend
INSANE_SKIP:${PN} += "buildpaths"

# gzdoom_%.bbappend
INSANE_SKIP:${PN}-src += "buildpaths"
```

**Files Created**:
- `sources/meta-quilter/recipes-gnome/gnome-tweaks/gnome-tweaks_%.bbappend`
- `sources/meta-quilter/recipes-games/zdoom/gzdoom_%.bbappend`

### [2026-02-07 ~10:00] gstreamer1.0-rtsp-server Fetch/Configure Failures

**Issue**: freedesktop.org download server unreachable/timing out, causing gstreamer1.0-rtsp-server to fail fetching sources. Recipe exists in 3 layers (poky, meta-freescale, meta-imx-bsp).

**Solution**: Added BBMASK to local.conf to exclude recipe from all layers:
```bitbake
BBMASK += "recipes-multimedia/gstreamer/gstreamer1.0-rtsp-server"
```

**Files Modified**:
- `build-gnome/conf/local.conf`

### [2026-02-07 ~10:15] Walnascar sources-unpack Behavior Change

**Issue**: In Walnascar, `file://` SRC_URI local files are unpacked to `${WORKDIR}/sources-unpack/` instead of directly into `${WORKDIR}`. All meta-quilter recipes using `${WORKDIR}/filename` patterns failed.

**Solution**: Updated all affected recipes to use `S = "${WORKDIR}/sources-unpack"` and reference `${S}/filename` instead of `${WORKDIR}/filename`.

**Files Modified**:
- `sources/meta-quilter/recipes-graphics/es2-info/es2-info_1.0.bb`
- `sources/meta-quilter/recipes-multimedia/pulseaudio/pulseaudio-default-wm8524.bb`
- `sources/meta-quilter/recipes-core/locale-config/locale-config.bb`
- `sources/meta-quilter/recipes-graphics/gsk-cairo-config/gsk-cairo-config.bb`
- `sources/meta-quilter/recipes-graphics/gles-env/gles-env_1.0.bb`
- `sources/meta-quilter/recipes-graphics/chromium-kiosk/chromium-kiosk_1.0.bb`

## Custom Layer: meta-quilter

Location: `sources/meta-quilter/`

### Layer Configuration

```
BBPATH .= ":${LAYERDIR}"
BBFILES += "${LAYERDIR}/recipes-*/*/*.bb ${LAYERDIR}/recipes-*/*/*.bbappend"
BBFILE_COLLECTIONS += "meta-quilter"
LAYERSERIES_COMPAT_meta-quilter = "walnascar"
```

### Recipes

| Recipe | Purpose |
|--------|---------|
| `recipes-core/systemd/systemd_%.bbappend` | Remove incompatible binfmt patch for systemd 257.6 |
| `recipes-fsl/images/imx-image-multimedia.bbappend` | Remove tensorflow-dependent packages (packagegroup-fsl-tools-audio) |
| `recipes-gnome/mutter/mutter_%.bbappend` | Stub eglmesaext.h for Vivante GPU |
| `recipes-gnome/gnome-session/gnome-session_%.bbappend` | Fix Vivante EGL type mismatches |
| `recipes-gnome/gnome-tweaks/gnome-tweaks_%.bbappend` | Skip buildpaths QA for Python .pyc |
| `recipes-games/zdoom/gzdoom_%.bbappend` | Skip buildpaths QA for generated source debug info |
| `recipes-extended/libdisplay-info/libdisplay-info_git.bbappend` | Bump 0.1.1 to 0.2.0 for mutter 48 |
| `recipes-support/unicode-ucd/unicode-ucd_%.bbappend` | Updated license checksum |
| `recipes-support/libcanberra/libcanberra_%.bbappend` | Remove GTK2 module (no x11 support) |
| `recipes-graphics/xorg-xserver/xserver-xorg_%.bbappend` | Remove obsolete GL_BGRA_EXT patch |
| `recipes-graphics/es2-info/es2-info_1.0.bb` | GLES2/EGL info utility |
| `recipes-graphics/gsk-cairo-config/gsk-cairo-config.bb` | GTK4 Cairo renderer config for Vivante |
| `recipes-graphics/gles-env/gles-env_1.0.bb` | GLES2 environment variables for Vivante |
| `recipes-graphics/chromium-kiosk/chromium-kiosk_1.0.bb` | Chromium kiosk session for GDM |
| `recipes-multimedia/pulseaudio/pulseaudio-default-wm8524.bb` | Default audio sink for WM8524 headphone jack |
| `recipes-core/locale-config/locale-config.bb` | UTF-8 locale configuration |
| `recipes-games/quakesdlgles1/quakesdlgles1_git.bb` | Quake GLES port (fixed for GCC 14) |
| `recipes-browser/chromium/chromium-ozone-wayland_%.bbappend` | V4L2 HW encode + GLES 2.0 crash fix |

## Build Commands

```bash
# Enter Docker container
docker exec -it yocto-build-new bash

# Source build environment
cd /home/brandin/build/yocto-imx/walnascar
source setup-environment build-gnome

# Build image
bitbake imx-image-multimedia

# Clean specific recipe
bitbake -c cleansstate <recipe>
```

### Re-entering After Crash or Reboot

If the system crashes, reboots, or the Docker container stops, the build can be resumed:

```bash
# 1. Make sure Docker is running
sudo systemctl start docker

# 2. Start the container (if stopped)
docker start yocto-build-new

# 3. Re-enter and resume the build - bitbake picks up where it left off
docker exec -it yocto-build-new bash -c \
  "cd /home/brandin/build/yocto-imx/walnascar && source setup-environment build-gnome && bitbake imx-image-multimedia"
```

BitBake uses sstate-cache to track completed tasks, so it will skip anything already built and resume from where it stopped. No need to clean or start over.

## Configuration Files

### local.conf Key Settings

```bitbake
MACHINE ??= 'imx8mmevk'
DISTRO ?= 'fsl-imx-xwayland'

# GNOME requirements
DISTRO_FEATURES:append = " systemd polkit gobject-introspection-data"
INIT_MANAGER = "systemd"
DISTRO_FEATURES_BACKFILL:append = " pulseaudio"

# Exclude conflicting packages
PACKAGE_EXCLUDE = "connman connman-client connman-tools packagegroup-core-tools-testapps"

# Image contents - GNOME, Chromium, games
IMAGE_INSTALL:append = " \
    chromium-ozone-wayland \
    packagegroup-gnome-desktop \
    gnome-terminal \
    gzdoom freedoom-1 freedoom-2 \
    quakesdlgles1 \
    ..."
```

## Differences from Scarthgap Build

| Component | Scarthgap | Walnascar |
|-----------|-----------|-----------|
| Mutter | 46.7 + patches | 48.0 (native) |
| GLib | 2.78.6 | 2.84.4 |
| systemd | 255.x | 257.6 |
| Triple buffering | Ubuntu backport patch | Native upstream |
| Render node patch | Custom patch needed | TBD - may be fixed upstream |
| Screen flickering | Persistent, unfixed | **FIXED** - solid video confirmed |

### [2026-02-07 ~11:30] First Successful Boot - Mutter 48 Confirmed Working

**Result**: Mutter 48 on Walnascar produces solid, flicker-free video output on i.MX8MM EVK. The persistent screen flickering that plagued the Scarthgap build (mutter 46.x) is fully resolved by the upgrade to mutter 48's native triple buffering.

**Issue Found**: Image boots into Weston by default instead of GDM. NXP's fsl-imx-xwayland distro enables weston@root.service.

**Solution**: Added ROOTFS_POSTPROCESS_COMMAND to imx-image-multimedia.bbappend to disable Weston and enable GDM.

**Files Modified**:
- `sources/meta-quilter/recipes-fsl/images/imx-image-multimedia.bbappend`

## Known Issues

### Resolved
- Screen flickering: **Fixed by mutter 48 upgrade** (native triple buffering)
- Mutter 48 GPU handling on i.MX8MM: **Working** - solid output confirmed

### [2026-02-07 ~16:00] First Successful Boot with GDM, PM, and User Account

**Result**: Image boots into GDM login. Hostname set to "speedrun".

**Issues Found on Device**:
1. Clock shows block character instead of colon — missing `cantarell-fonts`
2. GNOME suspend popup still appears — no GSettings override for power management
3. No pulseaudio installed — no audio devices visible in GNOME Settings
4. No rfkill in kernel — Bluetooth dongle can't be managed

**Fixes Applied** (for next build):
- Added `cantarell-fonts` to IMAGE_INSTALL
- Created GSettings override `90_disable-suspend.gschema.override` in disable-suspend recipe
- Added `pulseaudio pulseaudio-server pulseaudio-misc` to IMAGE_INSTALL
- Added `packagegroup-tools-bluetooth` for Bluetooth audio (PulseAudio A2DP modules)
- Added `git` to IMAGE_INSTALL
- Removed `xterm` via IMAGE_INSTALL:remove (gnome-terminal works)
- Added kernel config fragment for `CONFIG_RFKILL=y`
- Created `speedrun` user account (password: speedrun) via extrausers
- Set hostname to "speedrun" via ROOTFS_POSTPROCESS_COMMAND

**Files Created**:
- `meta-quilter/recipes-support/disable-suspend/files/90_disable-suspend.gschema.override`
- `meta-quilter/recipes-kernel/linux/linux-imx_%.bbappend` (rfkill config fragment)
- `meta-quilter/recipes-kernel/linux/files/rfkill.cfg`

**Files Modified**:
- `meta-quilter/recipes-support/disable-suspend/disable-suspend.bb` — added GSettings override, inherit gsettings
- `meta-quilter/recipes-fsl/images/imx-image-multimedia.bbappend` — added extrausers, hostname, xterm removal
- `build-gnome/conf/local.conf` — added pulseaudio, cantarell-fonts, git, bluetooth, rfkill

### [2026-02-07 ~21:00] Chromium V4L2 HW Encode Patches — Port Analysis

**Context**: The Scarthgap build (Chromium 117) had custom patches enabling V4L2 hardware video encoding via the Hantro H1 encoder for WebRTC (Google Meet). These patches need porting to Chromium 129 (Walnascar).

**Video Decode (NXP-provided)**:
NXP provides V4L2 video decode patches in `meta-imx-sdk/dynamic-layers/chromium-browser-layer/`. These are automatically applied when both meta-imx-sdk and meta-chromium layers are active:
- Scarthgap: 20 patches (0101-0120) for Chromium 117
- Walnascar: 22 patches (0101-0122) for Chromium 129, updated class names (V4L2VideoDecoder)
- Includes Amphion decoder support, HEVC, G2D library loading, NV12 zero-copy
- **No porting needed** — NXP already updated these for 129

**Video Encode (Custom — needs porting)**:
Three custom patches at repo root written for Chromium 117:

1. **chromium-v4l2-hw-encode.patch** (14KB) — Core encode enablement
   - Forces MMAP memory type instead of USERPTR/DMABUF (Hantro requires contiguous DMA memory)
   - Adds stride-aware row-by-row copy for both SHMEM and GpuMemoryBuffer frames
   - Removes VP9 SW encoder to force H264/VP8 HW codec selection
   - Fixes chrome://gpu display for V4L2 encode on Linux
   - Changes NV12 buffer usage to VEA_READ_CAMERA_AND_CPU_READ_WRITE
   - Prioritizes HW formats over SW in WebRTC codec negotiation
   - Disables low-resolution (<360p) software fallback

2. **chromium-v4l2-hw-encode-stride-fix.patch** (3KB) — Stride calculation fix
   - Derives dst_stride from actual MMAP buffer size (mmap_size/rows)
   - Fixes "MMAP buffer too small" errors at 320x180 and 640x360
   - device_input_layout_ incorrectly reports Y stride for chroma planes

3. **chromium-v4l2-hw-encode-codec-filter.patch** (5KB) — Debug flags
   - Adds --webrtc-disable-vp8, --webrtc-disable-h264 (complete disable)
   - Adds --webrtc-disable-vp8-hw, --webrtc-disable-h264-hw (HW-only disable)

**Files Modified by Encode Patches** (10 files):

| File | Change | Port Risk |
|------|--------|-----------|
| `media/gpu/v4l2/v4l2_video_encode_accelerator.cc` | MMAP init + stride-aware copy (80+ lines) | **HIGH** |
| `third_party/webrtc/media/engine/internal_encoder_factory.cc` | Remove VP9 SW encoder | Low |
| `content/browser/gpu/compositor_util.cc` | Show encode as enabled on Linux | Low |
| `content/browser/gpu/gpu_memory_buffer_manager_singleton.cc` | NV12 buffer usage flag | Low |
| `media/capture/video/linux/v4l2_gpu_memory_buffer_tracker.cc` | Buffer usage flag | Low |
| `media/capture/video/linux/v4l2_capture_delegate_gpu_helper.cc` | Buffer usage flag | Low |
| `third_party/blink/.../video_codec_factory.cc` | HW formats first in MergeFormats | Low |
| `third_party/blink/.../rtc_video_encoder.cc` | Disable low-res SW fallback | Low |
| `content/browser/renderer_host/render_process_host_impl.cc` | Propagate custom CLI switches | Low |
| `third_party/blink/.../rtc_video_encoder_factory.cc` | Codec filter by profile | Low |

**Port Strategy**:
1. Wait for remote Chromium 129 build to complete (provides extracted source tree)
2. Port 9 low-risk changes first (enum swaps, flag additions)
3. Port the core MMAP handling in v4l2_video_encode_accelerator.cc last
4. Verify V4L2VideoEncodeAccelerator class still exists with same method signatures
5. Test with Google Meet WebRTC

**Runtime Flags** (unchanged from 117):
```
--use-gl=egl --ozone-platform=wayland --enable-features=VaapiVideoEncoder
--video-capture-use-gpu-memory-buffer --ignore-gpu-blocklist
```

**Build Config** (in chromium bbappend GN_ARGS):
```
use_v4l2_codec=true use_linux_v4l2_only=true proprietary_codecs=true
ffmpeg_branding="Chrome"
```

### Pending Investigation
- Test if render node patch is still needed for Walnascar
- Port Chromium V4L2 HW encode patches from 117 to 129
- Verify Chromium HW video decode works on Walnascar

### [2026-02-08 07:45] Chromium V4L2 HW Encode Patches Ported to 129

**Task**: Port custom V4L2 HW encode patches from Chromium 117 to 129.0.6668.100

**Patches Created**:
- `chromium-v4l2-hw-encode-129.patch` (265 lines, 8 files) - Core MMAP encode support
- `chromium-v4l2-hw-encode-codec-filter-129.patch` (103 lines, 3 files) - Debug codec filters

**Key Changes from 117 → 129 Port**:
1. **rtc_video_encoder.cc**: Low-res SW fallback is now feature-flag driven (`kForceSoftwareForLowResolutions`). Changed default to `FEATURE_DISABLED_BY_DEFAULT` instead of `#if 0`.
2. **video_codec_factory.cc**: `CreateVideoEncoder()` renamed to `Create()` with new `Environment& env` parameter. Codec filter and MergeFormats changes applied to new signature.
3. **rtc_video_encoder_factory.cc**: Uses `std::optional` instead of `absl::optional`. Profile filtering uses `base::Contains()`.
4. **v4l2_video_encode_accelerator.cc**: `config.storage_type` is no longer wrapped in `value_or()` - direct access. `NOTREACHED()` replaced `NOTREACHED_IN_MIGRATION()` in some places.
5. **Stride fix folded into main patch**: dst_stride derived from `mmap_size/rows` instead of `device_input_layout_` to handle I420 chroma plane stride mismatch at low resolutions.

**Files Modified (main patch)**:
- `third_party/webrtc/media/engine/internal_encoder_factory.cc` - VP9 disable
- `content/browser/gpu/compositor_util.cc` - video_encode status
- `content/browser/gpu/gpu_memory_buffer_manager_singleton.cc` - BufferUsage
- `media/capture/video/linux/v4l2_gpu_memory_buffer_tracker.cc` - BufferUsage
- `media/capture/video/linux/v4l2_capture_delegate_gpu_helper.cc` - BufferUsage
- `third_party/blink/renderer/platform/peerconnection/video_codec_factory.cc` - HW format priority
- `third_party/blink/renderer/platform/peerconnection/rtc_video_encoder.cc` - Low-res fallback
- `media/gpu/v4l2/v4l2_video_encode_accelerator.cc` - MMAP encode + stride fix

**Files Modified (codec filter patch)**:
- `content/browser/renderer_host/render_process_host_impl.cc` - Custom switch propagation
- `third_party/blink/renderer/platform/peerconnection/rtc_video_encoder_factory.cc` - HW profile filter
- `third_party/blink/renderer/platform/peerconnection/video_codec_factory.cc` - Codec creation filter

**Next Steps**: Integration into Yocto recipe (bbappend in meta-quilter or dynamic-layers)

### [2026-02-08 08:00] V4L2 HW Encode Patches Integrated into meta-quilter

**Task**: Add ported patches to meta-quilter Chromium bbappend for Yocto build integration

**Files Created**:
- `sources/meta-quilter/recipes-browser/chromium/chromium-ozone-wayland_%.bbappend`
- `sources/meta-quilter/recipes-browser/chromium/files/chromium-v4l2-hw-encode-129.patch`
- `sources/meta-quilter/recipes-browser/chromium/files/chromium-v4l2-hw-encode-codec-filter-129.patch`

**bbappend Contents**:
```bitbake
FILESEXTRAPATHS:prepend := "${THISDIR}/files:"
SRC_URI += "file://chromium-v4l2-hw-encode-129.patch"
SRC_URI += "file://chromium-v4l2-hw-encode-codec-filter-129.patch"
```

**Note**: Adding patches to SRC_URI invalidates sstate, triggering a full Chromium rebuild (~2+ hours). `RM_WORK_EXCLUDE` does NOT prevent this — it only prevents post-build cleanup. For future iterative patch work, use `devtool modify chromium-ozone-wayland`.

### [2026-02-08 08:30] Fixed Upstream-Status Missing in Patches

**Issue**: Remote build failed with QA error:
```
Missing Upstream-Status in patch chromium-v4l2-hw-encode-129.patch
```

**Solution**: Added `Upstream-Status: Inappropriate [i.MX specific]` header to both patch files.

**Files Modified**:
- `sources/meta-quilter/recipes-browser/chromium/files/chromium-v4l2-hw-encode-129.patch`
- `sources/meta-quilter/recipes-browser/chromium/files/chromium-v4l2-hw-encode-codec-filter-129.patch`

### [2026-02-08 09:00] chrome://gpu SIGSEGV — Root Cause Analysis

**Issue**: Navigating to `chrome://gpu` crashes the Chromium process with SIGSEGV on the i.MX8MM device. WebGL and normal browsing work fine.

**Debugging Steps**:
1. Enabled core dumps: `ulimit -c unlimited`, `echo "/tmp/core.%e.%p" > /proc/sys/kernel/core_pattern`
2. Loaded core dump in gdb: `gdb /usr/lib/chromium/chromium-bin /tmp/core.Chrome_InProcGp.6301`
3. Crash at `pc = 0x0000000000000000` (NULL function pointer call)
4. `blr x8` with `x8 = 0x0` — calling through NULL function pointer
5. Return address `x30 = 0xaaaae0c9d4e0`

**Disassembly of crash site**:
```asm
ldr    x8, [x19, #1616]      ; load function pointer from GL dispatch table
mov    w0, #0x1f03            ; arg0 = GL_EXTENSIONS (0x1f03)
mov    w1, w20                ; arg1 = loop index
blr    x8                     ; call glGetStringi(GL_EXTENSIONS, i) → CRASH
```

**Root Cause**: `glGetStringi(GL_EXTENSIONS, index)` — a GLES 3.0+ function — is called in a loop to enumerate GL extensions for chrome://gpu. The i.MX8MM has a Vivante GC NanoUltra (GPU model 600, Galcore 6.4.11) which only supports **GLES 2.0**. `eglGetProcAddress("glGetStringi")` returns NULL, but Chromium's GPU info collector calls the NULL pointer without checking.

**GPU Info** (from dmesg and /sys/kernel/debug/gc/info):
- GPU 0: model 600, revision 4653, product 70005 (GC NanoUltra — 3D, GLES 2.0)
- GPU 16: model 520, revision 5341, product 5202 (GC520 — 2D)
- Galcore version: 6.4.11.p4.1190909

**Failed Workaround Attempts**:
- `--disable-vulkan --disable-features=Vulkan` — crash persists (not Vulkan-related)
- `--disable-accelerated-video-decode --disable-accelerated-video-encode` — crash persists (not V4L2-related)
- `--use-gl=angle --use-angle=gles` — FATAL error: NXP bbappend removes bundled ANGLE/SwiftShader libraries

**Crash Location in Source**:
- `ui/gl/gl_gl_api_implementation.cc:268` — `RealGLApi::glGetStringiFn()` calls `GLApiBase::glGetStringiFn()`
- `ui/gl/gl_bindings_autogen_gl.cc:4162` — `GLApiBase::glGetStringiFn()` calls `driver_->fn.glGetStringiFn(name, index)` with NULL pointer
- Function pointer loaded at `gl_bindings_autogen_gl.cc:190-191`: `fn.glGetStringiFn = reinterpret_cast<glGetStringiProc>(GetGLProcAddress("glGetStringi"))`

### [2026-02-08 09:20] Created GLES 2.0 glGetStringi Null Check Patch

**Solution**: Created patch to guard against NULL `glGetStringi` function pointer on GLES 2.0 drivers.

**Patch**: `chromium-gles2-glgetstringi-null-check-129.patch`

**Changes** (in `ui/gl/gl_gl_api_implementation.cc`):
1. `RealGLApi::glGetIntegervFn()` — When `GL_NUM_EXTENSIONS` is queried and `glGetStringi` is unavailable (NULL), return 0 instead of calling the driver (which would leave `*params` with uninitialized/garbage value and trigger the crash loop)
2. `RealGLApi::glGetStringiFn()` — Return nullptr if `driver_->fn.glGetStringiFn` is NULL, preventing the SIGSEGV

**Files Created**:
- `sources/meta-quilter/recipes-browser/chromium/files/chromium-gles2-glgetstringi-null-check-129.patch`

**Files Modified**:
- `sources/meta-quilter/recipes-browser/chromium/chromium-ozone-wayland_%.bbappend` — added new patch to SRC_URI

**Status**: Patch synced to remote build server. Awaiting rebuild and device testing.

### [2026-02-08 11:00] Plymouth Boot Splash Fix — Kernel Boot Args

**Issue**: Plymouth starts and runs for ~6 seconds but renders nothing visible on screen. GDM eventually takes over with no splash visible.

**Root Cause Analysis**:
1. Plymouth's DRM backend IS correctly targeting card0 (imx-drm/LCDIF display controller) — this was NOT a dual-card selection issue
2. The real problem: No `quiet splash` in kernel command line. Without `quiet`, the kernel console (fbcon) is active on the display framebuffer, competing with Plymouth for the display output
3. Additionally, the board has a serial console (ttymxc1) which can cause Plymouth to skip graphical rendering entirely

**i.MX8MM DRM Architecture** (reference for future debugging):
- card0 = imx-drm (LCDIF display controller) — KMS/display only, no GPU rendering
- card1 = galcore (Vivante GPU) — GPU only, no KMS/display
- renderD128 = Vivante GPU render node

**Solution**: Created `plymouth.cfg` kernel config fragment:
```
CONFIG_CMDLINE_EXTEND=y
CONFIG_CMDLINE="quiet splash plymouth.ignore-serial-consoles vt.global_cursor_default=0"
```

- `CONFIG_CMDLINE_EXTEND=y` — extends (not replaces) U-Boot's bootargs, avoiding U-Boot rebuild
- `quiet` — suppresses kernel console messages, prevents fbcon from overwriting Plymouth
- `splash` — standard parameter for splash screen activation
- `plymouth.ignore-serial-consoles` — prevents Plymouth from falling back to text mode due to serial console (ttymxc1)
- `vt.global_cursor_default=0` — hides VT cursor blinking on display

**Files Created**:
- `sources/meta-quilter/recipes-kernel/linux/files/plymouth.cfg`

**Files Modified**:
- `sources/meta-quilter/recipes-kernel/linux/linux-imx_%.bbappend` — added plymouth.cfg to SRC_URI

### [2026-02-08 11:00] Added lsof and Weston Session for GDM

**Changes**:
- Added `lsof` to IMAGE_INSTALL in local.conf
- Created `weston-session` recipe in meta-quilter providing `/usr/share/wayland-sessions/weston.desktop`
- GDM will now show both "GNOME" and "Weston" as session options at login

**Files Created**:
- `sources/meta-quilter/recipes-graphics/weston/weston-session.bb`
- `sources/meta-quilter/recipes-graphics/weston/weston-session/weston.desktop`

**Files Modified**:
- `build-gnome/conf/local.conf` — added lsof, weston-session to IMAGE_INSTALL

### [2026-02-09 19:30] Fix Plymouth CONFIG_CMDLINE_EXTEND and add epiphany/mpv

**Issue**: Plymouth boot splash renders nothing on HDMI. Root cause identified as two-part:
1. `CONFIG_CMDLINE_EXTEND=y` in plymouth.cfg was overridden by `CONFIG_CMDLINE_FROM_BOOTLOADER=y` during `make olddefconfig` because merge_config.sh doesn't handle Kconfig `choice` option conflicts — both were set, and the default won.
2. Without `plymouth.ignore-serial-consoles` on the kernel command line, Plymouth detects the serial console (ttymxc1) and falls back to text-only mode on the serial port, never touching the DRM display.

**Solution**: Updated plymouth.cfg to explicitly disable the conflicting choice option:
```
# CONFIG_CMDLINE_FROM_BOOTLOADER is not set
CONFIG_CMDLINE_EXTEND=y
CONFIG_CMDLINE="quiet splash plymouth.ignore-serial-consoles vt.global_cursor_default=0"
```

Also added lightweight browser (epiphany/GNOME Web) and media player (mpv) to the image.

**Files Modified**:
- `sources/meta-quilter/recipes-kernel/linux/files/plymouth.cfg` — added `# CONFIG_CMDLINE_FROM_BOOTLOADER is not set`
- `build-gnome/conf/local.conf` — added epiphany, mpv to IMAGE_INSTALL

### [2026-02-09 19:00] Kernel config fragments confirmed working via DELTA_KERNEL_DEFCONFIG

**Confirmed**: CONFIG_RFKILL=y and CONFIG_LOGO=n applied successfully.
- `rfkill` command works on device (shows hci0 bluetooth and phy0 wlan)
- Tux penguins no longer shown at boot (CONFIG_LOGO=n)
- CONFIG_CMDLINE was set but CONFIG_CMDLINE_FROM_BOOTLOADER won the choice conflict (fixed above)

### [2026-02-09 20:00] Fix mpv compile failure — Vivante EGL/GBM type mismatch

**Issue**: mpv 0.40.0 failed at do_compile with:
```
expected 'EGLNativeWindowType' {aka 'struct wl_egl_window *'} but argument is of type 'struct gbm_surface *'
```
NXP's Vivante EGL headers define `EGLNativeWindowType` as `struct wl_egl_window *` (Wayland-specific), which is incompatible with GBM surfaces used by mpv's egl-drm backend.

**Root Cause**: mpv's PACKAGECONFIG defaults enable `drm` and `gbm` when `opengl` and `x11` are in DISTRO_FEATURES. The anonymous python function then enables `-Degl-drm=enabled` when both `egl` and `drm` are present. On Vivante, egl-drm cannot work because EGL's native types are Wayland-only.

**Solution**: Created bbappend to remove `drm gbm` from PACKAGECONFIG. mpv will use egl-wayland instead.

**Files Created**:
- `sources/meta-quilter/recipes-multimedia/mplayer/mpv_%.bbappend`

### [2026-02-09 21:00] Kernel Panic — Missing root= Boot Parameter

**Issue**: After flashing the image, kernel panics with:
```
VFS: Unable to mount root fs on unknown-block(0,0)
```

**Root Cause**: U-Boot 2025.04 dropped the legacy environment variables (`mmcargs`, `mmcroot`) that previously passed `root=` to the kernel. It now expects standard boot (extlinux.conf) to provide boot arguments. However, the NXP BSP does not generate an extlinux.conf — `UBOOT_EXTLINUX` is only enabled for `use-mainline-bsp`, not `use-nxp-bsp`.

When standard bootflow scanning fails (no extlinux.conf found), U-Boot falls back to the BSP bootcmd which loads the kernel but sets **no bootargs at all**. Combined with the Plymouth config fragment switching the kernel to `CONFIG_CMDLINE_EXTEND` (which appends built-in args to U-Boot's — but U-Boot provides none), the kernel only received `quiet splash ...` with no `root=` parameter.

**Solution**: Added `root=/dev/mmcblk1p2 rootwait rw` to the kernel's built-in CONFIG_CMDLINE in `plymouth.cfg`:
```
CONFIG_CMDLINE="root=/dev/mmcblk1p2 rootwait rw quiet splash plymouth.ignore-serial-consoles vt.global_cursor_default=0"
```

The rootfs is partition 2 on mmcblk1 per the WKS layout:
- u-boot: raw (no partition table entry)
- /boot: partition 1 (FAT32, 256MB)
- /: partition 2 (ext4 rootfs)

**Files Modified**:
- `sources/meta-quilter/recipes-kernel/linux/files/plymouth.cfg`

### [2026-02-09 22:00] Plymouth Boot Splash — systemd Ordering Fix

**Issue**: Plymouth starts and quits after only ~6 seconds. `plymouth-quit.service` has `After=rc-local.service plymouth-start.service systemd-user-sessions.service` but NO dependency on the display manager. Plymouth quits before GDM has finished starting, causing a blank screen between Plymouth exit and GDM login.

**Solution**: Created systemd drop-in overrides for `plymouth-quit.service` and `plymouth-quit-wait.service` adding `After=display-manager.service`. This keeps the splash visible until GDM is ready.

Also had to add explicit `FILES:${PN}` entries for the drop-in directories since the upstream plymouth recipe's `FILES` glob (`${systemd_unitdir}/system/*`) doesn't recurse into subdirectories.

**Files Modified**:
- `sources/meta-quilter/recipes-core/plymouth/plymouth_%.bbappend` — added drop-in install, FILES entries

### [2026-02-09 22:30] Plymouth Watermark Logo

**Added**: Custom watermark logo (quilter_logo.svg converted to 402x154 PNG) displayed by Plymouth's spinner theme.

The spinner theme supports `WatermarkImage=watermark.png` — just install the PNG to the theme directory and it's automatically picked up.

**Files Created**:
- `sources/meta-quilter/recipes-core/plymouth/files/watermark.png`

**Files Modified**:
- `sources/meta-quilter/recipes-core/plymouth/plymouth_%.bbappend` — added watermark.png to SRC_URI, install to spinner theme dir

### [2026-02-09 23:00] mpv bbappend Fix — drm Without egl-drm

**Issue**: Previous mpv bbappend simply removed `drm gbm` from PACKAGECONFIG, but this also disabled dmabuf-wayland video output (needed for zero-copy V4L2 M2M hardware decode).

**Root Cause Detail**: The mpv recipe's `__anonymous()` Python function auto-enables `-Degl-drm=enabled` when both `egl` and `drm` are in PACKAGECONFIG. Using `EXTRA_OEMESON += "-Degl-drm=disabled"` doesn't work because `__anonymous()` appends AFTER `+=` operations. Only `:append` runs late enough.

**Solution**: Remove both `drm` and `gbm` from PACKAGECONFIG (so the __anonymous condition fails), then re-enable drm manually:
```bitbake
PACKAGECONFIG:remove = "gbm drm"
DEPENDS += "libdrm"
EXTRA_OEMESON:append = " -Ddrm=enabled -Degl-drm=disabled"
```

This gives us drm support (for dmabuf-wayland) without egl-drm (which requires gbm, incompatible with Vivante EGL).

**Files Modified**:
- `sources/meta-quilter/recipes-multimedia/mplayer/mpv_%.bbappend`

### [2026-02-10 00:00] Chromium glGetStringi Patch v3 — Init-Time Stub Replacement

**Issue**: The previous call-site NULL guard patch (v2) was applied and confirmed compiled, but the crash persisted with the exact same pattern: `ldr x8, [x19, #1616]; blr x8` with `x8=0`.

**Root Cause**: Chromium is built with **thin LTO** (`-flto=thin`), which inlines functions across compilation units at link time. When only the patched `.o` files were recompiled, other `.o` files retained OLD inlined copies of `GLApiBase::glGetStringiFn()` without the NULL check. These stale inlined copies bypass the guards entirely.

**Solution (v3)**: Instead of guarding call sites (which LTO can bypass), replace the NULL function pointer with a safe stub function at initialization time in `DriverGL::InitializeStaticBindings()`. A static stub function `glGetStringiStub()` returns nullptr. After all bindings are loaded, if `fn.glGetStringiFn` is still NULL (GLES 2.0 driver), it's replaced with the stub. Since the function pointer is never NULL, ALL code paths are safe regardless of LTO inlining.

**Patch** (only modifies `ui/gl/gl_bindings_autogen_gl.cc`):
```cpp
// Safe stub for GLES 2.0 drivers that lack glGetStringi
static const GLubyte* GL_BINDING_CALL glGetStringiStub(GLenum name, GLuint index) {
  return nullptr;
}

// At end of DriverGL::InitializeStaticBindings():
if (!fn.glGetStringiFn) {
    fn.glGetStringiFn = reinterpret_cast<glGetStringiProc>(glGetStringiStub);
}
```

**Files Modified**:
- `sources/meta-quilter/recipes-browser/chromium/files/chromium-gles2-glgetstringi-null-check-129.patch` — completely rewritten
- `sources/meta-quilter/recipes-browser/chromium/chromium-ozone-wayland_%.bbappend` — unchanged (same filename)

**Status**: Patch copied to remote build server. Awaiting manual apply + compile + test on device.

### [2026-02-10 01:00] First-Boot Rootfs Partition Resize

**Issue**: The .wic image creates a ~5GB rootfs partition, but the SD card is 64GB. Users must manually resize after flashing.

**Solution**: Created `resize-rootfs` recipe — a systemd oneshot service that runs on first boot to:
1. Expand partition 2 (rootfs) on mmcblk1 to fill the card using `sfdisk`
2. Run `resize2fs` to grow the ext4 filesystem
3. Disable itself (`systemctl disable resize-rootfs.service`) so it only runs once

Service runs early in boot (`Before=local-fs-pre.target`, `After=systemd-udevd.service`) with `ConditionPathExists=/dev/mmcblk1p2`.

**Files Created**:
- `sources/meta-quilter/recipes-core/resize-rootfs/resize-rootfs_1.0.bb`
- `sources/meta-quilter/recipes-core/resize-rootfs/files/resize-rootfs.sh`
- `sources/meta-quilter/recipes-core/resize-rootfs/files/resize-rootfs.service`

**Files Modified**:
- `build-gnome/conf/local.conf` — added `resize-rootfs` to IMAGE_INSTALL

### [2026-02-10 01:30] Debian Packaging Enabled

**Change**: Switched from default RPM packaging to Debian `.deb` packages on both local and remote builds. This enables `apt` package management on the device.

```bitbake
PACKAGE_CLASSES = "package_deb"
EXTRA_IMAGE_FEATURES += "package-management"
```

**Files Modified**:
- `build-gnome/conf/local.conf` (local) — added PACKAGE_CLASSES and package-management
- Remote `build-gnome/conf/local.conf` — synced same changes

### [2026-02-10 01:30] local.conf Sync to Remote Build Server

**Changes synced from local to remote** (excluding local-specific paths and firefox-bin):
- `LICENSE_FLAGS_ACCEPTED:append = " commercial"` (ffmpeg codecs for mpv)
- mpv added to IMAGE_INSTALL
- ffmpeg V4L2 M2M config (PACKAGECONFIG + EXTRA_OECONF)
- `packagegroup-tools-bluetooth` for Bluetooth audio
- `cpu-performance-mode disable-suspend resize-rootfs` for power management
- `cantarell-fonts pulseaudio pulseaudio-server pulseaudio-misc pulseaudio-default-wm8524 es2-info quakesdlgles1`
- DISTRO_FEATURES: polkit, systemd, gobject-introspection-data, pulseaudio
- PACKAGE_EXCLUDE for connman and NXP audio packages
- PACKAGE_CLASSES = "package_deb" + package-management
- rm_work + RM_WORK_EXCLUDE
- BBMASK for gstreamer1.0-rtsp-server
- `SPLASH = "plymouth"`
- `DEFAULT_TIMEZONE = "America/Los_Angeles"`

**Files Modified**:
- Remote `build-gnome/conf/local.conf`

### [2026-02-10 02:00] CLAUDE.md — Incremental Patch Workflow Documented

**Added**: "Iterating on Patches (Incremental Rebuild Workflow)" section to CLAUDE.md documenting:
- Modifying a `.bbappend` (adding/changing SRC_URI patches) changes the recipe's signature hash, triggering a full rebuild from scratch
- For iterative development: edit source files directly in the work directory, use `bitbake -c compile -f`, finalize patch only after fix confirmed
- `RM_WORK_EXCLUDE` prevents work directory cleanup but does NOT prevent sstate invalidation

**Files Modified**:
- `CLAUDE.md`

## Updated meta-quilter Recipe Table

| Recipe | Purpose |
|--------|---------|
| `recipes-core/systemd/systemd_%.bbappend` | Remove incompatible binfmt patch for systemd 257.6 |
| `recipes-core/plymouth/plymouth_%.bbappend` | DRM backend, spinner theme, display-manager ordering, watermark logo |
| `recipes-core/resize-rootfs/resize-rootfs_1.0.bb` | First-boot rootfs partition resize for SD cards |
| `recipes-core/locale-config/locale-config.bb` | UTF-8 locale configuration |
| `recipes-fsl/images/imx-image-multimedia.bbappend` | Remove NXP audio pkgs, disable Weston, enable GDM, create user |
| `recipes-gnome/mutter/mutter_%.bbappend` | Stub eglmesaext.h for Vivante GPU |
| `recipes-gnome/gnome-session/gnome-session_%.bbappend` | Fix Vivante EGL type mismatches |
| `recipes-gnome/gnome-tweaks/gnome-tweaks_%.bbappend` | Skip buildpaths QA for Python .pyc |
| `recipes-games/zdoom/gzdoom_%.bbappend` | Skip buildpaths QA for generated source debug info |
| `recipes-games/quakesdlgles1/quakesdlgles1_git.bb` | Quake GLES port (fixed for GCC 14) |
| `recipes-extended/libdisplay-info/libdisplay-info_git.bbappend` | Bump 0.1.1 to 0.2.0 for mutter 48 |
| `recipes-support/unicode-ucd/unicode-ucd_%.bbappend` | Updated license checksum |
| `recipes-support/libcanberra/libcanberra_%.bbappend` | Remove GTK2 module (no x11 support) |
| `recipes-support/disable-suspend/disable-suspend.bb` | GSettings override + cpu-performance-mode |
| `recipes-graphics/xorg-xserver/xserver-xorg_%.bbappend` | Remove obsolete GL_BGRA_EXT patch |
| `recipes-graphics/es2-info/es2-info_1.0.bb` | GLES2/EGL info utility |
| `recipes-graphics/gsk-cairo-config/gsk-cairo-config.bb` | GTK4 Cairo renderer config for Vivante |
| `recipes-graphics/gles-env/gles-env_1.0.bb` | GLES2 environment variables for Vivante |
| `recipes-graphics/chromium-kiosk/chromium-kiosk_1.0.bb` | Chromium kiosk session for GDM |
| `recipes-graphics/weston/weston-session.bb` | Weston session option for GDM |
| `recipes-multimedia/pulseaudio/pulseaudio-default-wm8524.bb` | Default audio sink for WM8524 headphone jack |
| `recipes-multimedia/mplayer/mpv_%.bbappend` | Disable egl-drm/gbm (Vivante incompatible), enable drm, mpv.conf |
| `recipes-browser/chromium/chromium-ozone-wayland_%.bbappend` | V4L2 HW encode + GLES 2.0 glGetStringi stub |
| `recipes-kernel/linux/linux-imx_%.bbappend` | Kernel config fragments (rfkill, plymouth, logo) |

## References

- Scarthgap build notes: `../build-gnome/GNOME_BUILD_NOTES.md`
- NXP i.MX BSP documentation
- [GNOME 48 Release Notes](https://release.gnome.org/48/)
- Chromium V4L2 encode patches: `../../chromium-v4l2-hw-encode*.patch`
- Chromium V4L2 encode README: `../../chromium-v4l2-hw-encode-README.txt`
