package com.itmecasey.hollowcrust.dev;

import com.itmecasey.hollowcrust.HudPayload;
import com.itmecasey.hollowcrust.ModContent;
import com.itmecasey.hollowcrust.OreBlock;
import com.itmecasey.hollowcrust.OreTable;
import com.itmecasey.hollowcrust.Survival;
import com.itmecasey.hollowcrust.WinchBlock;
import java.io.IOException;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Locale;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Development-only play test: a real client goes down the Hollow Crust and uses every feature the way a player does, through
 * the game's own interaction calls, and logs {@code HOLLOWCRUST-CHECK PASS/FAIL} for each. Runs when the environment variable
 * {@code HOLLOWCRUST_PLAY} is set. It never touches the real mouse or keyboard.
 */
public final class PlayTour {
    private static final Logger LOGGER = LoggerFactory.getLogger("HollowCrust");
    private static final String WORLD = "hollowcrust_play";
    private static final String CRUST = "hollowcrust:hollow_crust";
    private static final int X = 200;
    private static final int Z = 200;

    private record Step(int delay, Runnable action) {
    }

    private static final Deque<Step> STEPS = new ArrayDeque<>();
    private static boolean loading;
    private static boolean touring;
    private static boolean done;
    private static int idle;
    private static int wait;
    private static int failures;
    private static int passes;
    private static int marker;

    private PlayTour() {
    }

