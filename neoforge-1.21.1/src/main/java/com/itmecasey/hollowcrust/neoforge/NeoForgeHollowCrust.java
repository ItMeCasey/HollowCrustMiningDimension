package com.itmecasey.hollowcrust.neoforge;

import com.itmecasey.hollowcrust.OreReload;
import com.itmecasey.hollowcrust.OreTable;
import com.itmecasey.hollowcrust.OreTablePayload;
import com.itmecasey.hollowcrust.script.Bridges;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import com.itmecasey.hollowcrust.client.OreTint;
import java.util.List;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import com.itmecasey.hollowcrust.Content;
import com.itmecasey.hollowcrust.Survival;
import com.itmecasey.hollowcrust.client.HudRender;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

@Mod(Content.MODID)
public final class NeoForgeHollowCrust {
    public NeoForgeHollowCrust(IEventBus modBus) {
        com.itmecasey.hollowcrust.CoreSetup.init();
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post event) -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                Survival.tick(player);
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                Survival.leave(player);
            }
        });
        NeoForge.EVENT_BUS.addListener((AddReloadListenerEvent event) -> event.addListener(new OreReload()));
        NeoForge.EVENT_BUS.addListener((ServerStartedEvent event) -> OreTable.resolve(event.getServer()));
        NeoForge.EVENT_BUS.addListener((OnDatapackSyncEvent event) -> {
            if (event.getPlayer() == null) {
                OreTable.resolve(event.getPlayerList().getServer());
            }
            event.getRelevantPlayers().forEach(player -> com.itmecasey.hollowcrust.Net.toClient(player, OreTablePayload.current()));
        });
        if (FMLEnvironment.dist == Dist.CLIENT) {
            ClientSetup.install(modBus);
        }
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> OreTable.stopped());
        Bridges.install(FMLPaths.GAMEDIR.get());
        startDevTools();
    }

    /** The self test lives in src/dev and only exists in -PdevTools builds. */
    private static void startDevTools() {
        if (Boolean.getBoolean("hollowcrust.dev")) {
            try {
                Class.forName("com.itmecasey.hollowcrust.neoforge.dev.NeoForgeDev").getMethod("init").invoke(null);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("dev tools are missing from this build", e);
            }
        }
    }
}
