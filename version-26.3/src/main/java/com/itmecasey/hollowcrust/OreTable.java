package com.itmecasey.hollowcrust;

import com.itmecasey.hollowcrust.rules.OreDef;
import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Set;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/**
 * The ores in play. The server reads the datapack files, drops those whose item does not exist, and gives each a slot that
 * the world remembers, so blocks already placed stay what they were. Clients get the rows they need to draw and name them.
 */
public final class OreTable {
    public static final int SLOTS = 32;

    /** What both sides need to know about a slot. */
    public record Row(int slot, String id, String name, int tint, int tier, float hardness, String drop, List<OreDef.Spawn> spawns) {
    }

    /** What the server also knows: the definition and the item it drops. */
    public record Entry(Row row, OreDef def, Item drop) {
    }

    private static volatile List<OreDef> loaded = List.of();
    private static volatile Map<Integer, Entry> entries = Map.of();
    private static volatile Map<Integer, Row> rows = Map.of();

    private OreTable() {
    }

    public static Row row(int slot) {
        return rows.get(slot);
    }

    public static Entry entry(int slot) {
        return entries.get(slot);
    }

    public static Map<Integer, Entry> entries() {
        return entries;
    }

    public static Collection<Row> rows() {
        return rows.values();
    }

    /** The client's copy, from the server. */
    public static void receive(List<Row> fresh) {
        Map<Integer, Row> map = new HashMap<>();
        fresh.forEach(r -> map.put(r.slot(), r));
        rows = Map.copyOf(map);
    }

    /** From the datapack reload: every file that parsed. */
    public static void load(List<OreDef> defs) {
        loaded = List.copyOf(defs);
    }

    private static final Map<String, OreDef> SCRIPTED = new LinkedHashMap<>();
    private static final Set<String> REMOVED = new HashSet<>();
    private static MinecraftServer running;

    /** A script's ore; it replaces a datapack ore with the same id. */
    public static synchronized void add(OreDef def) {
        SCRIPTED.put(def.oreId(), def);
        REMOVED.remove(def.oreId());
        refresh();
    }

    public static synchronized void remove(String oreId) {
        SCRIPTED.remove(oreId);
        REMOVED.add(oreId);
        refresh();
    }

    /** At a script reload: what the old scripts added or removed is forgotten. */
    public static synchronized void clearScripted() {
        SCRIPTED.clear();
        REMOVED.clear();
    }

    private static void refresh() {
        if (running != null && running.isSameThread()) {
            resolve(running);
            var packet = new ClientboundCustomPayloadPacket(OreTablePayload.current());
            running.getPlayerList().getPlayers().forEach(player -> player.connection.send(packet));
        }
    }

    /** At server stop. */
    public static void stopped() {
        running = null;
    }

    /** Once tags are bound: matches definitions to items and slots. */
    public static void resolve(MinecraftServer server) {
        running = server;
        Slots slots = server.overworld().getDataStorage().computeIfAbsent(Slots.TYPE);
        Map<Integer, Entry> found = new HashMap<>();
        Map<String, OreDef> all = new LinkedHashMap<>();
        loaded.forEach(def -> all.put(def.oreId(), def));
        synchronized (OreTable.class) {
            all.putAll(SCRIPTED);
            all.keySet().removeAll(REMOVED);
        }
        List<OreDef> sorted = new ArrayList<>(all.values());
        sorted.sort(Comparator.comparing(OreDef::oreId));
        for (OreDef def : sorted) {
            Item drop = drop(def);
            if (drop == null) {
                continue;
            }
            int slot = slots.slot(def.oreId());
            if (slot < 0) {
                ModContent.LOGGER.warn("No room for ore {}: the world already knows {} ores", def.oreId(), SLOTS);
                continue;
            }
            Row row = new Row(slot, def.oreId(), def.displayName(), def.tint(), def.toolTier(), (float) def.hardnessBonus(),
                    BuiltInRegistries.ITEM.getKey(drop).toString(), def.spawns());
            found.put(slot, new Entry(row, def, drop));
        }
        entries = Map.copyOf(found);
        Map<Integer, Row> map = new HashMap<>();
        found.forEach((slot, e) -> map.put(slot, e.row()));
        rows = Map.copyOf(map);
    }

    /** The named item if it exists, else the first item of the fallback tag, else nothing. */
    private static Item drop(OreDef def) {
        Identifier id = def.drop().isEmpty() ? null : Identifier.tryParse(def.drop());
        if (id != null && BuiltInRegistries.ITEM.containsKey(id)) {
            return BuiltInRegistries.ITEM.getValue(id);
        }
        Identifier tag = def.dropTag().isEmpty() ? null : Identifier.tryParse(def.dropTag());
        if (tag != null) {
            for (var holder : BuiltInRegistries.ITEM.getTagOrEmpty(TagKey.create(Registries.ITEM, tag))) {
                return holder.value();
            }
        }
        return null;
    }

    /** Which ore has which slot in this world. */
    public static final class Slots extends SavedData {
        static final SavedDataType<Slots> TYPE = new SavedDataType<>(ModContent.id("ore_slots"), Slots::new,
                Codec.STRING.listOf().xmap(Slots::new, s -> s.ids));
        private final List<String> ids;

        private Slots() {
            this(List.of());
        }

        private Slots(List<String> saved) {
            ids = new ArrayList<>(saved);
        }

        private int slot(String id) {
            int at = ids.indexOf(id);
            if (at < 0 && ids.size() < SLOTS) {
                ids.add(id);
                setDirty();
                at = ids.size() - 1;
            }
            return at;
        }
    }
}
