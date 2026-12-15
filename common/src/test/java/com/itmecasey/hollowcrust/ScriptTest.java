package com.itmecasey.hollowcrust;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.itmecasey.hollowcrust.script.KubeJsBridge;
import com.itmecasey.hollowcrust.script.ScriptEvents;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ScriptTest {
    @Test
    void eventsReachListenersAndSurviveBrokenOnes() {
        ScriptEvents.clear();
        List<Object> seen = new ArrayList<>();
        assertTrue(ScriptEvents.on("arrive", e -> {
            throw new IllegalStateException("broken script");
        }));
        assertTrue(ScriptEvents.on("arrive", e -> seen.add(e.get("player"))));
        assertFalse(ScriptEvents.on("teleport", e -> { }));
        ScriptEvents.post("arrive", Map.of("player", "Alex"));
        ScriptEvents.post("return", Map.of("player", "Steve"));
        assertEquals(List.of("Alex"), seen);
        ScriptEvents.clear();
        ScriptEvents.post("arrive", Map.of("player", "Alex"));
        assertEquals(1, seen.size());
    }

    @Test
    void kubeJsHelperIsWrittenOnceAndOnlyWithKubeJs(@TempDir Path dir) throws IOException {
        assertFalse(KubeJsBridge.present());
        assertFalse(KubeJsBridge.install(dir));
        assertFalse(Files.exists(dir.resolve("kubejs")));
        assertTrue(KubeJsBridge.writeHelper(dir));
        Path file = dir.resolve("kubejs/startup_scripts/hollowcrust.js");
        assertTrue(Files.readString(file).contains("global.HollowCrust"));
        Files.writeString(file, "// mine\n");
        assertTrue(KubeJsBridge.writeHelper(dir));
        assertEquals("// mine\n", Files.readString(file));
    }
}
