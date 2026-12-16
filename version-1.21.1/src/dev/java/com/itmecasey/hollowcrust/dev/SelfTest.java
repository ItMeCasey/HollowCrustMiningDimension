package com.itmecasey.hollowcrust.dev;

import com.itmecasey.hollowcrust.Ids;
import com.itmecasey.hollowcrust.Cage;
import com.itmecasey.hollowcrust.Content;
import com.itmecasey.hollowcrust.ModContent;
import com.itmecasey.hollowcrust.OreBlock;
import com.itmecasey.hollowcrust.OreTable;
import com.itmecasey.hollowcrust.TopCamp;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;

/** Headless checks, run when a dev server has started. Prints SELFTEST PASS/FAIL lines and a final count. */
public final class SelfTest {
    private static int failures;

    public static void run(MinecraftServer server) {
        try {
            content(server);
            dimension(server);
            camp(server);
            sounds();
            ores(server);
            scripting();
            traversal(server.overworld());
            hazards(server);
        } catch (Exception e) {
            check("no exception", false, e.toString());
            e.printStackTrace();
        }
        System.out.println("SELFTEST DONE failures=" + failures);
    }

    private static void check(String name, boolean ok, String detail) {
        if (!ok) {
            failures++;
        }
        System.out.println("SELFTEST " + (ok ? "PASS " : "FAIL ") + name + " " + detail);
    }

    private static boolean has(String path) {
        return SelfTest.class.getResource("/" + path) != null;
    }

    private static void content(MinecraftServer server) {
        int family = Content.STRATA.stream().mapToInt(s -> Content.family(s).size()).sum();
        check("blocks registered", ModContent.blocks().keySet().stream().allMatch(n -> BuiltInRegistries.BLOCK
                .containsKey(Ids.id(n))), ModContent.blocks().size() + " blocks, " + family + " in families");
        StringBuilder missing = new StringBuilder();
        for (String n : ModContent.blocks().keySet()) {
            if (!has("assets/hollowcrust/blockstates/" + n + ".json")) {
                missing.append(" blockstate:").append(n);
            }
            var loot = ResourceKey.create(Registries.LOOT_TABLE, Ids.id("blocks/" + n));
            if (!n.equals("camp_hatch") && !n.equals("flare") && !n.equals("planted_charge") && !n.endsWith("_ore") && server.reloadableRegistries().getLootTable(loot) == net.minecraft.world.level.storage.loot.LootTable.EMPTY) {
                missing.append(" loot:").append(n);
            }
        }
        for (String n : ModContent.items().keySet()) {
            if (!has("assets/hollowcrust/items/" + n + ".json")) {
                missing.append(" item:").append(n);
            }
        }
        check("every block and item has its files", missing.length() == 0, missing.toString());
        long recipes = server.getRecipeManager().getRecipes().stream()
                .filter(r -> r.id().getNamespace().equals(Content.MODID)).count();
        check("recipes loaded", recipes >= 100, recipes + " recipes");
    }

