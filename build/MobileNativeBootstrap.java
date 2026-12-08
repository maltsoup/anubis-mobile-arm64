package net.anubis.client.mobile;

import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint;

/**
 * Selects the Android ARM64 imgui-java native before ImGui's static initializer runs.
 * On desktop systems this does nothing, so the original natives keep being used.
 */
public final class MobileNativeBootstrap implements PreLaunchEntrypoint {
    @Override
    public void onPreLaunch() {
        String os = System.getProperty("os.name", "").toLowerCase();
        String arch = System.getProperty("os.arch", "").toLowerCase();
        boolean linuxLike = os.contains("linux") || os.contains("android");
        boolean arm64 = arch.contains("aarch64") || arch.contains("arm64") || arch.contains("armv8");
        if (linuxLike && arm64) {
            System.setProperty("imgui.library.name", "libimgui-java64-arm64.so");
        }
    }
}
