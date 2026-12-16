package com.itmecasey.hollowcrust.forge;

import com.itmecasey.hollowcrust.Content;
import com.itmecasey.hollowcrust.ModContent;
import com.itmecasey.hollowcrust.Net;
import com.itmecasey.hollowcrust.OreReload;
import com.itmecasey.hollowcrust.OreTable;
import com.itmecasey.hollowcrust.OreTablePayload;
import com.itmecasey.hollowcrust.Survival;
import com.itmecasey.hollowcrust.script.Bridges;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.OnDatapackSyncEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.loading.FMLPaths;

/** The Forge 1.20.1 entry point. */
@Mod(Content.MODID)
public final class ForgeHollowCrust {
    public ForgeHollowCrust() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        com.itmecasey.hollowcrust.CoreSetup.init();

        MinecraftForge.EVENT_BUS.addListener((TickEvent.PlayerTickEvent event) -> {
            if (event.phase == TickEvent.Phase.END && event.player instanceof ServerPlayer player) {
                Survival.tick(player);
            }
        });
        MinecraftForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                Survival.leave(player);
            }
        });
        // This version has no safe fall attribute, so the surveyor's harness takes four blocks off a fall itself.
        MinecraftForge.EVENT_BUS.addListener((LivingFallEvent event) -> {
            if (event.getEntity().getItemBySlot(EquipmentSlot.CHEST).getItem() == ModContent.items().get("surveyor_harness")) {
                event.setDistance(Math.max(0.0F, event.getDistance() - 4.0F));
            }
        });
        MinecraftForge.EVENT_BUS.addListener((AddReloadListenerEvent event) -> event.addListener(new OreReload()));
        MinecraftForge.EVENT_BUS.addListener((ServerStartedEvent event) -> OreTable.resolve(event.getServer()));
        MinecraftForge.EVENT_BUS.addListener((OnDatapackSyncEvent event) -> {
            if (event.getPlayer() == null) {
                OreTable.resolve(event.getPlayerList().getServer());
            }
            var players = event.getPlayer() == null ? event.getPlayerList().getPlayers() : java.util.List.of(event.getPlayer());
            players.forEach(player -> Net.toClient(player, OreTablePayload.current()));
        });
        MinecraftForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> OreTable.stopped());
        if (FMLEnvironment.dist.isClient()) {
            ClientSetup.install(modBus);
        }
        Bridges.install(FMLPaths.GAMEDIR.get());
        startDevTools();
    }

    /** The self test lives in src/dev and only exists in -PdevTools builds. */
    private static void startDevTools() {
        if (Boolean.getBoolean("hollowcrust.dev")) {
            try {
                Class.forName("com.itmecasey.hollowcrust.forge.dev.ForgeDev").getMethod("init").invoke(null);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("dev tools are missing from this build", e);
            }
        }
    }
}