    private static void hazards(MinecraftServer server) {
        var damage = server.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.DAMAGE_TYPE);
        for (String cause : new String[] {"suffocation", "heatstroke", "crushed"}) {
            check(cause + " damage type", damage.containsKey(Ids.id(cause)), "");
        }
        var torch = net.minecraft.world.level.block.Blocks.TORCH.defaultBlockState();
        check("torches are in the dimming tag", torch.is(com.itmecasey.hollowcrust.DepthLight.DIMS), "");
        ServerLevel below = server.getLevel(Cage.DIMENSION);
        BlockPos deep = new BlockPos(0, -400, 0);
        BlockPos high = new BlockPos(0, 400, 0);
        int lit = com.itmecasey.hollowcrust.DepthLight.emission(torch, below, high, 14);
        int dim = com.itmecasey.hollowcrust.DepthLight.emission(torch, below, deep, 14);
        int over = com.itmecasey.hollowcrust.DepthLight.emission(torch, server.overworld(), deep, 14);
        check("light dims only deep in the crust", lit == 14 && dim == 7 && over == 14, lit + " " + dim + " " + over);
    }

    private static void traversal(ServerLevel level) {
        // Ropes: drop, climb tag, reel.
        BlockPos top = new BlockPos(60, 120, 60);
        for (int i = 0; i <= 20; i++) {
            level.removeBlock(top.below(i), false);
        }
        level.setBlock(top.below(12), net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(), 2);
        var rope = (com.itmecasey.hollowcrust.RopeBlock) ModContent.blocks().get("anchor_rope");
        int length = rope.drop(level, top);
        check("rope drops to the floor", length == 12 && level.getBlockState(top.below(11)).is(rope), length + " long");
        check("rope is climbable", level.getBlockState(top).is(net.minecraft.tags.BlockTags.CLIMBABLE), "");
        check("rope reels up from the bottom", rope.reel(level, top.below(11)) && level.getBlockState(top).isAir()
                && level.getBlockState(top.below(11)).isAir(), "");

        // Winch: a platform appears under it and starts down only once it has cable.
        BlockPos winch = new BlockPos(70, 120, 60);
        for (int i = 1; i <= 20; i++) {
            level.removeBlock(winch.below(i), false);
        }
        var block = (com.itmecasey.hollowcrust.WinchBlock) ModContent.blocks().get("pulley_winch");
        level.setBlock(winch, block.defaultBlockState(), 3);
        block.toggle(level, winch);
        check("a winch with no cable stays put", level.getBlockState(winch.below()).isAir(), "");
        level.setBlock(winch, block.defaultBlockState().setValue(com.itmecasey.hollowcrust.WinchBlock.SPOOLS, 1), 3);
        block.toggle(level, winch);
        check("winch hangs its platform and starts", level.getBlockState(winch.below(3)).is(ModContent.blocks().get("elevator_platform"))
                && level.getBlockState(winch).getValue(com.itmecasey.hollowcrust.WinchBlock.MOTION) == 1, "");
        level.removeBlock(winch, false);
        for (int i = 1; i <= 3; i++) {
            level.removeBlock(winch.below(i), false);
        }
    }

    private static void ores(MinecraftServer server) {
        var entries = OreTable.entries();
        var names = entries.values().stream().map(e -> e.row().id()).sorted().toList();
        check("vanilla ores resolved", names.contains("minecraft:iron") && names.contains("minecraft:diamond"), names.toString());
        check("ores without their item are skipped", !names.contains("mekanism:osmium"), "");
        ServerLevel level = server.getLevel(Cage.DIMENSION);
        var found = new java.util.TreeMap<String, Integer>();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = 160; x < 192; x++) {
            for (int z = 160; z < 192; z++) {
                for (int y = -511; y < 500; y++) {
                    var state = level.getBlockState(pos.set(x, y, z));
                    if (state.getBlock() instanceof OreBlock) {
                        var entry = OreTable.entry(state.getValue(OreBlock.SLOT));
                        found.merge(entry.row().id(), 1, Integer::sum);
                    }
                }
            }
        }
        check("ores generate", found.size() >= 8, found.toString());
        var iron = entries.values().stream().filter(e -> e.row().id().equals("minecraft:iron")).findFirst().orElseThrow();
        var ore = (OreBlock) ModContent.blocks().get("columnar_basalt_ore");
        var state = ore.ore(iron.row().slot(), iron.def().mask());
        BlockPos at = new BlockPos(80, 100, 80);
        var wood = net.minecraft.world.level.block.Block.getDrops(state, level, at, null, null,
                new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.WOODEN_PICKAXE));
        var stone = net.minecraft.world.level.block.Block.getDrops(state, level, at, null, null,
                new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.STONE_PICKAXE));
        check("ore needs its tool tier", wood.isEmpty() && !stone.isEmpty()
                && stone.get(0).getItem() == net.minecraft.world.item.Items.RAW_IRON, wood + " " + stone);
        var packed = net.minecraft.world.level.block.Block.getDrops(state.setValue(OreBlock.DENSITY, 3), level, at, null, null,
                new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.STONE_PICKAXE));
        int packedCount = packed.stream().mapToInt(s -> s.getCount()).sum();
        check("a packed vein drops four times as much", packedCount >= 4, packed.toString());
        int shallowDense = 0;
        int deepDense = 0;
        for (int x = 160; x < 192; x++) {
            for (int z = 160; z < 192; z++) {
                for (int y = -511; y < 500; y++) {
                    var vein = level.getBlockState(pos.set(x, y, z));
                    if (vein.getBlock() instanceof OreBlock && vein.getValue(OreBlock.DENSITY) > 0) {
                        // a vein wanders a little from the height it rolled at
                        if (y > 40) {
                            shallowDense++;
                        } else if (y < 0) {
                            deepDense++;
                        }
                    }
                }
            }
        }
        check("dense veins grow only deep down", shallowDense == 0 && deepDense > 0, shallowDense + " shallow, " + deepDense + " deep");
        var item = OreBlock.stack(ore, iron.row().slot(), 0);
        check("ore items are named after their ore", item.getHoverName().getString().equals("Iron Ore"), item.getHoverName().getString());
    }

    private static void scripting() {
        var api = com.itmecasey.hollowcrust.script.Bridges.API;
        check("script reads", api.layer(-100).equals("thermal_gneiss") && api.lightAt(14, -400) == 7 && api.ores().contains("minecraft:iron"), "");
        boolean added = api.addOre("{\"ore_id\":\"test:flint\",\"target_drop\":\"minecraft:flint\",\"spawns\":[{\"stratum\":\"columnar_basalt\"}]}");
        check("a script adds an ore", added && api.ores().contains("test:flint"), api.ores().toString());
        api.removeOre("test:flint");
        check("a script removes an ore", !api.ores().contains("test:flint"), "");
        check("a broken script ore is refused", !api.addOre("{}"), "");
        var rows = new java.util.ArrayList<>(OreTable.rows());
        var buf = new net.minecraft.network.FriendlyByteBuf(io.netty.buffer.Unpooled.buffer());
        com.itmecasey.hollowcrust.OreTablePayload.CODEC.encode(buf, new com.itmecasey.hollowcrust.OreTablePayload(rows));
        var back = com.itmecasey.hollowcrust.OreTablePayload.CODEC.decode(buf).rows();
        check("ore table survives the wire", back.equals(rows), back.size() + " of " + rows.size());
        check("viewer pages", com.itmecasey.hollowcrust.compat.OreLayers.pages().size() == rows.size(), "");
    }

    private static void sounds() {
        int good = 0;
        for (String name : Content.SOUNDS) {
            String file = "/assets/hollowcrust/sounds/" + name.replace('.', '/') + ".ogg";
            if (BuiltInRegistries.SOUND_EVENT.containsKey(Ids.id(name)) && SelfTest.class.getResource(file) != null) {
                good++;
            }
        }
        check("sounds registered with files", good == Content.SOUNDS.size(), good + " of " + Content.SOUNDS.size());
    }

    private static void camp(MinecraftServer server) {
        ServerLevel level = server.getLevel(Cage.DIMENSION);
        long start = System.currentTimeMillis();
        TopCamp.ensure(level);
        check("camp built", level.getBlockState(TopCamp.hatch()).is(ModContent.blocks().get("camp_hatch")),
                (System.currentTimeMillis() - start) + " ms");
        BlockPos arrive = new BlockPos(0, Content.CAMP_Y, Content.CAGE_Z);
        check("arrival is clear", level.getBlockState(arrive).isAir() && level.getBlockState(arrive.above()).isAir(), "");
        int open = 0;
        for (int y = -480; y < Content.CAMP_Y; y += 8) {
            open += level.getBlockState(new BlockPos(6, y, 6)).isAir() ? 1 : 0;
        }
        check("the Maw is open all the way down", open == 115, open + " of 115");

        ServerLevel top = server.overworld();
        BlockPos hatch = new BlockPos(40, 100, 40);
        top.setBlock(hatch, ModContent.blocks().get("bulkhead_hatch").defaultBlockState(), 2);
        check("bare hatch is no headframe", !Cage.headframe(top, hatch), "");
        buildHeadframe(top, hatch);
        check("finished headframe", Cage.headframe(top, hatch), "");
    }

    static void buildHeadframe(ServerLevel level, BlockPos hatch) {
        level.setBlock(hatch, ModContent.blocks().get("bulkhead_hatch").defaultBlockState(), 2);
        var beam = ModContent.blocks().get("steel_beam").defaultBlockState();
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                for (int y = x != 0 && z != 0 ? 1 : 4; y <= 4; y++) {
                    level.setBlock(hatch.offset(x, y, z), beam, 2);
                }
            }
        }
        level.setBlock(hatch.above(4), ModContent.blocks().get("pulley_winch").defaultBlockState(), 2);
    }

    private static void dimension(MinecraftServer server) {
        ServerLevel level = server.getLevel(ResourceKey.create(Registries.DIMENSION, Ids.id("hollow_crust")));
        check("dimension exists", level != null, "");
        if (level == null) {
            return;
        }
        check("height", level.getMinBuildHeight() == -512 && level.getHeight() == 1024, level.getMinBuildHeight() + " + " + level.getHeight());
        int[][] bands = {{256, 508}, {0, 256}, {-256, 0}, {-508, -256}};
        String[] expected = {"fractured_limestone", "columnar_basalt", "thermal_gneiss", "compressed_slag"};
        long[] air = new long[4];
        long[] total = new long[4];
        Map<String, Long> seen = new LinkedHashMap<>();
        boolean[] right = new boolean[4];
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int cx = 0; cx < 6; cx++) {
            for (int cz = 0; cz < 6; cz++) {
                LevelChunk chunk = level.getChunk(cx * 5, cz * 5);
                for (int band = 0; band < 4; band++) {
                    for (int y = bands[band][0]; y < bands[band][1]; y += 2) {
                        for (int x = 0; x < 16; x += 3) {
                            for (int z = 0; z < 16; z += 3) {
                                pos.set(chunk.getPos().getMinBlockX() + x, y, chunk.getPos().getMinBlockZ() + z);
                                var state = chunk.getBlockState(pos);
                                total[band]++;
                                if (state.isAir()) {
                                    air[band]++;
                                    continue;
                                }
                                String name = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
                                seen.merge(name, 1L, Long::sum);
                                right[band] |= name.equals(expected[band]);
                            }
                        }
                    }
                }
            }
        }
        for (int band = 0; band < 4; band++) {
            long percent = air[band] * 100 / total[band];
            check("band " + expected[band], right[band] && percent >= 5 && percent <= 45, percent + "% air");
        }
        check("core obsidian generates", seen.containsKey("core_obsidian"), seen.toString());
        check("bedrock floor", level.getBlockState(new BlockPos(0, -512, 0)).is(net.minecraft.world.level.block.Blocks.BEDROCK), "");
        check("bedrock roof", level.getBlockState(new BlockPos(0, 511, 0)).is(net.minecraft.world.level.block.Blocks.BEDROCK), "");
        check("not the overworld", level.dimension() != Level.OVERWORLD, "");
    }
}
