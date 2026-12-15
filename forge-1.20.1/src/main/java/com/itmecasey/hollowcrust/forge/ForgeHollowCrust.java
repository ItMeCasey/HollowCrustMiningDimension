package com.itmecasey.hollowcrust.forge;

import com.itmecasey.hollowcrust.Content;
import com.itmecasey.hollowcrust.HudPayload;
import com.itmecasey.hollowcrust.Ids;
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
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;
import net.minecraftforge.registries.RegisterEvent;

/** The Forge and NeoForge 1.20.1 entry point: NeoForge's fork of Forge 47 keeps these packages, so one class serves both. */
@Mod(Content.MODID)
public final class ForgeHollowCrust {
    static SimpleChannel channel;

    public ForgeHollowCrust() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        modBus.addListener(ForgeHollowCrust::register);

        channel = NetworkRegistry.newSimpleChannel(Ids.id("main"), () -> "1", v -> true, v -> true);
        channel.registerMessage(0, HudPayload.class, HudPayload::write, HudPayload::read, (payload, ctx) -> {
            ctx.get().enqueueWork(() -> HudPayload.receive(payload));
            ctx.get().setPacketHandled(true);
        });
        channel.registerMessage(1, OreTablePayload.class, OreTablePayload::write, OreTablePayload::read, (payload, ctx) -> {
            ctx.get().enqueueWork(() -> OreTable.receive(payload.rows()));
            ctx.get().setPacketHandled(true);
        });
        Net.sender = (player, payload) -> channel.send(PacketDistributor.PLAYER.with(() -> player), payload);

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
