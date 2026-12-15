package com.itmecasey.hollowcrust.script;

import com.google.gson.JsonParser;
import com.itmecasey.hollowcrust.OreTable;
import com.itmecasey.hollowcrust.Survival;
import com.itmecasey.hollowcrust.rules.Depth;
import com.itmecasey.hollowcrust.rules.OreDef;
import com.itmecasey.hollowcrust.rules.Vitals;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.server.level.ServerPlayer;

/** The {@code HollowCrust} global scripts see. */
public final class HollowCrustApi {
    public boolean on(String event, Consumer<Map<String, Object>> listener) {
        return ScriptEvents.on(event, listener);
    }

    /** The layer at a height, such as "columnar_basalt". */
    public String layer(double y) {
        return Depth.layer(y);
    }

    /** How bright a light of this level burns at this height in the Hollow Crust. */
    public int lightAt(int level, int y) {
        return Depth.dim(level, y);
    }

    public Map<String, Object> vitals(ServerPlayer player) {
        Vitals v = Survival.vitals(player);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("air", v.air);
        out.put("heat", v.heat);
        out.put("pressure", v.pressure);
        out.put("filter", v.filter);
        out.put("coolant", v.coolant);
        out.put("cell", v.cell);
        return out;
    }

    /** Sets "air", "heat" or "pressure" in percent. Returns false for another name. */
    public boolean set(ServerPlayer player, String name, double value) {
        Vitals v = Survival.vitals(player);
        double clamped = Math.max(0, Math.min(Vitals.FULL, value));
        switch (name) {
            case "air" -> v.air = clamped;
            case "heat" -> v.heat = clamped;
            case "pressure" -> v.pressure = clamped;
            default -> {
                return false;
            }
        }
        return true;
    }

    /** The ids of the ores in play. */
    public List<String> ores() {
        List<String> out = new ArrayList<>();
        OreTable.rows().forEach(row -> out.add(row.id()));
        return out;
    }

    /** Adds or replaces an ore; the argument is the same JSON as a datapack ore file. */
    public boolean addOre(String json) {
        try {
            OreTable.add(OreDef.parse(JsonParser.parseString(json).getAsJsonObject()));
            return true;
        } catch (RuntimeException e) {
            com.itmecasey.hollowcrust.ModContent.LOGGER.warn("addOre: {}", e.getMessage());
            return false;
        }
    }

    public void removeOre(String id) {
        OreTable.remove(id);
    }
}
