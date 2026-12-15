package com.itmecasey.hollowcrust.dev;

import com.itmecasey.hollowcrust.Survival;
import com.itmecasey.hollowcrust.Content;
import com.itmecasey.hollowcrust.ModContent;
import com.itmecasey.hollowcrust.TopCamp;
import java.io.IOException;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Development-only camera tour: opens a fresh superflat world, rides a headframe down to Top Camp and back with the game's own
 * block use handler, and saves screenshots as {@code run/screenshots/hollow_<name>.png}. Does nothing unless the environment
 * variable {@code HOLLOWCRUST_SHOTS} is set. It never touches the real mouse or keyboard.
 */
public final class ShotTour {
    private static final Logger LOGGER = LoggerFactory.getLogger("HollowCrust");
    private static final boolean ENABLED = System.getenv("HOLLOWCRUST_SHOTS") != null;
    private static final String WORLD = "hollowcrust_shots";

    private record Step(int delay, Runnable action) {
    }

    private static final Deque<Step> STEPS = new ArrayDeque<>();
    private static boolean loading;
    private static boolean touring;
    private static boolean done;
    private static int idle;
    private static int wait;

    private ShotTour() {
    }

    public static void tick() {
        if (!ENABLED || done) {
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
                    plan(minecraft.level.getHeight(Heightmap.Types.MOTION_BLOCKING, 0, 0));
                    touring = true;
                }
            } else if (minecraft.gui.overlay() == null && minecraft.level == null && minecraft.gui.screen() != null && ++idle >= 20) {
                createWorld(minecraft);
            }
        } catch (RuntimeException e) {
            LOGGER.error("HOLLOWCRUST-SHOTS failed", e);
            finish();
        }
    }

    private static void createWorld(Minecraft minecraft) {
        minecraft.options.pauseOnLostFocus = false;
        minecraft.options.renderDistance().set(12);
        LevelStorageSource source = minecraft.getLevelSource();
        if (source.levelExists(WORLD)) {
            try (LevelStorageSource.LevelStorageAccess access = source.createAccess(WORLD)) {
                access.deleteLevel();
            } catch (IOException e) {
                LOGGER.warn("HOLLOWCRUST-SHOTS could not delete the old world", e);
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
        LOGGER.info("HOLLOWCRUST-SHOTS DONE");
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

    private static void then(int delay, Runnable action) {
        STEPS.add(new Step(delay, action));
    }

    private static MinecraftServer server() {
        return Minecraft.getInstance().getSingleplayerServer();
    }

    private static LocalPlayer player() {
        return Minecraft.getInstance().player;
    }

    private static void command(String... commands) {
        MinecraftServer server = server();
        server.execute(() -> {
            for (String command : commands) {
                server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), command);
            }
        });
    }

    /** Puts the camera (the player's eyes) at {@code eye} in {@code dimension}, looking at {@code target}. */
    private static void camera(String dimension, Vec3 eye, Vec3 target) {
        Vec3 d = target.subtract(eye);
        float yaw = (float) (Mth.atan2(d.z, d.x) * 180.0 / Math.PI) - 90.0F;
        float pitch = (float) -(Mth.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)) * 180.0 / Math.PI);
        command(String.format(Locale.ROOT, "execute in %s run tp @a %.2f %.2f %.2f %.1f %.1f", dimension, eye.x, eye.y - 1.62, eye.z,
                yaw, pitch));
    }

    private static void shoot(String name, int settle) {
        then(settle, () -> {
            Minecraft minecraft = Minecraft.getInstance();
            minecraft.gui.hud.getChat().clearMessages(false);
            Screenshot.grab(minecraft.gameDirectory, "hollow_" + name + ".png", minecraft.gameRenderer.mainRenderTarget(), 1,
                    message -> LOGGER.info("HOLLOWCRUST-SHOTS saved {}", name));
        });
    }

    private static void view(String name, String dimension, Vec3 eye, Vec3 target, int settle) {
        then(2, () -> camera(dimension, eye, target));
        shoot(name, settle);
    }

    private static void hud(boolean shown) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.gui.hud.isHidden() == shown) {
            minecraft.gui.hud.toggle();
        }
    }

    private static ServerPlayer serverPlayer() {
        return server().getPlayerList().getPlayers().get(0);
    }

    private static void airReport(String when) {
        server().execute(() -> {
            var supply = Survival.vitals(serverPlayer());
            LOGGER.info("HOLLOWCRUST-SHOTS air {}: {} stage {} filter {}", when, supply.air, supply.breathStage(), supply.filter);
        });
    }

    private static void use(BlockPos pos) {
        Minecraft minecraft = Minecraft.getInstance();
        LOGGER.info("HOLLOWCRUST-SHOTS using {} holding {} gives {}", player().level().getBlockState(pos), player().getMainHandItem(),
                minecraft.gameMode.useItemOn(player(), InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(pos).add(0, 0.5, 0), Direction.UP, pos, false)));
    }

    private static void report(String when) {
        LOGGER.info("HOLLOWCRUST-SHOTS {}: in {} at {}", when, player().level().dimension().identifier(), player().blockPosition());
    }

    private static void plan(int ground) {
        String over = "minecraft:overworld";
        String crust = "hollowcrust:hollow_crust";
        BlockPos hatch = new BlockPos(0, ground - 1, 0);
        int y = Content.CAMP_Y;

        then(0, () -> command("gamerule advance_time false", "gamerule advance_weather false", "gamerule spawn_mobs false",
                "time set noon", "weather clear", "kill @e[type=!player]", "clear @a", "gamemode creative @a"));
        then(10, () -> server().execute(() -> SelfTest.buildHeadframe(server().overworld(), hatch)));
        then(10, () -> hud(false));
        view("headframe", over, new Vec3(4.5, ground + 4.0, 7.5), new Vec3(0.5, ground + 2.5, 0.5), 60);

        // The ride down, started the way a player starts it.
        then(2, () -> {
            command("item replace entity @a weapon.mainhand with hollowcrust:bulkhead_key",
                    "tp @a 0.5 " + ground + " 0.5 180 30");
            hud(true);
        });
        then(30, () -> use(hatch));
        shoot("ride", 40);
        then(300, () -> report("after the ride down"));
        then(2, () -> hud(false));
        shoot("arrival", 100);

        then(2, () -> command("gamemode spectator @a"));
        view("camp_overview", crust, new Vec3(20.5, y + 15, 24.5), new Vec3(-3.5, y - 1, -8.5), 160);
        view("camp_winch", crust, new Vec3(-15.5, y + 6, 19.5), new Vec3(0.5, y + 8, 0.5), 60);
        view("camp_maw_down", crust, new Vec3(6.5, y + 3, 6.5), new Vec3(-2.5, y - 60, -2.5), 60);
        view("camp_adit", crust, new Vec3(1.5, y + 2.6, -17.5), new Vec3(0.5, y + 2, -30.5), 60);
        view("camp_adit_inside", crust, new Vec3(0.5, y + 2.2, -36.5), new Vec3(0.5, y + 1.5, -60.5), 60);
        view("camp_shack", crust, new Vec3(-13.5, y + 4, 9.5), new Vec3(-23.5, y + 1.5, 0.5), 60);
        view("camp_shack_inside", crust, new Vec3(-20.8, y + 2.4, -2.6), new Vec3(-26, y + 0.5, 2), 60);
        view("camp_floor", crust, new Vec3(-9.5, y + 2.2, 24.5), new Vec3(-20.5, y - 0.5, 10.5), 60);
        view("camp_roof", crust, new Vec3(22.5, y + 3, 18.5), new Vec3(-6.5, y + 22, -12.5), 60);
        view("camp_cage", crust, new Vec3(6.5, y + 3, 14.5), new Vec3(0.5, y + 2, 22.5), 60);
        then(2, () -> command("effect give @a minecraft:night_vision infinite 0 true"));
        view("depth_basalt", crust, new Vec3(8.5, 110, 8.5), new Vec3(-8.5, 96, -8.5), 160);
        view("depth_gneiss", crust, new Vec3(8.5, -140, 8.5), new Vec3(-8.5, -154, -8.5), 160);
        view("depth_core", crust, new Vec3(8.5, -440, 8.5), new Vec3(-8.5, -456, -8.5), 160);

        then(2, () -> command("effect clear @a"));
        // Thin air: stand in the Basalt Cut in survival, first with nothing, then with the mask and filters.
        then(2, () -> command("execute in " + crust + " run fill 2 99 2 6 99 6 minecraft:stone",
                "execute in " + crust + " run fill 2 100 2 6 102 6 minecraft:air",
                "execute in " + crust + " run tp @a 4.5 100 4.5", "gamemode survival @a", "clear @a",
                "item replace entity @a weapon.mainhand with hollowcrust:pressure_tank"));
        then(20, () -> server().execute(() -> Survival.vitals(serverPlayer()).air = 30));
        then(2, () -> hud(true));
        shoot("air_low", 50);
        then(2, () -> airReport("low air"));
        then(2, () -> Minecraft.getInstance().gameMode.useItem(player(), InteractionHand.MAIN_HAND));
        then(10, () -> airReport("after the tank"));
        then(2, () -> command("item replace entity @a armor.head with hollowcrust:respirator_mask",
                "give @a hollowcrust:clean_filter 2"));
        then(100, () -> airReport("with mask and filters"));
        shoot("air_mask", 2);
        then(2, () -> {
            var layout = com.itmecasey.hollowcrust.client.HudRender.layout();
            layout.vertical = false;
            layout.x = 200;
            layout.y = 60;
        });
        shoot("hud_horizontal", 10);
        then(2, () -> Minecraft.getInstance().gui.setScreen(new com.itmecasey.hollowcrust.client.HudEditScreen()));
        shoot("hud_edit", 10);
        then(2, () -> {
            Minecraft.getInstance().gui.setScreen(null);
            com.itmecasey.hollowcrust.client.HudRender.layout().reset();
            com.itmecasey.hollowcrust.client.HudRender.saveLayout();
        });
        then(2, () -> server().execute(() -> {
            var inventory = serverPlayer().getInventory();
            int clean = 0;
            int clogged = 0;
            for (int i = 0; i < inventory.getContainerSize(); i++) {
                var stack = inventory.getItem(i);
                clean += stack.getItem() == ModContent.items().get("clean_filter") ? stack.getCount() : 0;
                clogged += stack.getItem() == ModContent.items().get("clogged_filter") ? stack.getCount() : 0;
            }
            LOGGER.info("HOLLOWCRUST-SHOTS filters: {} clean, {} clogged", clean, clogged);
        }));
        then(10, () -> command("gamemode creative @a"));

        // And back up with an empty hand.
        then(2, () -> {
            command("gamemode creative @a", "clear @a",
                    "execute in " + crust + " run tp @a 0.5 " + y + " " + (Content.CAGE_Z + 0.5) + " 180 30");
            hud(true);
        });
        then(60, () -> use(TopCamp.hatch()));
        then(220, () -> report("after the ride up"));

        // The gallery: every armor set on a stand, and every block in rows.
        then(2, () -> {
            hud(false);
            int x = 20;
            for (String[] set : new String[][] {
                    {"surveyor_helmet", "surveyor_harness", "surveyor_trousers", "surveyor_boots"},
                    {"respirator_mask", "respirator_coat", "respirator_trousers", "respirator_boots"},
                    {"thermal_hood", "thermal_jacket", "thermal_trousers", "thermal_boots"},
                    {"abyssal_helm", "abyssal_frame", "abyssal_greaves", "abyssal_boots"}}) {
                command(String.format(Locale.ROOT, "execute in %s run summon minecraft:armor_stand %d.5 %d 4.5 {Rotation:[0f,0f],"
                        + "equipment:{head:{id:\"hollowcrust:%s\"},chest:{id:\"hollowcrust:%s\"},legs:{id:\"hollowcrust:%s\"},"
                        + "feet:{id:\"hollowcrust:%s\"}}}", over, x, ground, set[0], set[1], set[2], set[3]));
                x += 2;
            }
            server().execute(() -> {
                int n = 0;
                for (var block : ModContent.blocks().values()) {
                    server().overworld().setBlock(new BlockPos(40 + (n % 16) * 2, ground + (n / 16) * 2, -4),
                            block.defaultBlockState(), 2);
                    n++;
                }
            });
        });
        then(10, () -> command("gamemode spectator @a"));
        view("armor", over, new Vec3(23.5, ground + 1.8, 9.0), new Vec3(23.5, ground + 1.0, 4.5), 60);
        view("armor_left", over, new Vec3(21.0, ground + 1.6, 6.9), new Vec3(21.0, ground + 1.0, 4.5), 40);
        view("armor_right", over, new Vec3(25.0, ground + 1.6, 6.9), new Vec3(25.0, ground + 1.0, 4.5), 40);
        view("armor_back", over, new Vec3(23.5, ground + 1.8, 0.0), new Vec3(23.5, ground + 1.0, 4.5), 40);
        then(2, () -> {
            String[] machines = {"pulley_winch", "elevator_platform", "bulkhead_hatch", "work_lamp", "warning_sign", "steel_beam",
                    "riveted_plating", "reinforced_shaft_lining", "heat_shielded_gneiss_bricks", "mortar_trim",
                    "reinforced_core_pillar", "supply_crate", "ore_crate", "cable_drum"};
            server().execute(() -> {
                for (int i = 0; i < machines.length; i++) {
                    server().overworld().setBlock(new BlockPos(100 + (i % 7) * 2, ground, (i / 7) * 3),
                            ModContent.blocks().get(machines[i]).defaultBlockState(), 2);
                }
            });
        });
        view("machines", over, new Vec3(106.5, ground + 4.5, 8.5), new Vec3(106.5, ground, 1.5), 80);
        view("blocks_left", over, new Vec3(47.5, ground + 7.0, 8.0), new Vec3(47.5, ground + 7.0, -4.0), 80);
        view("blocks_right", over, new Vec3(63.5, ground + 7.0, 8.0), new Vec3(63.5, ground + 7.0, -4.0), 60);
        then(20, ShotTour::finish);
    }
}
