package com.itmecasey.hollowcrust.neoforge;

import com.itmecasey.hollowcrust.Content;
import com.itmecasey.hollowcrust.HudPayload;
import com.itmecasey.hollowcrust.ModContent;
import com.itmecasey.hollowcrust.Survival;
import com.itmecasey.hollowcrust.client.HudRender;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

@Mod(Content.MODID)
public final class NeoForgeHollowCrust {
    public NeoForgeHollowCrust(IEventBus modBus) {
        modBus.addListener(NeoForgeHollowCrust::register);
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
        modBus.addListener((RegisterPayloadHandlersEvent event) -> event.registrar("1").optional()
                .playToClient(HudPayload.TYPE, HudPayload.CODEC, (payload, context) -> HudPayload.receive(payload)));
        if (FMLEnvironment.getDist() == Dist.CLIENT) {
            modBus.addListener((RegisterGuiLayersEvent event) -> event.registerAboveAll(ModContent.id("vitals"), HudRender::extract));
        }
        startDevTools();
    }

    private static void register(RegisterEvent event) {
        event.register(Registries.SOUND_EVENT, helper -> ModContent.registerSounds((name, v) -> helper.register(ModContent.id(name), v)));
        event.register(Registries.BLOCK, helper -> ModContent.registerBlocks((name, v) -> helper.register(ModContent.id(name), v)));
        event.register(Registries.ITEM, helper -> ModContent.registerItems((name, v) -> helper.register(ModContent.id(name), v)));
        event.register(Registries.CREATIVE_MODE_TAB, helper -> helper.register(ModContent.id("main"), ModContent.creativeTab()));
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
