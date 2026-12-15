package com.itmecasey.hollowcrust.forge;

import com.itmecasey.hollowcrust.Ids;
import com.itmecasey.hollowcrust.Content;
import com.itmecasey.hollowcrust.ModContent;
import com.itmecasey.hollowcrust.client.HudKeys;
import com.itmecasey.hollowcrust.client.HudRender;
import com.itmecasey.hollowcrust.client.OreTint;
import java.util.List;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.client.event.AddGuiOverlayLayersEvent;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.event.TickEvent;

/** Client-only wiring, in its own class so a dedicated server never loads the client types it names. */
final class ClientSetup {
    private ClientSetup() {
    }

    static void install() {
        AddGuiOverlayLayersEvent.BUS.addListener((AddGuiOverlayLayersEvent event) ->
                event.getLayeredDraw().add(Ids.id("vitals"), HudRender::extract));
        RegisterKeyMappingsEvent.BUS.addListener((RegisterKeyMappingsEvent event) -> event.register(HudKeys.editKey()));
        TickEvent.ClientTickEvent.Post.BUS.addListener((TickEvent.ClientTickEvent.Post event) -> HudKeys.tick());
        RegisterColorHandlersEvent.Block.BUS.addListener((RegisterColorHandlersEvent.Block event) -> event.register(
                List.of(new OreTint()), Content.STRATA.stream().map(s -> ModContent.blocks().get(s + "_ore")).toArray(Block[]::new)));
    }
}
