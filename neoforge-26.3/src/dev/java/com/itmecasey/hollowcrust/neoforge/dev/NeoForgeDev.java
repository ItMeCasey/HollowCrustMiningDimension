package com.itmecasey.hollowcrust.neoforge.dev;

import com.itmecasey.hollowcrust.dev.PlayTour;
import com.itmecasey.hollowcrust.dev.SelfTest;
import com.itmecasey.hollowcrust.dev.ShotTour;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

public final class NeoForgeDev {
    public static void init() {
        if (FMLEnvironment.getDist() == Dist.CLIENT && System.getenv("HOLLOWCRUST_SHOTS") != null) {
            NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> ShotTour.tick());
        } else if (FMLEnvironment.getDist() == Dist.CLIENT && System.getenv("HOLLOWCRUST_PLAY") != null) {
            NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> PlayTour.tick());
        } else {
            NeoForge.EVENT_BUS.addListener((ServerStartedEvent e) -> SelfTest.run(e.getServer()));
        }
    }
}
