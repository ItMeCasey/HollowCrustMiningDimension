package com.itmecasey.hollowcrust.dev;

import com.itmecasey.hollowcrust.Air;
import com.itmecasey.hollowcrust.Cage;
import com.itmecasey.hollowcrust.Content;
import com.itmecasey.hollowcrust.ModContent;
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
            air(server);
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
                .containsKey(ModContent.id(n))), ModContent.blocks().size() + " blocks, " + family + " in families");
        StringBuilder missing = new StringBuilder();
        for (String n : ModContent.blocks().keySet()) {
            if (!has("assets/hollowcrust/blockstates/" + n + ".json")) {
                missing.append(" blockstate:").append(n);
            }
            var loot = ResourceKey.create(Registries.LOOT_TABLE, ModContent.id("blocks/" + n));
            if (!n.equals("camp_hatch") && server.reloadableRegistries().getLootTable(loot) == net.minecraft.world.level.storage.loot.LootTable.EMPTY) {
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
                .filter(r -> r.id().identifier().getNamespace().equals(Content.MODID)).count();
        check("recipes loaded", recipes >= 100, recipes + " recipes");
    }

    private static void air(MinecraftServer server) {
        Air.Supply bare = new Air.Supply();
        for (int i = 0; i < Air.BREATH_SECONDS; i++) {
            bare.second(true, false);
        }
        check("unprotected air runs out", bare.air == 0 && bare.stage() == 4, "air " + bare.air);
        for (int i = 0; i < 10; i++) {
            bare.second(false, false);
        }
        check("good air brings it back", bare.air == Air.FULL && bare.stage() == 0, "air " + bare.air);
        Air.Supply masked = new Air.Supply();
        masked.filter = Air.FILTER_SECONDS;
        for (int i = 0; i < 100; i++) {
            masked.second(true, true);
        }
        check("a filtered mask holds the air", masked.air == Air.FULL && masked.filter == Air.FILTER_SECONDS - 100,
                "air " + masked.air + " filter " + masked.filter);
        var damage = server.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.DAMAGE_TYPE);
        check("suffocation damage type", damage.containsKey(ModContent.id("suffocation")), "");
    }

    private static void sounds() {
        int good = 0;
        for (String name : Content.SOUNDS) {
            String file = "/assets/hollowcrust/sounds/" + name.replace('.', '/') + ".ogg";
            if (BuiltInRegistries.SOUND_EVENT.containsKey(ModContent.id(name)) && SelfTest.class.getResource(file) != null) {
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
        ServerLevel level = server.getLevel(ResourceKey.create(Registries.DIMENSION, ModContent.id("hollow_crust")));
        check("dimension exists", level != null, "");
        if (level == null) {
            return;
        }
        check("height", level.getMinY() == -512 && level.getHeight() == 1024, level.getMinY() + " + " + level.getHeight());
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
