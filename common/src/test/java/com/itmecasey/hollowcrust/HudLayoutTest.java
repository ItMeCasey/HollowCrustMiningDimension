package com.itmecasey.hollowcrust;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.itmecasey.hollowcrust.rules.HudLayout;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class HudLayoutTest {
    @Test
    void savesAndLoadsPositionAndOrientation(@TempDir Path dir) {
        HudLayout layout = new HudLayout();
        layout.x = 120;
        layout.y = 48;
        layout.vertical = false;
        layout.save(dir.resolve("config/hud.json"));
        HudLayout loaded = HudLayout.load(dir.resolve("config/hud.json"));
        assertEquals(120, loaded.x);
        assertEquals(48, loaded.y);
        assertFalse(loaded.vertical);
    }

    @Test
    void missingOrDamagedFilesGiveTheDefaults(@TempDir Path dir) throws Exception {
        assertEquals(HudLayout.DEFAULT_X, HudLayout.load(dir.resolve("none.json")).x);
        Path bad = dir.resolve("bad.json");
        Files.writeString(bad, "{ not json");
        HudLayout loaded = HudLayout.load(bad);
        assertEquals(HudLayout.DEFAULT_Y, loaded.y);
        assertTrue(loaded.vertical);
    }

    @Test
    void clampKeepsTheWindowOnScreen() {
        HudLayout layout = new HudLayout();
        layout.x = 900;
        layout.y = -5;
        layout.clamp(800, 450, 100, 120);
        assertEquals(700, layout.x);
        assertEquals(0, layout.y);
    }
}
