package com.itmecasey.hollowcrust;

import com.itmecasey.barelycore.api.network.BarelyCorePayloads;
import net.minecraft.server.level.ServerPlayer;

/** Sends this mod's payloads to a client, through Barely Core. */
public final class Net {
    private Net() {
    }

    public static void toClient(ServerPlayer player, HudPayload payload) {
        BarelyCorePayloads.sendToPlayer(player, payload);
    }

    public static void toClient(ServerPlayer player, OreTablePayload payload) {
        BarelyCorePayloads.sendToPlayer(player, payload);
    }
}
