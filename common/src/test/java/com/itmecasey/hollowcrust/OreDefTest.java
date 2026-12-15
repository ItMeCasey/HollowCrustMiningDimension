package com.itmecasey.hollowcrust;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.itmecasey.hollowcrust.rules.OreDef;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class OreDefTest {
    private static final String OSMIUM = """
            {"ore_id": "mekanism:osmium", "target_drop": "mekanism:raw_osmium",
             "target_drop_tag_fallback": "#c:raw_materials/osmium", "tint_hex": "#A9C8D9",
             "vein_mask": "hollow_crust:block/ore_mask/metallic_streaks", "hardness_bonus": 1.5, "required_tool_tier": 2,
             "spawns": [{"stratum": "columnar_basalt", "min_y": 0, "max_y": 256, "weight": 18, "vein_size": 9,
                         "yield_multiplier": 1.5}]}""";

    private static JsonObject json(String text) {
        return JsonParser.parseString(text).getAsJsonObject();
    }

    @Test
    void readsTheDesignExample() {
        OreDef def = OreDef.parse(json(OSMIUM));
        assertEquals("c:raw_materials/osmium", def.dropTag());
        assertEquals(0xA9C8D9, def.tint());
        assertEquals(1, def.mask());
        assertEquals(1.5, def.hardnessBonus());
        assertEquals(2, def.toolTier());
        assertEquals("Osmium Ore", def.displayName());
        assertEquals(9, def.spawns().get(0).veinSize());
    }

    @Test
    void refusesBrokenFiles() {
        assertThrows(IllegalArgumentException.class, () -> OreDef.parse(json("{}")));
        assertThrows(IllegalArgumentException.class, () -> OreDef.parse(json(OSMIUM.replace("#A9C8D9", "blue"))));
        assertThrows(IllegalArgumentException.class, () -> OreDef.parse(json(OSMIUM.replace("columnar_basalt", "cheese"))));
        assertThrows(IllegalArgumentException.class, () -> OreDef.parse(json(OSMIUM.replace("\"vein_size\": 9", "\"vein_size\": 90"))));
    }

    @Test
    void everyShippedOreFileReads() throws IOException {
        Path dir = Path.of("../common/src/main/resources/data/hollowcrust/hollow_crust/ores");
        try (Stream<Path> files = Files.list(dir)) {
            var all = files.toList();
            assertTrue(all.size() >= 12, "ores: " + all.size());
            assertTrue(all.size() <= 32);
            for (Path file : all) {
                OreDef.parse(json(Files.readString(file)));
            }
        }
    }
}
