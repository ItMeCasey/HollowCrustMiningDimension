package com.itmecasey.hollowcrust.forge;

import com.itmecasey.hollowcrust.Ids;
import com.itmecasey.hollowcrust.Content;
import com.itmecasey.hollowcrust.HudPayload;
import com.itmecasey.hollowcrust.ModContent;
import com.itmecasey.hollowcrust.Net;
import com.itmecasey.hollowcrust.OreFeature;
import com.itmecasey.hollowcrust.OreReload;
import com.itmecasey.hollowcrust.OreTable;
import com.itmecasey.hollowcrust.OreTablePayload;
import com.itmecasey.hollowcrust.Survival;
import com.itmecasey.hollowcrust.script.Bridges;
import net.minecraft.core.registries.Registries;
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
import net.minecraftforge.network.ChannelBuilder;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.SimpleChannel;
import net.minecraftforge.registries.RegisterEvent;

@Mod(Content.MODID)
public final class ForgeHollowCrust {
    static SimpleChannel channel;

    public ForgeHollowCrust(FMLJavaModLoadingContext context) {
        RegisterEvent.getBus(context.getModBusGroup()).addListener(ForgeHollowCrust::register);

        channel = ChannelBuilder.named(Ids.id("main")).networkProtocolVersion(1).optional().simpleChannel();
        channel.messageBuilder(HudPayload.class).codec(HudPayload.CODEC)
                .consumerMainThread((payload, ctx) -> HudPayload.receive(payload)).add();
        channel.messageBuilder(OreTablePayload.class).codec(OreTablePayload.CODEC)
                .consumerMainThread((payload, ctx) -> OreTable.receive(payload.rows())).add();
        Net.sender = (player, payload) -> {
            if (payload instanceof HudPayload hud) {
                channel.send(hud, PacketDistributor.PLAYER.with(player));
            } else if (payload instanceof OreTablePayload ores) {
                channel.send(ores, PacketDistributor.PLAYER.with(player));
            }
        };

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

    private static void register(RegisterEvent event) {
        event.register(Registries.SOUND_EVENT, helper -> ModContent.registerSounds((name, v) -> helper.register(Ids.id(name), v)));
        event.register(Registries.FEATURE, helper -> helper.register(Ids.id("datapack_ores"), OreFeature.INSTANCE));
        event.register(Registries.FEATURE, helper -> helper.register(Ids.id("maw"), com.itmecasey.hollowcrust.MawFeature.INSTANCE));
        event.register(Registries.BLOCK, helper -> ModContent.registerBlocks((name, v) -> helper.register(Ids.id(name), v)));
        event.register(Registries.ITEM, helper -> ModContent.registerItems((name, v) -> helper.register(Ids.id(name), v)));
        event.register(Registries.CREATIVE_MODE_TAB, helper -> helper.register(Ids.id("main"), ModContent.creativeTab()));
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
