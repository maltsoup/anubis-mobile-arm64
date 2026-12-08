import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.*;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.jar.*;

/**
 * Builds a universal (desktop + Android ARM64) variant of the Anubis 1.0 Fabric jar.
 *
 * Changes:
 *  - Keeps the original Linux x86-64 ImGui native.
 *  - Adds an Android ARM64 ImGui native built from imgui-java v1.90.0 sources.
 *  - Adds a preLaunch entrypoint that points imgui-java at the ARM64 native on
 *    Linux/Android aarch64, leaving desktop behaviour unchanged.
 *  - Removes the jar signature (the fork is not signed by the original key).
 *  - Disables the "modified jar" kill switch and its title-screen banner.
 *
 * Usage:
 *   java -cp asm-9.7.1.jar:asm-tree-9.7.1.jar PatchAnubis \
 *        <in.jar> <out.jar> <libimgui-java64-arm64.so> <MobileNativeBootstrap.class>
 */
public final class PatchAnubis {
    private static final String NATIVES_JAR = "META-INF/jars/imgui-java-natives-linux-1.90.0.jar";
    private static final String NATIVE_X86 = "io/imgui/java/native-bin/libimgui-java64.so";
    private static final String NATIVE_ARM = "io/imgui/java/native-bin/libimgui-java64-arm64.so";
    private static final String OFFICIAL_BUILD = "net/anubis/client/security/OfficialBuild.class";
    private static final String STATE = "net/anubis/client/security/OfficialBuild$State";
    private static final String RESULT = "net/anubis/client/security/OfficialBuild$Result";
    private static final String BOOTSTRAP = "net/anubis/client/mobile/MobileNativeBootstrap.class";
    private static final String FABRIC_JSON = "fabric.mod.json";

    public static void main(String[] args) throws Exception {
        if (args.length != 4) {
            System.err.println("usage: PatchAnubis <in.jar> <out.jar> <libimgui-java64-arm64.so> <MobileNativeBootstrap.class>");
            System.exit(2);
        }
        Path in = Paths.get(args[0]);
        Path out = Paths.get(args[1]);
        byte[] arm64 = Files.readAllBytes(Paths.get(args[2]));
        byte[] bootstrap = Files.readAllBytes(Paths.get(args[3]));

        Map<String, byte[]> entries = new LinkedHashMap<>();
        Manifest originalManifest;
        try (JarFile jar = new JarFile(in.toFile(), false)) {
            originalManifest = jar.getManifest();
            Enumeration<JarEntry> e = jar.entries();
            while (e.hasMoreElements()) {
                JarEntry je = e.nextElement();
                String name = je.getName();
                if (je.isDirectory()) {
                    entries.put(name, new byte[0]);
                    continue;
                }
                if (isSignature(name)) {
                    continue;
                }
                try (InputStream is = jar.getInputStream(je)) {
                    entries.put(name, is.readAllBytes());
                }
            }
        }

        if (!entries.containsKey(NATIVES_JAR)) {
            throw new IllegalStateException("missing " + NATIVES_JAR);
        }
        entries.put(NATIVES_JAR, rebuildNativesJar(entries.get(NATIVES_JAR), arm64));

        if (!entries.containsKey(OFFICIAL_BUILD)) {
            throw new IllegalStateException("missing " + OFFICIAL_BUILD);
        }
        entries.put(OFFICIAL_BUILD, patchOfficialBuild(entries.get(OFFICIAL_BUILD)));

        if (!entries.containsKey(FABRIC_JSON)) {
            throw new IllegalStateException("missing " + FABRIC_JSON);
        }
        entries.put(FABRIC_JSON, addPreLaunchEntrypoint(entries.get(FABRIC_JSON)));

        entries.put(BOOTSTRAP, bootstrap);

        Manifest manifest = copyManifest(originalManifest);
        manifest.getMainAttributes().putValue("Anubis-Mobile-Fork", "arm64");
        manifest.getMainAttributes().putValue("Anubis-Mobile-Fork-License", "GPL-3.0-only");

        Files.createDirectories(out.toAbsolutePath().getParent());
        try (OutputStream fos = Files.newOutputStream(out);
             JarOutputStream jos = new JarOutputStream(fos)) {
            JarEntry manifestEntry = new JarEntry("META-INF/MANIFEST.MF");
            manifestEntry.setTime(0L);
            jos.putNextEntry(manifestEntry);
            manifest.write(jos);
            jos.closeEntry();
            for (Map.Entry<String, byte[]> entry : entries.entrySet()) {
                String name = entry.getKey();
                if (name.equalsIgnoreCase("META-INF/MANIFEST.MF")) {
                    continue;
                }
                JarEntry je = new JarEntry(name);
                je.setTime(0L);
                jos.putNextEntry(je);
                if (!je.isDirectory()) {
                    jos.write(entry.getValue());
                }
                jos.closeEntry();
            }
        }
        System.out.println("wrote " + out + " (" + Files.size(out) + " bytes)");
    }

    private static boolean isSignature(String name) {
        String upper = name.toUpperCase(Locale.ROOT);
        if (!upper.startsWith("META-INF/")) return false;
        return upper.endsWith(".SF") || upper.endsWith(".RSA") || upper.endsWith(".DSA")
                || upper.endsWith(".EC") || upper.startsWith("META-INF/SIG-");
    }

