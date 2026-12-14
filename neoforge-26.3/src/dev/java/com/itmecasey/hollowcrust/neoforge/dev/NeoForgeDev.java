package com.itmecasey.hollowcrust.neoforge.dev;

import com.itmecasey.hollowcrust.dev.SelfTest;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

public final class NeoForgeDev {
    public static void init() {
        NeoForge.EVENT_BUS.addListener((ServerStartedEvent e) -> SelfTest.run(e.getServer()));
    }
}
