# Anubis Client 1.0 — Mobile ARM64 fork

[![License: GPL-3.0-only](https://img.shields.io/badge/License-GPL--3.0--only-blue.svg)](LICENSE)
[![Minecraft: 1.21.11](https://img.shields.io/badge/Minecraft-1.21.11-green.svg)](#requirements)
[![Android: arm64-v8a](https://img.shields.io/badge/Android-arm64--v8a-green.svg)](#requirements)

An unofficial, **GPL-3.0-only** fork of **Anubis Client 1.0** for **Minecraft Java 1.21.11** on **Android arm64**, primarily **PojavLauncher**.

The official jar ships an x86-64 ImGui native. On Android/Pojav (aarch64) it fails with `UnsatisfiedLinkError` when the ImGui UI is first initialized. This fork adds an **arm64 build of the same imgui-java 1.90.0 native** and selects it automatically on aarch64. The client itself is otherwise unchanged.

The main build additionally embeds a patched **Vexon 1.0.0** as a nested Fabric mod. It fixes the `java.awt.HeadlessException` crash that occurs after clicking a module's **Bind: ...** row and pressing a key on Pojav/Android. See [Vexon keybind fix](#vexon-keybind-fix).

> Tested statically, not yet on a physical Android device. See “Verification” below.

## Download

The [latest release](https://github.com/maltsoup/anubis-mobile-arm64/releases/latest) has two builds:

| Build | Use it if |
|---|---|
| `Anubis-1.0-Mobile-ARM64.jar` | **Default build.** One jar contains Anubis plus the patched Vexon 1.0.0 mod. |
| `Anubis-1.0-Mobile-ARM64-AnubisOnly.jar` | You do not use Vexon, or you want to manage the Vexon jar yourself. |

**Do not install a separate `Vexon-1.0.0.jar` or `Vexon-1.0.0-Mobile-Fix.jar` with the main build.** It already contains Vexon, and two jars with mod id `vexon` will prevent Fabric from launching.

The standalone Vexon fix (for the Anubis-only build) is at [maltsoup/vexon-mobile-fix](https://github.com/maltsoup/vexon-mobile-fix). You only need the original `Anubis Client 1.0.jar` if you want to rebuild the patch yourself; see [Building](#building).

---

## Requirements

| Item | Requirement |
|---|---|
| Device | Android **arm64-v8a** (most phones from the last several years) |
| Launcher | **PojavLauncher arm64-v8a build** (or another Java-on-Android launcher with a full Java 21 arm64 runtime) |
| Game | Minecraft Java **1.21.11** |
| Loader | **Fabric Loader 0.18.4+** for the main build; **0.16.0+** for the Anubis-only build |
| API | **Fabric API for 1.21.11** (>= 0.140.0) |
| Java | **Java 21** runtime selected in Pojav |
| RAM | 2–4 GB allocated to the instance |
| Renderer | **Zink** recommended; VirGL may work |

The main build embeds Vexon 1.0.0, which requires Fabric Loader 0.18.4 or newer. Anubis is a client utility mod, not a Bedrock add-on. It cannot run in Minecraft Bedrock/PE; Pojav is the Java-on-Android path.

---

## Installation (PojavLauncher)

### Main build (Anubis + Vexon, recommended)

1. Install **PojavLauncher** (arm64-v8a build) and create a **1.21.11 + Fabric** installation.
2. Remove every existing Anubis jar from `mods/` (`Anubis Client 1.0.jar`, older fork builds). They all use mod id `anubisplus`.
3. Remove every standalone Vexon jar from `mods/` (`Vexon-1.0.0.jar`, `Vexon-1.0.0-Mobile-Fix.jar`, or any other build). The main jar already contains Vexon; a second `vexon` mod id will stop Fabric.
4. In Pojav's settings, select a **Java 21** runtime (install one from Pojav's runtime manager if needed).
5. Download **Fabric API** for 1.21.11 (version **0.140.0 or newer**) and place it in the instance's `mods/` folder. The jar bundles several Fabric API modules, but it still declares a dependency on the `fabric-api` umbrella mod, so the full Fabric API is required.
6. Copy **`Anubis-1.0-Mobile-ARM64.jar`** into the same `mods/` folder.
7. Set the renderer to **Zink** and allocate **2–4 GB RAM**.
8. Launch the game. The first launch extracts the arm64 ImGui native into the app's temporary directory; this can take a few seconds.
9. Open the Vexon menu (default **RShift**), expand a module, click **Bind: ...**, and press a key. The label should render without crashing.

### Anubis-only build

Follow the same steps, but use `Anubis-1.0-Mobile-ARM64-AnubisOnly.jar` and keep the Vexon jar you want. To fix Vexon's keybind crash with this build, replace your Vexon jar with `Vexon-1.0.0-Mobile-Fix.jar` from [maltsoup/vexon-mobile-fix](https://github.com/maltsoup/vexon-mobile-fix).

Do **not** install mods from the original client's `breaks` list (Embeddium, VulkanMod, Sodium addons, etc.); Fabric will refuse to launch while they are present.

---

## What was changed

The **main** jar (`Anubis-1.0-Mobile-ARM64.jar`) contains changes 1–6. The **Anubis-only** jar (`Anubis-1.0-Mobile-ARM64-AnubisOnly.jar`) contains changes 1–5.

1. **Added `libimgui-java64-arm64.so`** to `META-INF/jars/imgui-java-natives-linux-1.90.0.jar`, next to the original x86-64 native. The arm64 library is built from imgui-java **v1.90.0** source with **Android NDK r27b**, API 21, and 16 KB page alignment.
2. **Added `net.anubis.client.mobile.MobileNativeBootstrap`** as a Fabric `preLaunch` entrypoint. On Linux/Android **aarch64** it sets `imgui.library.name=libimgui-java64-arm64.so`; on desktop it does nothing, so the original natives are used.
3. **Removed the jar signature** (`META-INF/ANUBIS.SF`, `META-INF/ANUBIS.EC`, and per-entry digests). A modified jar cannot keep the original signature.
4. **Disabled the original build-integrity kill switch and title-screen warning** (`OfficialBuild.check`, `stopIfModified`, `state`). The original code stops modified jars; this is required for the fork to launch at all.
5. No other Anubis classes, modules, assets, configs, or mixins were changed. The original x86-64, macOS, and Windows ImGui natives are still present, so native selection on desktop is unchanged; full desktop gameplay was not re-tested.
6. **Main build only:** added `META-INF/jars/Vexon-1.0.0-Mobile-Fix.jar` and listed it in `fabric.mod.json`'s `jars` array. The bundle also requires `fabricloader >=0.18.4` and `vexon >=1.0.0`. Fabric Loader loads both mods from the one jar; Vexon's own nested DiscordIPC/JSON libraries are discovered recursively.

## Vexon keybind fix

Anubis itself contains no `com.vexon` classes. The crash is inside the separate Vexon mod, so the fix is a patched Vexon jar nested inside the Anubis bundle.

| Item | Detail |
|---|---|
| Crash | `java.awt.HeadlessException` while rendering `Bind: ...` after a keybind is selected |
| Stack | `FontDesignMetrics.getDefaultFrc` → `Font.getStringBounds` → `com.vexon.util.render.CustomFontRenderer.loadGlyph` |
| Cause | Vexon asked AWT for font metrics; Pojav reports a non-headless AWT environment whose default screen device is unavailable |
| Fix | `GlyphVector` measurement and outline fill, failure-tolerant glyph cache, vanilla `TextRenderer` fallback |
| Embedded jar | `Vexon-1.0.0-Mobile-Fix.jar`, SHA-256 `2866e8a46cfe679c62d6ee727952636c19182489762e5b20a96ea72a93430024` |
| Patch source | <https://github.com/maltsoup/vexon-mobile-fix> |

## Repository layout

| Path | Contents |
|---|---|
| `build/PatchAnubis.java` | Rewrites an official jar: native injection, signature removal, build-check bypass |
| `build/MobileNativeBootstrap.java` | Fabric `preLaunch` entrypoint that selects the ARM64 native |
| `build/build-imgui-android.sh` | Builds `libimgui-java64-arm64.so` with Android NDK r27b |
| `build/build-jar.sh` | Applies the patch to `Anubis Client 1.0.jar`, producing the Anubis-only jar |
| `build/bundle-vexon-fix.py` | Nests the patched Vexon jar inside the Anubis-only jar, producing the main combined jar |
| `build/libimgui-java64-arm64.so` | Prebuilt ARM64 native used by the release jar |
| `build/imgui-jni-src-v1.90.0.tar.gz` | JNI wrapper/native sources for imgui-java 1.90.0 |
| `build/licenses/` | MIT, Apache-2.0, CC0-1.0, and JSON license texts |
| `SHA256SUMS.txt` | Checksums for the release jars, native, JNI source tarball, and nested Vexon jar |

## Building

See [`build/README-build.md`](build/README-build.md) for prerequisites and full details.

```bash
cd build
./build-imgui-android.sh                 # optional; prebuilt native is included
./build-jar.sh "/path/to/Anubis Client 1.0.jar"
```

The patcher expects the official 1.0 jar with SHA-256 `e60968d360d57e8cfcd68bb127f6f56c7801ddebcff331827102596a209b15f1`. Its default output is `Anubis-1.0-Mobile-ARM64-AnubisOnly.jar`.

To build the main combined jar, download `Vexon-1.0.0-Mobile-Fix.jar` from the [Vexon fix release](https://github.com/maltsoup/vexon-mobile-fix/releases/latest) and run:

```bash
python3 bundle-vexon-fix.py \
  --anubis ../Anubis-1.0-Mobile-ARM64-AnubisOnly.jar \
  --vexon /path/to/Vexon-1.0.0-Mobile-Fix.jar \
  --out ../Anubis-1.0-Mobile-ARM64.jar
```

The script verifies the Anubis-only jar (`d02000b35bbfc43e63267171ca3e38a1c023b81219a78b519b40146670822493`) and the Vexon fix jar (`2866e8a46cfe679c62d6ee727952636c19182489762e5b20a96ea72a93430024`) before writing the combined jar.

---

## Verification

- Original jar SHA-256: `e60968d360d57e8cfcd68bb127f6f56c7801ddebcff331827102596a209b15f1` (the 20.1 MB Trillium 1.0 upload).
- Patched Anubis-only jar SHA-256: see `SHA256SUMS.txt`.
- Main combined jar SHA-256: see `SHA256SUMS.txt`.
- Bundle diff: only `fabric.mod.json` changed among existing entries, and one entry was added (`META-INF/jars/Vexon-1.0.0-Mobile-Fix.jar`). The other **1,381** Anubis file entries are byte-identical.
- Embedded Vexon jar SHA-256: `2866e8a46cfe679c62d6ee727952636c19182489762e5b20a96ea72a93430024`; it contains the patched `CustomFontRenderer` and `HeadlessFontMetrics`.
- Headless integration test on the embedded jar: `getWidth("Bind: ...")` = **23**; `loadGlyph("Bind: ...")` returns a **26×10** glyph; forced loader failure returns `null` and the fallback does not throw.
- Fabric Loader nested-jar discovery: the bundle's `fabric.mod.json` lists the Vexon jar, and the Vexon jar's own `jars` list contains DiscordIPC and JSON. Checked against Fabric Loader **0.18.4** and **0.19.2** source.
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
- Some modules use `java.awt` for image/font processing. The main build patches Vexon's `CustomFontRenderer`; other mods that use AWT fonts may still hit the same Pojav limitation.
- **The main build embeds Vexon 1.0.0.** Remove every standalone Vexon jar from `mods/`; two jars with mod id `vexon` prevent Fabric from launching.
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
- **Vexon 1.0.0** by **3000IQPlay the haxor** — **CC0-1.0** according to its `fabric.mod.json`. The main build embeds a patched copy; the patch source is at <https://github.com/maltsoup/vexon-mobile-fix>. Vexon's nested DiscordIPC is **Apache-2.0** and JSON in Java is under the **JSON License**; texts are in `build/licenses/`.
- **imgui-java** by Ilya "SpaiR" Prymshyts — **MIT**.
- **Dear ImGui** by Omar Cornut — **MIT**.
- Bundled **Fabric API** modules — **Apache-2.0**; texts are in `build/licenses/` and inside the nested jars.
- Bundled ImGui extensions (imnodes, ImGuizmo, ImPlot, imgui-node-editor, ImGuiColorTextEdit, imgui_club, imgui-knobs) — MIT; their license texts are in `build/licenses/`, and their notices are reproduced in `THIRD_PARTY_LICENSES.md`.
- This fork's patches and bootstrap are released under **GPL-3.0-only**, matching the original. The embedded Vexon patch remains available under **CC0-1.0**.

The original Anubis source is not publicly available at the time of writing (the GitHub URL returns 404). This package therefore ships the **complete set of changes as source** in `build/`, plus the full native source used for the arm64 library. The patch applies to the official 1.0 jar.

An unofficial, Yarn-mapped decompilation of the same 1.0 jar (matching the SHA-256 above) is maintained at <https://github.com/RacoonIsBetter/anubis-decompiled> under GPL-3.0. It is not part of this package, is not endorsed by the original author, and its build has not been verified here, but it is a path to a fully source-built fork if you want one.

No warranty. Use at your own risk; follow the original project's terms and your server's rules.