    public static void tick() {
        if (done) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.mouseHandler.isMouseGrabbed()) {
            minecraft.mouseHandler.releaseMouse();
        }
        try {
            if (touring) {
                runSteps();
            } else if (loading) {
                if (minecraft.level != null && minecraft.player != null && minecraft.gui.screen() == null && ++idle >= 60) {
                    plan();
                    touring = true;
                }
            } else if (minecraft.gui.overlay() == null && minecraft.level == null && minecraft.gui.screen() != null && ++idle >= 20) {
                createWorld(minecraft);
            }
        } catch (RuntimeException e) {
            LOGGER.error("HOLLOWCRUST-CHECK FAIL the play test threw", e);
            failures++;
            finish();
        }
    }

    private static void createWorld(Minecraft minecraft) {
        minecraft.options.pauseOnLostFocus = false;
        minecraft.options.renderDistance().set(6);
        LevelStorageSource source = minecraft.getLevelSource();
        if (source.levelExists(WORLD)) {
            try (LevelStorageSource.LevelStorageAccess access = source.createAccess(WORLD)) {
                access.deleteLevel();
            } catch (IOException e) {
                LOGGER.warn("HOLLOWCRUST-CHECK could not delete the old world", e);
            }
        }
        LevelSettings settings = new LevelSettings(WORLD, GameType.CREATIVE,
                new LevelSettings.DifficultySettings(Difficulty.PEACEFUL, false, false), true, WorldDataConfiguration.DEFAULT);
        loading = true;
        idle = 0;
        minecraft.createWorldOpenFlows().createFreshLevel(WORLD, settings, new WorldOptions(0L, false, false),
                registries -> registries.lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT).value().createWorldDimensions(),
                new TitleScreen());
    }

    private static void finish() {
        LOGGER.info("HOLLOWCRUST-CHECK DONE passes={} failures={}", passes, failures);
        done = true;
        Minecraft.getInstance().stop();
    }

    private static void runSteps() {
        if (wait > 0) {
            wait--;
            return;
        }
        Step step = STEPS.poll();
        if (step == null) {
            return;
        }
        step.action().run();
        Step next = STEPS.peek();
        wait = next == null ? 0 : next.delay();
    }

    // ---- helpers ----

    private static void then(int delay, Runnable action) {
        STEPS.add(new Step(delay, action));
    }

    private static void check(String name, boolean ok, Object detail) {
        if (ok) {
            passes++;
        } else {
            failures++;
        }
        LOGGER.info("HOLLOWCRUST-CHECK {} {} [{}]", ok ? "PASS" : "FAIL", name, detail);
    }

    private static MinecraftServer server() {
        return Minecraft.getInstance().getSingleplayerServer();
    }

    private static LocalPlayer player() {
        return Minecraft.getInstance().player;
    }

    private static ServerPlayer serverPlayer() {
        return server().getPlayerList().getPlayers().get(0);
    }

    private static ServerLevel crust() {
        return server().getLevel(com.itmecasey.hollowcrust.Cage.DIMENSION);
    }

    private static <T> T onServer(Supplier<T> task) {
        return server().submit(task).join();
    }

    private static void command(String... commands) {
        MinecraftServer server = server();
        server.execute(() -> {
            for (String command : commands) {
                server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), command);
            }
        });
    }

    private static void in(String command) {
        command("execute in " + CRUST + " run " + command);
    }

    private static void tp(double x, double y, double z, float yaw, float pitch) {
        in(String.format(Locale.ROOT, "tp @a %.2f %.2f %.2f %.1f %.1f", x, y, z, yaw, pitch));
    }

    private static void hold(String item, int count) {
        command("clear @a");
        if (item != null) {
            command("item replace entity @a weapon.mainhand with hollowcrust:" + item + " " + count);
        }
    }

    private static int count(String item) {
        return onServer(() -> {
            var inventory = serverPlayer().getInventory();
            int total = 0;
            for (int i = 0; i < inventory.getContainerSize(); i++) {
                var stack = inventory.getItem(i);
                total += stack.getItem() == ModContent.items().get(item) ? stack.getCount() : 0;
            }
            return total;
        });
    }

    private static boolean is(BlockPos pos, String block) {
        return onServer(() -> crust().getBlockState(pos).is(ModContent.blocks().get(block)));
    }

    private static void useOn(BlockPos pos, Direction face) {
        Vec3 at = Vec3.atCenterOf(pos).add(face.getStepX() * 0.5, face.getStepY() * 0.5, face.getStepZ() * 0.5);
        Minecraft.getInstance().gameMode.useItemOn(player(), InteractionHand.MAIN_HAND, new BlockHitResult(at, face, pos, false));
    }

    private static void use() {
        Minecraft.getInstance().gameMode.useItem(player(), InteractionHand.MAIN_HAND);
    }

    private static void shoot(String name) {
        Minecraft minecraft = Minecraft.getInstance();
        minecraft.gui.hud.getChat().clearMessages(false);
        Screenshot.grab(minecraft.gameDirectory, "play_" + name + ".png", minecraft.gameRenderer.mainRenderTarget(), 1, message -> {
        });
    }

    /** A stone floor eleven blocks square at this height with air above it, and the player on it. */
    private static void floor(int y) {
        then(5, () -> tp(X + 0.5, y, Z + 4.5, 180, 25));
        then(60, () -> {
            in(String.format("fill %d %d %d %d %d %d minecraft:air", X - 5, y, Z - 5, X + 5, y + 7, Z + 5));
            in(String.format("fill %d %d %d %d %d %d minecraft:stone", X - 5, y - 1, Z - 5, X + 5, y - 1, Z + 5));
            tp(X + 0.5, y, Z + 4.5, 180, 25);
        });
    }

    private static void armor(String... pieces) {
        String[] slots = {"head", "chest", "legs", "feet"};
        for (int i = 0; i < pieces.length; i++) {
            command("item replace entity @a armor." + slots[i] + " with hollowcrust:" + pieces[i]);
        }
    }

    // ---- the plan ----

    private static void plan() {
        then(0, () -> command("gamerule advance_time false", "gamerule spawn_mobs false", "time set noon", "gamemode creative @a"));

        // Depth: the same torch burns weaker the lower it stands, and the layer name follows.
        int[][] depths = {{400, 14}, {100, 12}, {-100, 10}, {-400, 7}};
        for (int[] depth : depths) {
            int y = depth[0];
            floor(y);
            then(10, () -> in("setblock " + X + " " + y + " " + Z + " minecraft:torch"));
            then(y == 400 ? 300 : 80, () -> {
                int light = Minecraft.getInstance().level.getBrightness(LightLayer.BLOCK, new BlockPos(X, y, Z));
                check("torch light at y " + y, light == depth[1], light + " of " + depth[1]);
                shoot("depth_" + y);
            });
        }

        // Heat: without a suit it builds; with suit and coolant it does not, and the coolant is drawn from the inventory.
        floor(-100);
        then(20, () -> command("gamemode survival @a", "clear @a"));
        then(100, () -> {
            double heat = onServer(() -> Survival.vitals(serverPlayer()).heat);
            check("heat builds with no suit", heat > 1, heat);
            check("the client hears about heat", HudPayload.latest().heat() > 0, HudPayload.latest());
            shoot("hud_heat");
        });
        then(5, () -> {
            armor("thermal_hood", "thermal_jacket", "thermal_trousers", "thermal_boots");
            command("give @a hollowcrust:coolant_pack 2");
        });
        then(160, () -> {
            var v = onServer(() -> Survival.vitals(serverPlayer()));
            check("the thermal suit takes a coolant pack", v.coolant > 0 && count("coolant_pack") == 1, v.coolant + "s left");
            check("a cooled suit sheds the heat", v.heat == 0, v.heat);
            shoot("hud_cooled");
        });

        // Pressure and air together in the abyss.
        then(5, () -> command("clear @a"));
        floor(-400);
        then(100, () -> {
            var v = onServer(() -> Survival.vitals(serverPlayer()));
            check("pressure builds with no suit", v.pressure > 1, v.pressure);
            shoot("hud_pressure");
        });
        then(5, () -> {
            armor("abyssal_helm", "abyssal_frame", "abyssal_greaves", "abyssal_boots");
            command("give @a hollowcrust:pressure_cell 2", "give @a hollowcrust:clean_filter 2");
        });
        then(160, () -> {
            var v = onServer(() -> Survival.vitals(serverPlayer()));
            check("the abyssal suit takes a cell and a filter", v.cell > 0 && v.filter > 0 && count("pressure_cell") == 1
                    && count("clogged_filter") == 1, "cell " + v.cell + " filter " + v.filter);
            check("a powered suit holds off the pressure", v.pressure == 0, v.pressure);
        });
        then(2, () -> command("clear @a", "gamemode creative @a"));

        // The headlamp follows the surveyor.
        then(10, () -> armor("surveyor_helmet"));
        then(20, () -> {
            BlockPos head = player().blockPosition().above();
            check("the headlamp lights the way", onServer(() -> crust().getBlockState(head).is(Blocks.LIGHT)), head);
            marker = head.asLong() > 0 ? 1 : 0;
            shoot("headlamp");
        });
        then(2, () -> command("clear @a"));
        then(20, () -> {
            BlockPos head = player().blockPosition().above();
            check("the headlamp goes out with the helmet", onServer(() -> !crust().getBlockState(head).is(Blocks.LIGHT)), head);
        });

        tools();

        // Ores: the client knows their names and colors, and draws them.
        then(5, () -> {
            tp(X + 0.5, 400, Z + 3.5, 180, 15);
            command("effect give @a minecraft:night_vision infinite 0 true");
            server().execute(() -> {
                int x = X - 5;
                for (var entry : OreTable.entries().values()) {
                    var ore = (OreBlock) ModContent.blocks().get(entry.def().spawns().get(0).stratum() + "_ore");
                    crust().setBlock(new BlockPos(x++, 401, Z - 2), ore.ore(entry.row().slot(), entry.def().mask()), 3);
                }
            });
        });
        then(40, () -> {
            check("the client knows the ores", OreTable.rows().size() >= 10, OreTable.rows().size());
            check("the gauge key is registered", java.util.Arrays.stream(net.minecraft.client.Minecraft.getInstance().options.keyMappings).anyMatch(k -> k.getName().equals("key.hollowcrust.hud")), "");
            check("the creative tab is registered", net.minecraft.core.registries.BuiltInRegistries.CREATIVE_MODE_TAB.containsKey(com.itmecasey.hollowcrust.Ids.id("main")), "");
            shoot("ores");
        });
        then(2, () -> command("effect clear @a"));

        // Suffocation hurts.
        floor(100);
        then(10, () -> command("gamemode survival @a", "clear @a"));
        then(20, () -> server().execute(() -> Survival.vitals(serverPlayer()).air = 0));
        then(100, () -> {
            float health = onServer(() -> serverPlayer().getHealth());
            check("running out of air hurts", health < 20, health);
            check("no regeneration with no air", !onServer(() -> serverPlayer().isHurt()), health);
            check("no filter is listed with no mask", HudPayload.latest().filter() == 0, HudPayload.latest());
            shoot("suffocating");
        });
        then(5, () -> command("gamemode creative @a"));
        then(20, PlayTour::finish);
    }

    private static void tools() {
        floor(400);
        then(10, () -> {
            in(String.format("fill %d 370 %d %d 399 %d minecraft:air", X + 6, Z - 1, X + 8, Z + 1));
            in(String.format("fill %d 370 %d %d 404 %d minecraft:air", X - 9, Z - 1, X - 6, Z + 1));
            command("gamemode survival @a");
        });

        // The anchor rope, over the edge of the floor and back.
        BlockPos edge = new BlockPos(X + 5, 399, Z);
        then(10, () -> {
            tp(X + 4.5, 400, Z + 0.5, -90, 60);
            hold("anchor_rope", 1);
        });
        then(20, () -> useOn(edge, Direction.EAST));
        then(20, () -> {
            check("a placed rope drops down the shaft", is(edge.east(), "anchor_rope") && is(edge.east().below(20), "anchor_rope"),
                    count("anchor_rope") + " ropes left");
            shoot("rope");
        });
        then(5, () -> useOn(edge.east(), Direction.WEST));
        then(20, () -> check("an empty hand reels the rope back", !is(edge.east().below(20), "anchor_rope")
                && count("anchor_rope") == 1, count("anchor_rope")));

        // The winch: spool it, ride it down and back up.
        BlockPos winch = new BlockPos(X - 7, 405, Z);
        then(5, () -> {
            server().execute(() -> crust().setBlock(winch, ModContent.blocks().get("pulley_winch").defaultBlockState(), 3));
            tp(X - 4.5, 400, Z + 0.5, 90, -55);
            hold("cable_spool", 1);
        });
        then(20, () -> useOn(winch, Direction.EAST));
        then(20, () -> check("a cable spool loads the winch",
                onServer(() -> crust().getBlockState(winch).getValue(WinchBlock.SPOOLS)) == 1, count("cable_spool")));
        then(5, () -> server().execute(() -> {
            var block = (WinchBlock) ModContent.blocks().get("pulley_winch");
            // Lower and stop at once: the platform now hangs at the top, ready to board.
            block.toggle(crust(), winch);
            block.toggle(crust(), winch);
        }));
        then(5, () -> tp(X - 6.5, 402.3, Z + 0.5, 90, 80));
        then(20, () -> useOn(winch.below(WinchBlock.HANG), Direction.UP));
        then(90, () -> {
            double y = player().getY();
            check("the lift carries its rider down", y < 394, y);
            shoot("lift_down");
        });
        // It stopped at the end of its one spool of cable; a click on the deck brings it back.
        then(5, () -> useOn(player().blockPosition(), Direction.UP));
        then(100, () -> check("the lift brings its rider back up", player().getY() > 399, player().getY()));

        // A flare lights the floor.
        then(5, () -> {
            tp(X + 0.5, 400, Z + 4.5, 180, 30);
            hold("flare_gun", 1);
            command("give @a hollowcrust:flare_shell 3");
        });
        then(20, PlayTour::use);
        then(40, () -> {
            BlockPos found = onServer(() -> BlockPos.betweenClosedStream(X - 5, 400, Z - 5, X + 5, 407, Z + 5)
                    .filter(p -> crust().getBlockState(p).is(ModContent.blocks().get("flare"))).map(BlockPos::immutable).findFirst()
                    .orElse(null));
            check("the flare gun lands a burning flare", found != null && count("flare_shell") == 2, found);
            shoot("flare");
        });

        // A charge blows a rock apart.
        BlockPos rock = new BlockPos(X, 400, Z - 3);
        then(5, () -> {
            in("setblock " + rock.getX() + " " + rock.getY() + " " + rock.getZ() + " minecraft:stone");
            tp(X + 0.5, 400, Z + 0.5, 180, 35);
            hold("explosive_charge", 1);
        });
        then(20, () -> useOn(rock, Direction.SOUTH));
        then(5, () -> tp(X + 4.5, 404, Z + 4.5, 135, 20));
        then(80, () -> check("a charge blows rock apart", onServer(() -> crust().getBlockState(rock).isAir()), ""));

        // The scaffolding tool decks over the shaft.
        then(5, () -> {
            tp(X + 5.5, 400, Z + 0.5, -90, 60);
            hold("scaffolding_tool", 1);
            command("give @a hollowcrust:scaffold_grate 20");
        });
        then(30, PlayTour::use);
        then(20, () -> {
            check("scaffolding decks over the drop", is(new BlockPos(X + 6, 399, Z), "scaffold_grate")
                    && is(new BlockPos(X + 8, 399, Z + 1), "scaffold_grate") && count("scaffold_grate") == 11, count("scaffold_grate"));
            shoot("scaffold");
        });

        // The hammer takes three by three.
        then(5, () -> {
            in(String.format("fill %d 400 %d %d 402 %d minecraft:stone", X - 1, Z - 4, X + 1, Z - 4));
            tp(X + 0.5, 400, Z - 1.5, 180, 0);
            hold("mining_hammer", 1);
        });
        then(30, () -> server().execute(() -> serverPlayer().gameMode.destroyBlock(new BlockPos(X, 401, Z - 4))));
        then(20, () -> {
            long left = onServer(() -> BlockPos.betweenClosedStream(X - 1, 400, Z - 4, X + 1, 402, Z - 4)
                    .filter(p -> !crust().getBlockState(p).isAir()).count());
            check("the hammer breaks three by three", left == 0, left + " left");
            command("gamemode creative @a");
        });
    }
}
