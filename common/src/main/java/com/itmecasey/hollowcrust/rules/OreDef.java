package com.itmecasey.hollowcrust.rules;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * One datapack ore, from {@code data/<namespace>/hollow_crust/ores/<name>.json}: what it drops, how it looks, how hard it is
 * and where it grows.
 */
public record OreDef(String oreId, String drop, String dropTag, int tint, int mask, double hardnessBonus, int toolTier,
        List<Spawn> spawns) {
    /** The vein masks, in the order of the block's mask property. */
    public static final List<String> MASKS = List.of("nuggets", "metallic_streaks", "crystalline_shards", "central_cluster",
            "dusty_flecks", "rich_seam");
    public static final List<String> STRATA = List.of("fractured_limestone", "columnar_basalt", "thermal_gneiss", "compressed_slag",
            "core_obsidian");

    /** Veins of up to {@code veinSize} blocks, {@code weight} tries per chunk, in one layer between two heights. */
    public record Spawn(String stratum, int minY, int maxY, int weight, int veinSize, double yield) {
    }

    /** Reads one ore file. Throws {@link IllegalArgumentException} with the reason when it is not usable. */
    public static OreDef parse(JsonObject json) {
        String oreId = text(json, "ore_id", null);
        String drop = text(json, "target_drop", "");
        String tag = text(json, "target_drop_tag_fallback", "");
        if (drop.isEmpty() && tag.isEmpty()) {
            throw new IllegalArgumentException("needs target_drop or target_drop_tag_fallback");
        }
        String hex = text(json, "tint_hex", "#C0C0C0");
        if (!hex.matches("#[0-9a-fA-F]{6}")) {
            throw new IllegalArgumentException("tint_hex must look like #A9C8D9, not " + hex);
        }
        String maskPath = text(json, "vein_mask", "nuggets");
        int mask = MASKS.indexOf(maskPath.substring(maskPath.lastIndexOf('/') + 1).toLowerCase(Locale.ROOT));
        if (mask < 0) {
            throw new IllegalArgumentException("unknown vein_mask " + maskPath);
        }
        int tier = (int) number(json, "required_tool_tier", 1);
        double hardness = number(json, "hardness_bonus", 1.0);
        if (tier < 0 || tier > 3 || hardness < 0) {
            throw new IllegalArgumentException("required_tool_tier is 0 to 3 and hardness_bonus is not negative");
        }
        List<Spawn> spawns = new ArrayList<>();
        if (!json.has("spawns") || !json.get("spawns").isJsonArray()) {
            throw new IllegalArgumentException("needs a spawns list");
        }
        for (JsonElement element : json.getAsJsonArray("spawns")) {
            JsonObject s = element.getAsJsonObject();
            String stratum = text(s, "stratum", null);
            if (!STRATA.contains(stratum)) {
                throw new IllegalArgumentException("unknown stratum " + stratum);
            }
            int min = (int) number(s, "min_y", Depth.BOTTOM);
            int max = (int) number(s, "max_y", Depth.TOP);
            int weight = (int) number(s, "weight", 8);
            int size = (int) number(s, "vein_size", 6);
            double yield = number(s, "yield_multiplier", 1.0);
            if (min >= max || weight < 0 || weight > 128 || size < 1 || size > 32 || yield <= 0 || yield > 16) {
                throw new IllegalArgumentException("spawn in " + stratum + " has values out of range");
            }
            spawns.add(new Spawn(stratum, min, max, weight, size, yield));
        }
        return new OreDef(oreId, drop, tag.startsWith("#") ? tag.substring(1) : tag, Integer.parseInt(hex.substring(1), 16), mask,
                hardness, tier, List.copyOf(spawns));
    }

    /** "mekanism:osmium" is shown as "Osmium Ore". */
    public String displayName() {
        StringBuilder out = new StringBuilder();
        for (String word : oreId.substring(oreId.indexOf(':') + 1).split("[_/]")) {
            if (!word.isEmpty()) {
                out.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1)).append(' ');
            }
        }
        return out.append("Ore").toString();
    }

    private static String text(JsonObject json, String key, String fallback) {
        if (json.has(key) && json.get(key).isJsonPrimitive()) {
            return json.get(key).getAsString();
        }
        if (fallback == null) {
            throw new IllegalArgumentException("needs " + key);
        }
        return fallback;
    }

    private static double number(JsonObject json, String key, double fallback) {
        return json.has(key) && json.get(key).isJsonPrimitive() ? json.get(key).getAsDouble() : fallback;
    }
}
