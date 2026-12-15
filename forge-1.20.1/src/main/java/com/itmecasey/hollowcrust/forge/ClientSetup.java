package com.itmecasey.hollowcrust.forge;

import com.itmecasey.hollowcrust.Content;
import com.itmecasey.hollowcrust.ModContent;
import com.itmecasey.hollowcrust.client.HudKeys;
import com.itmecasey.hollowcrust.client.HudRender;
import com.itmecasey.hollowcrust.client.OreTint;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.IEventBus;

/** Client-only wiring, in its own class so a dedicated server never loads the client types it names. */
final class ClientSetup {
    private ClientSetup() {
    }

    static void install(IEventBus modBus) {
        modBus.addListener((RegisterGuiOverlaysEvent event) -> event.registerAboveAll("vitals",
                (gui, graphics, partialTick, width, height) -> HudRender.extract(graphics)));
        modBus.addListener((RegisterKeyMappingsEvent event) -> event.register(HudKeys.editKey()));
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent event) -> {
            if (event.phase == TickEvent.Phase.END) {
                HudKeys.tick();
            }
        });
        modBus.addListener((RegisterColorHandlersEvent.Block event) -> event.register(new OreTint(),
                Content.STRATA.stream().map(s -> ModContent.blocks().get(s + "_ore")).toArray(Block[]::new)));
    }
}
