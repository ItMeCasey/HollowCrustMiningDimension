package com.itmecasey.hollowcrust.forge.dev;

import com.itmecasey.hollowcrust.dev.SelfTest;
import net.minecraftforge.event.server.ServerStartedEvent;

public final class ForgeDev {
    public static void init() {
        ServerStartedEvent.BUS.addListener((ServerStartedEvent e) -> SelfTest.run(e.getServer()));
    }
}
