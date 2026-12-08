# Anubis Client 1.0 — Mobile ARM64 fork

[![License: GPL-3.0-only](https://img.shields.io/badge/License-GPL--3.0--only-blue.svg)](LICENSE)
[![Minecraft: 1.21.11](https://img.shields.io/badge/Minecraft-1.21.11-green.svg)](#requirements)
[![Android: arm64-v8a](https://img.shields.io/badge/Android-arm64--v8a-green.svg)](#requirements)

An unofficial, **GPL-3.0-only** fork of **Anubis Client 1.0** for **Minecraft Java 1.21.11** on **Android arm64**, primarily **PojavLauncher**.

The official jar ships an x86-64 ImGui native. On Android/Pojav (aarch64) it fails with `UnsatisfiedLinkError` when the ImGui UI is first initialized. This fork adds an **arm64 build of the same imgui-java 1.90.0 native** and selects it automatically on aarch64. The client itself is otherwise unchanged.

> Tested statically, not yet on a physical Android device. See “Verification” below.

## Download

Get the ready-to-install jar from the [latest release](https://github.com/maltsoup/anubis-mobile-arm64/releases/latest):

- `Anubis Client 1.0 Mobile ARM64.jar`

You only need the original `Anubis Client 1.0.jar` if you want to rebuild the patch yourself; see [Building](#building).

---

## Requirements

| Item | Requirement |
|---|---|
| Device | Android **arm64-v8a** (most phones from the last several years) |
| Launcher | **PojavLauncher arm64-v8a build** (or another Java-on-Android launcher with a full Java 21 arm64 runtime) |
| Game | Minecraft Java **1.21.11** |
| Loader | **Fabric Loader 0.16.0+** |
| API | **Fabric API for 1.21.11** (>= 0.140.0) |
| Java | **Java 21** runtime selected in Pojav |
| RAM | 2–4 GB allocated to the instance |
| Renderer | **Zink** recommended; VirGL may work |

Anubis is a client utility mod, not a Bedrock add-on. It cannot run in Minecraft Bedrock/PE; Pojav is the Java-on-Android path.

---

## Installation (PojavLauncher)

1. Install **PojavLauncher** (arm64-v8a build) and create a **1.21.11 + Fabric** installation.
2. Remove any existing official `Anubis Client 1.0.jar` from `mods/`; it has the same mod id and cannot be installed alongside this fork.
3. In Pojav's settings, select a **Java 21** runtime (install one from Pojav's runtime manager if needed).
4. Download **Fabric API** for 1.21.11 (version **0.140.0 or newer**) and place it in the instance's `mods/` folder. The jar bundles several Fabric API modules, but it still declares a dependency on the `fabric-api` umbrella mod, so the full Fabric API is required.
5. Copy **`Anubis Client 1.0 Mobile ARM64.jar`** into the same `mods/` folder.
6. Set the renderer to **Zink** and allocate **2–4 GB RAM**.
7. Launch the game. The first launch extracts the arm64 ImGui native into the app's temporary directory; this can take a few seconds.
8. Open the Anubis menu with its keybind (see **Options → Controls**) or use the HUD.

Do **not** install mods from the original client's `breaks` list (Embeddium, VulkanMod, Sodium addons, etc.); Fabric will refuse to launch while they are present.

---

## What was changed

1. **Added `libimgui-java64-arm64.so`** to `META-INF/jars/imgui-java-natives-linux-1.90.0.jar`, next to the original x86-64 native. The arm64 library is built from imgui-java **v1.90.0** source with **Android NDK r27b**, API 21, and 16 KB page alignment.
2. **Added `net.anubis.client.mobile.MobileNativeBootstrap`** as a Fabric `preLaunch` entrypoint. On Linux/Android **aarch64** it sets `imgui.library.name=libimgui-java64-arm64.so`; on desktop it does nothing, so the original natives are used.
3. **Removed the jar signature** (`META-INF/ANUBIS.SF`, `META-INF/ANUBIS.EC`, and per-entry digests). A modified jar cannot keep the original signature.
4. **Disabled the original build-integrity kill switch and title-screen warning** (`OfficialBuild.check`, `stopIfModified`, `state`). The original code stops modified jars; this is required for the fork to launch at all.
5. No other classes, modules, assets, configs, or mixins were changed. The original x86-64, macOS, and Windows ImGui natives are still present, so native selection on desktop is unchanged; full desktop gameplay was not re-tested.

## Repository layout

| Path | Contents |
|---|---|
| `build/PatchAnubis.java` | Rewrites an official jar: native injection, signature removal, build-check bypass |
| `build/MobileNativeBootstrap.java` | Fabric `preLaunch` entrypoint that selects the ARM64 native |
| `build/build-imgui-android.sh` | Builds `libimgui-java64-arm64.so` with Android NDK r27b |
| `build/build-jar.sh` | Applies the patch to `Anubis Client 1.0.jar` |
| `build/libimgui-java64-arm64.so` | Prebuilt ARM64 native used by the release jar |
| `build/imgui-jni-src-v1.90.0.tar.gz` | JNI wrapper/native sources for imgui-java 1.90.0 |
| `build/licenses/` | Full MIT and Apache-2.0 license texts |
| `SHA256SUMS.txt` | Checksums for the jar, native, and JNI source tarball |

## Building

See [`build/README-build.md`](build/README-build.md) for prerequisites and full details.

```bash
cd build
./build-imgui-android.sh                 # optional; prebuilt native is included
./build-jar.sh "/path/to/Anubis Client 1.0.jar"
```

The patcher expects the official 1.0 jar with SHA-256 `e60968d360d57e8cfcd68bb127f6f56c7801ddebcff331827102596a209b15f1`.

---

## Verification

- Original jar SHA-256: `e60968d360d57e8cfcd68bb127f6f56c7801ddebcff331827102596a209b15f1` (the 20.1 MB Trillium 1.0 upload).
- Patched jar SHA-256: see `SHA256SUMS.txt`.
- Arm64 native: **ELF64 AArch64**, Android **21**, `LOAD` alignment **0x4000** (16 KB), dependencies `libandroid/liblog/libm/libdl/libc`.
- Exported JNI symbol set exactly matches the desktop imgui-java 1.90.0 native: **3883 `Java_imgui_*` symbols**, no missing/extra.
- Strong undefined symbols resolve against Android API 21 `libc/libm/libdl/liblog/libandroid`; `memfd_create` is a **weak** reference (optional).
- Desktop smoke test: the patched jar's nested binding + natives load on x86-64 and report **ImGui 1.90.9**.
- Native-selection test: with `os.name=Linux` and `os.arch=aarch64` simulated, `MobileNativeBootstrap` sets `imgui.library.name=libimgui-java64-arm64.so`, and the upstream imgui loader extracts exactly the new AArch64 library from the nested jar to `imgui-java-natives/1.90.0/`. On x86-64 that load is then rejected as an AArch64 binary, as expected; on Android arm64 the same path is the one that executes.
- **Not yet tested on a physical Android device.** If the native fails to load, the game log will name the missing symbol or path; send `latest.log` when reporting.

---

## Known limitations

- **arm64 only.** There is no armeabi-v7a or x86 Android build. If your PojavLauncher is the 32-bit `armeabi-v7a` build (`os.arch=armv7l`), this jar will not load. The original desktop natives are retained.
- **Renderer matters.** The ImGui GL3 backend needs desktop OpenGL 3.2+ features. Zink provides them; GL4ES may not. Minecraft 1.21.11 itself also needs a modern GL context.
- **Discord Rich Presence** uses Unix domain sockets and may not work on Android. If it errors, leave the module disabled.
- Some modules use `java.awt` for image/font processing. Pojav's JRE includes headless AWT; if a specific module crashes, disable that module.
- The original client lists several incompatible mods in `fabric.mod.json`. Keep those uninstalled.
- This is an unofficial fork. Do not report fork bugs to the original author without first checking whether they reproduce with the official jar.

## Reporting a device test

If the native fails to load, open an issue with:

- device model, Android version, and ABI (`arm64-v8a`)
- PojavLauncher version, renderer, and allocated RAM
- Java runtime version
- the full `latest.log`

Look for `UnsatisfiedLinkError`, `dlopen`, `imgui`, or `libimgui-java64-arm64.so` in the log. Even a successful launch report is useful, so the “not yet tested on hardware” caveat can be removed.

---

## Credits and license

- **Anubis Client 1.0** by **4ldenz** — **GPL-3.0-only**. Original repo link from `fabric.mod.json`: <https://github.com/4ldenz/Anubis-client> (currently unavailable/404).
- **imgui-java** by Ilya "SpaiR" Prymshyts — **MIT**.
- **Dear ImGui** by Omar Cornut — **MIT**.
- Bundled **Fabric API** modules — **Apache-2.0**; texts are in `build/licenses/` and inside the nested jars.
- Bundled ImGui extensions (imnodes, ImGuizmo, ImPlot, imgui-node-editor, ImGuiColorTextEdit, imgui_club, imgui-knobs) — MIT; their license texts are in `build/licenses/`, and their notices are reproduced in `THIRD_PARTY_LICENSES.md`.
- This fork's patches and bootstrap are released under **GPL-3.0-only**, matching the original.

The original Anubis source is not publicly available at the time of writing (the GitHub URL returns 404). This package therefore ships the **complete set of changes as source** in `build/`, plus the full native source used for the arm64 library. The patch applies to the official 1.0 jar.

An unofficial, Yarn-mapped decompilation of the same 1.0 jar (matching the SHA-256 above) is maintained at <https://github.com/RacoonIsBetter/anubis-decompiled> under GPL-3.0. It is not part of this package, is not endorsed by the original author, and its build has not been verified here, but it is a path to a fully source-built fork if you want one.

No warranty. Use at your own risk; follow the original project's terms and your server's rules.
