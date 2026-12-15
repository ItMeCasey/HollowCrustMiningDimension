package com.itmecasey.hollowcrust.script;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.logging.Logger;

/**
 * KubeJS support without a compile-time dependency on any KubeJS version: scripts reach the API through KubeJS's own
 * {@code Java.loadClass}. When KubeJS is installed, a small startup script is written once that puts the API in
 * {@code global.HollowCrust}. An existing file is never overwritten.
 */
public final class KubeJsBridge {
    private static final Logger LOG = Logger.getLogger("hollowcrust");

    static final String SCRIPT = "// Written by Hollow Crust. An existing file is never overwritten.\n"
            + "// Use global.HollowCrust from any script: global.HollowCrust.on('arrive', e => console.log(e.get('player')))\n"
            + "global.HollowCrust = Java.loadClass('com.itmecasey.hollowcrust.script.Bridges').API\n";

    private KubeJsBridge() {
    }

    /** True when a KubeJS class is visible. */
    public static boolean present() {
        for (String name : new String[] {"dev.latvian.mods.kubejs.KubeJS", "dev.latvian.mods.kubejs.KubeJSPlugin"}) {
            try {
                Class.forName(name, false, KubeJsBridge.class.getClassLoader());
                return true;
            } catch (ClassNotFoundException | LinkageError e) {
                // try the next name
            }
        }
        return false;
    }

    public static boolean install(Path gameDir) {
        return present() && writeHelper(gameDir);
    }

    /** Writes the helper script if it is missing. Returns whether the file exists afterwards. */
    public static boolean writeHelper(Path gameDir) {
        Path file = gameDir.resolve("kubejs").resolve("startup_scripts").resolve("hollowcrust.js");
        try {
            if (Files.exists(file)) {
                return Files.isRegularFile(file);
            }
            Files.createDirectories(file.getParent());
            Files.writeString(file, SCRIPT, StandardCharsets.UTF_8, StandardOpenOption.CREATE_NEW);
        } catch (FileAlreadyExistsException e) {
            return Files.isRegularFile(file);
        } catch (IOException e) {
            LOG.warning("HollowCrust: could not write the KubeJS helper script: " + e);
            return false;
        }
        return true;
    }
}
