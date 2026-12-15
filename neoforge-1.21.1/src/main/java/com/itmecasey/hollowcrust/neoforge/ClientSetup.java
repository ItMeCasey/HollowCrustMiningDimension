package com.itmecasey.hollowcrust.neoforge;

import com.itmecasey.hollowcrust.Content;
import com.itmecasey.hollowcrust.Ids;
import com.itmecasey.hollowcrust.ModContent;
import com.itmecasey.hollowcrust.client.HudKeys;
import com.itmecasey.hollowcrust.client.HudRender;
import com.itmecasey.hollowcrust.client.OreTint;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.common.NeoForge;

/** Client-only wiring, in its own class so a dedicated server never loads the client types it names. */
final class ClientSetup {
    private ClientSetup() {
    }

    static void install(IEventBus modBus) {
        modBus.addListener((RegisterGuiLayersEvent event) -> event.registerAboveAll(Ids.id("vitals"), HudRender::extract));
        modBus.addListener((RegisterKeyMappingsEvent event) -> event.register(HudKeys.editKey()));
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> HudKeys.tick());
        modBus.addListener((RegisterColorHandlersEvent.Block event) -> event.register(new OreTint(),
                Content.STRATA.stream().map(s -> ModContent.blocks().get(s + "_ore")).toArray(Block[]::new)));
    }
}
