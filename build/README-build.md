# Building the mobile ARM64 fork

This directory contains everything needed to reproduce the binary changes:

- `PatchAnubis.java` — rewrites the official jar (native selection, signature removal, build-check bypass).
- `MobileNativeBootstrap.java` — Fabric `preLaunch` entrypoint that selects the ARM64 ImGui native.
- `PreLaunchEntrypoint.java` — compile-time stub for the Fabric interface.
- `imgui-jni-src-v1.90.0.tar.gz` — generated JNI wrapper sources for imgui-java v1.90.0.
- `build-imgui-android.sh` — builds `libimgui-java64-arm64.so` with Android NDK r27b.
- `build-jar.sh` — applies `PatchAnubis` to an official jar.

## Prerequisites

- Linux x86-64 (the NDK download is the Linux package).
- JDK 17 or newer (`javac`, `java`).
- `bash`, `curl`, `unzip`, `tar`, `sha256sum`.
- About 2 GB free disk space and 2 GB RAM.
- The official `Anubis Client 1.0.jar` with SHA-256:

  ```
  e60968d360d57e8cfcd68bb127f6f56c7801ddebcff331827102596a209b15f1
  ```

  If your jar has a different hash, it is a different build and the patch may
  fail or produce a mismatched fork.

## 1. Build the ARM64 ImGui native

```bash
cd build
chmod +x build-imgui-android.sh build-jar.sh
./build-imgui-android.sh
```

The script:

1. Extracts the bundled `imgui-jni-src-v1.90.0.tar.gz`. If the tarball is
   missing, it clones `SpaiR/imgui-java` at tag `v1.90.0` with submodules and
   runs `./gradlew imgui-binding:generateLibs -Denvs=linuxarm64 -Dlocal` to
   generate the wrappers. (The Gradle task's own native compile step may fail;
   only the generated `build/jni` sources are used.)
2. Downloads Android NDK r27b if needed (~635 MB).
3. Changes `JNI_VERSION_1_8` to `JNI_VERSION_1_6` in `jni_jvm.cpp` because
   Android's `jni.h` does not define 1.8.
4. Compiles all 66 translation units with
   `aarch64-linux-android21-clang++ -O1 -fvisibility=hidden`.
5. Links with `-static-libstdc++ -Wl,-z,max-page-size=16384` and strips the
   result.

Output: `build/libimgui-java64-arm64.so`.

Notes:

- The build is serial to keep memory use predictable. You can change `-O1` to
  `-O2` for a slightly faster native, at the cost of more RAM during compile.
- API 21 is the minimum. The resulting ELF also has 16 KB `LOAD` alignment for
  newer Android devices.
- If you use a different NDK, keep the `aarch64-linux-android21-clang++`
  compiler and the same flags.

## 2. Build the patched jar

```bash
./build-jar.sh "/path/to/Anubis Client 1.0.jar"
```

This downloads ASM 9.7.1, compiles the bootstrap and patcher, and writes the
output next to the `build/` directory (or to the path passed as the third
argument):

```
Anubis Client 1.0 Mobile ARM64.jar
```

The patcher performs four changes:

1. Adds the ARM64 native next to the original x86-64 native in
   `META-INF/jars/imgui-java-natives-linux-1.90.0.jar`.
2. Adds `net/anubis/client/mobile/MobileNativeBootstrap.class` and appends it to
   the `preLaunch` entrypoint list in `fabric.mod.json`.
3. Removes `META-INF/ANUBIS.SF`, `META-INF/ANUBIS.EC`, and all per-entry
   signature digests.
4. Replaces `OfficialBuild.check()`, `stopIfModified()`, and `state()` so the
   modified jar is not stopped by the original anti-tamper code.

The manifest's other attributes (including the `Fabric-Loom-*` metadata) are
preserved. The original x86-64 native and the macOS/Windows natives are kept, so
the same jar still works on desktop x86-64.

## 3. Verify

```bash
unzip -t "Anubis Client 1.0 Mobile ARM64.jar"
unzip -p "Anubis Client 1.0 Mobile ARM64.jar" \
  META-INF/jars/imgui-java-natives-linux-1.90.0.jar > /tmp/natives.jar
unzip -l /tmp/natives.jar | grep imgui-java64
```

Expected native entries:

```
io/imgui/java/native-bin/libimgui-java64.so          (x86-64, original)
io/imgui/java/native-bin/libimgui-java64-arm64.so    (AArch64, new)
```

Check the ARM64 ELF:

```bash
unzip -p /tmp/natives.jar io/imgui/java/native-bin/libimgui-java64-arm64.so > /tmp/arm64.so
file /tmp/arm64.so
# ELF 64-bit LSB shared object, ARM aarch64, ... for Android 21 ...
```

Desktop smoke test (optional, requires the original desktop natives):

```bash
unzip -p "Anubis Client 1.0 Mobile ARM64.jar" \
  META-INF/jars/imgui-java-binding-1.90.0.jar > /tmp/binding.jar
cat > /tmp/TestImGui.java <<'EOF'
public class TestImGui {
    public static void main(String[] args) {
        System.out.println("ImGui version: " + imgui.ImGui.getVersion());
    }
}
EOF
javac -cp /tmp/binding.jar /tmp/TestImGui.java
java -cp /tmp:/tmp/binding.jar:/tmp/natives.jar TestImGui
# ImGui version: 1.90.9
```

## License

The Anubis fork and these scripts are GPL-3.0-only, matching the original
project's `fabric.mod.json`. The imgui-java and Dear ImGui sources are MIT; see
`licenses/` and the headers in the JNI source tarball.
