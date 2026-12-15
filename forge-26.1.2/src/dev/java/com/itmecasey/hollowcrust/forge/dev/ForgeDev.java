package com.itmecasey.hollowcrust.forge.dev;

import com.itmecasey.hollowcrust.dev.PlayTour;
import com.itmecasey.hollowcrust.dev.SelfTest;
import com.itmecasey.hollowcrust.dev.ShotTour;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.fml.loading.FMLEnvironment;

public final class ForgeDev {
    public static void init() {
        if (FMLEnvironment.dist.isClient() && System.getenv("HOLLOWCRUST_SHOTS") != null) {
            TickEvent.ClientTickEvent.Post.BUS.addListener((TickEvent.ClientTickEvent.Post e) -> ShotTour.tick());
        } else if (FMLEnvironment.dist.isClient() && System.getenv("HOLLOWCRUST_PLAY") != null) {
            TickEvent.ClientTickEvent.Post.BUS.addListener((TickEvent.ClientTickEvent.Post e) -> PlayTour.tick());
        } else {
            ServerStartedEvent.BUS.addListener((ServerStartedEvent e) -> SelfTest.run(e.getServer()));
        }
    }
}