    private static Manifest copyManifest(Manifest original) {
        Manifest manifest = new Manifest();
        Attributes main = manifest.getMainAttributes();
        main.put(Attributes.Name.MANIFEST_VERSION, "1.0");
        if (original != null) {
            for (Map.Entry<Object, Object> e : original.getMainAttributes().entrySet()) {
                String key = e.getKey().toString();
                String lower = key.toLowerCase(Locale.ROOT);
                if (lower.contains("digest") || lower.contains("signature") || lower.equals("magic")) {
                    continue;
                }
                if (lower.equals("manifest-version")) {
                    continue;
                }
                main.putValue(key, e.getValue().toString());
            }
        }
        return manifest;
    }

    private static byte[] rebuildNativesJar(byte[] original, byte[] arm64) throws IOException {
        Map<String, byte[]> outEntries = new LinkedHashMap<>();
        Manifest manifest;
        try (JarInputStream jis = new JarInputStream(new ByteArrayInputStream(original))) {
            manifest = jis.getManifest();
            JarEntry je;
            while ((je = jis.getNextJarEntry()) != null) {
                if (je.isDirectory()) {
                    outEntries.put(je.getName(), new byte[0]);
                    continue;
                }
                outEntries.put(je.getName(), jis.readAllBytes());
            }
        }
        if (manifest == null) {
            manifest = new Manifest();
            manifest.getMainAttributes().put(Attributes.Name.MANIFEST_VERSION, "1.0");
        }
        if (!outEntries.containsKey(NATIVE_X86)) {
            throw new IllegalStateException("missing " + NATIVE_X86 + " in " + NATIVES_JAR);
        }
        outEntries.put(NATIVE_ARM, arm64);

        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        try (JarOutputStream jos = new JarOutputStream(bos)) {
            JarEntry manifestEntry = new JarEntry("META-INF/MANIFEST.MF");
            manifestEntry.setTime(0L);
            jos.putNextEntry(manifestEntry);
            manifest.write(jos);
            jos.closeEntry();
            for (Map.Entry<String, byte[]> entry : outEntries.entrySet()) {
                String name = entry.getKey();
                if (name.equalsIgnoreCase("META-INF/MANIFEST.MF")) continue;
                JarEntry je = new JarEntry(name);
                je.setTime(0L);
                jos.putNextEntry(je);
                if (!je.isDirectory()) jos.write(entry.getValue());
                jos.closeEntry();
            }
        }
        return bos.toByteArray();
    }

    private static byte[] addPreLaunchEntrypoint(byte[] jsonBytes) {
        String json = new String(jsonBytes, StandardCharsets.UTF_8);
        String entry = "\"net.anubis.client.mobile.MobileNativeBootstrap\"";
        int key = json.indexOf("\"preLaunch\"");
        if (key < 0) {
            throw new IllegalStateException("fabric.mod.json has no preLaunch entrypoint");
        }
        int open = json.indexOf('[', key);
        int close = json.indexOf(']', open);
        if (open < 0 || close < 0) {
            throw new IllegalStateException("malformed preLaunch entrypoint array");
        }
        String array = json.substring(open + 1, close).trim();
        if (array.contains(entry)) {
            return jsonBytes;
        }
        String replacement = array.isEmpty() ? entry : array + ", " + entry;
        String patched = json.substring(0, open + 1) + replacement + json.substring(close);
        return patched.getBytes(StandardCharsets.UTF_8);
    }

    private static byte[] patchOfficialBuild(byte[] classBytes) {
        ClassNode cn = new ClassNode();
        new ClassReader(classBytes).accept(cn, 0);

        boolean checkPatched = false;
        boolean stopPatched = false;
        boolean statePatched = false;
        for (MethodNode mn : cn.methods) {
            if (mn.name.equals("check") && mn.desc.equals("()L" + RESULT + ";")) {
                mn.instructions = new InsnList();
                mn.instructions.add(new TypeInsnNode(Opcodes.NEW, RESULT));
                mn.instructions.add(new InsnNode(Opcodes.DUP));
                mn.instructions.add(new FieldInsnNode(Opcodes.GETSTATIC, STATE, "NOT_CHECKED", "L" + STATE + ";"));
                mn.instructions.add(new LdcInsnNode("mobile ARM64 fork"));
                mn.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, RESULT, "<init>",
                        "(L" + STATE + ";Ljava/lang/String;)V", false));
                mn.instructions.add(new InsnNode(Opcodes.ARETURN));
                mn.tryCatchBlocks = new ArrayList<>();
                mn.localVariables = null;
                mn.maxStack = 4;
                mn.maxLocals = 0;
                checkPatched = true;
            } else if (mn.name.equals("stopIfModified") && mn.desc.equals("()V")) {
                mn.instructions = new InsnList();
                mn.instructions.add(new InsnNode(Opcodes.RETURN));
                mn.tryCatchBlocks = new ArrayList<>();
                mn.localVariables = null;
                mn.maxStack = 0;
                mn.maxLocals = 0;
                stopPatched = true;
            } else if (mn.name.equals("state") && mn.desc.equals("()L" + STATE + ";")) {
                mn.instructions = new InsnList();
                mn.instructions.add(new FieldInsnNode(Opcodes.GETSTATIC, STATE, "NOT_CHECKED", "L" + STATE + ";"));
                mn.instructions.add(new InsnNode(Opcodes.ARETURN));
                mn.tryCatchBlocks = new ArrayList<>();
                mn.localVariables = null;
                mn.maxStack = 1;
                mn.maxLocals = 0;
                statePatched = true;
            }
        }
        if (!checkPatched || !stopPatched || !statePatched) {
            throw new IllegalStateException("could not find build-check methods (check=" + checkPatched
                    + ", stop=" + stopPatched + ", state=" + statePatched + ")");
        }

        ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        cn.accept(cw);
        return cw.toByteArray();
    }
}
