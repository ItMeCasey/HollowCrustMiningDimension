package com.itmecasey.hollowcrust;

import net.minecraft.server.level.ServerPlayer;

/** Sends this mod's payloads to a client through the loader's own channel. */
public final class Net {
    public interface Sender {
        void send(ServerPlayer player, Object payload);
    }

    public static volatile Sender sender = (player, payload) -> { };

    private Net() {
    }

    public static void toClient(ServerPlayer player, Object payload) {
        sender.send(player, payload);
    }
}
