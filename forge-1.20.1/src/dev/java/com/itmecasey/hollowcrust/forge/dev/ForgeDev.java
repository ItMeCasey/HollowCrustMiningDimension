package com.itmecasey.hollowcrust.forge.dev;

import com.itmecasey.hollowcrust.dev.PlayTour;
import com.itmecasey.hollowcrust.dev.SelfTest;
import com.itmecasey.hollowcrust.dev.ShotTour;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.fml.loading.FMLEnvironment;

public final class ForgeDev {
    public static void init() {
        if (FMLEnvironment.dist.isClient() && System.getenv("HOLLOWCRUST_SHOTS") != null) {
            MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent e) -> {
                if (e.phase == TickEvent.Phase.END) {
                    ShotTour.tick();
                }
            });
        } else if (FMLEnvironment.dist.isClient() && System.getenv("HOLLOWCRUST_PLAY") != null) {
            MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent e) -> {
                if (e.phase == TickEvent.Phase.END) {
                    PlayTour.tick();
                }
            });
        } else {
            MinecraftForge.EVENT_BUS.addListener((ServerStartedEvent e) -> SelfTest.run(e.getServer()));
        }
    }
}
