package com.itmecasey.hollowcrust.forge;

import com.itmecasey.hollowcrust.Content;
import com.itmecasey.hollowcrust.Net;
import com.itmecasey.hollowcrust.OreReload;
import com.itmecasey.hollowcrust.OreTable;
import com.itmecasey.hollowcrust.OreTablePayload;
import com.itmecasey.hollowcrust.Survival;
import com.itmecasey.hollowcrust.script.Bridges;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.OnDatapackSyncEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.loading.FMLPaths;

@Mod(Content.MODID)
public final class ForgeHollowCrust {
    public ForgeHollowCrust(FMLJavaModLoadingContext context) {
        com.itmecasey.hollowcrust.CoreSetup.init();

        TickEvent.PlayerTickEvent.Post.BUS.addListener((TickEvent.PlayerTickEvent.Post event) -> {
            if (event.player() instanceof ServerPlayer player) {
                Survival.tick(player);
            }
        });
        PlayerEvent.PlayerLoggedOutEvent.BUS.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                Survival.leave(player);
            }
        });
        AddReloadListenerEvent.BUS.addListener((AddReloadListenerEvent event) -> event.addListener(new OreReload()));
        ServerStartedEvent.BUS.addListener((ServerStartedEvent event) -> OreTable.resolve(event.getServer()));
        OnDatapackSyncEvent.BUS.addListener((OnDatapackSyncEvent event) -> {
            if (event.getPlayer() == null) {
                OreTable.resolve(event.getPlayerList().getServer());
            }
            event.getPlayers().forEach(player -> Net.toClient(player, OreTablePayload.current()));
        });
        ServerStoppedEvent.BUS.addListener((ServerStoppedEvent event) -> OreTable.stopped());
        if (FMLEnvironment.dist.isClient()) {
            ClientSetup.install();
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
