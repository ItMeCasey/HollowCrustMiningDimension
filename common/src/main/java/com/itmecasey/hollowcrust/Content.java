package com.itmecasey.hollowcrust;

import java.util.ArrayList;
import java.util.List;

/** The names of everything the mod adds. scripts/make_data.py holds the same lists; the self test checks they agree. */
public final class Content {
    public static final String MODID = "hollowcrust";

    public static final List<String> STRATA = List.of("fractured_limestone", "columnar_basalt", "thermal_gneiss", "compressed_slag",
            "core_obsidian");

    /** Full cube blocks that belong to one stratum and have no shape variants. */
    public static final List<String> SIGNATURE_CUBES = List.of("carved_fossil", "limestone_shingles", "mortar_trim", "hex_tile",
            "basalt_grating", "reinforced_shaft_lining", "gneiss_vent", "copper_inlaid_gneiss", "heat_shielded_gneiss_bricks",
            "riveted_plating", "caution_trim", "catwalk_mesh", "fissured_glass", "void_polished_tiles");

    public static final String CORE_PILLAR = "reinforced_core_pillar";

    public static final List<String> ARMOR_SETS = List.of("surveyor", "respirator", "thermal", "abyssal");

    /** Helmet, chest, legs and boots of each set, in that order. */
    public static final List<List<String>> ARMOR_PARTS = List.of(List.of("helmet", "harness", "trousers", "boots"),
            List.of("mask", "coat", "trousers", "boots"), List.of("hood", "jacket", "trousers", "boots"),
            List.of("helm", "frame", "greaves", "boots"));

    public static final List<String> TOOL_ITEMS = List.of("flare_gun", "flare_shell", "cable_spool", "scaffolding_tool",
            "clean_filter", "clogged_filter", "coolant_pack", "pressure_tank", "mining_hammer", "bulkhead_key", "depth_gauge",
            "explosive_charge", "pressure_cell");

    /** Sound events, matching assets/hollowcrust/sounds.json. The breathing waits for the air supply to be built. */
    public static final List<String> SOUNDS = List.of("breathing.light", "breathing.heavy", "breathing.ragged", "breathing.choking",
            "breathing.refill", "cage.gate", "cage.winch", "cage.rattle", "cage.creak", "cage.arrive");

    /** Top Camp: feet height, the half width of the central shaft (the Maw) and of the cavern, and where the cage stands. */
    public static final int CAMP_Y = 440;
    public static final int MAW = 12;
    public static final int CAMP = 30;
    public static final int CAGE_Z = 22;

    private Content() {
    }

    /** The plain cube of a stratum and its brick and polished forms, each of which has stairs, a slab and a wall. */
    public static List<String> shapedBases(String stratum) {
        return List.of("cobbled_" + stratum, "polished_" + stratum, stratum + "_bricks");
    }

    /** stairs, slab and wall ids of a shaped base: "x_bricks" becomes "x_brick_stairs", as vanilla names them. */
    public static List<String> shapes(String base) {
        String stem = base.endsWith("_bricks") ? base.substring(0, base.length() - 1) : base;
        return List.of(stem + "_stairs", stem + "_slab", stem + "_wall");
    }

    public static List<String> family(String stratum) {
        List<String> out = new ArrayList<>();
        out.add(stratum);
        for (String base : shapedBases(stratum)) {
            out.add(base);
            out.addAll(shapes(base));
        }
        out.add("cracked_" + stratum + "_bricks");
        out.add("chiseled_" + stratum);
        out.add(stratum + "_pillar");
        out.add(stratum + "_button");
        out.add(stratum + "_pressure_plate");
        return out;
    }
}
