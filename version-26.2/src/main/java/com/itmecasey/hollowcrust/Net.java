package com.itmecasey.hollowcrust;

import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

/** Sends this mod's payloads to a client. NeoForge uses the vanilla packet; Forge replaces the sender with its own channel. */
public final class Net {
    public interface Sender {
        void send(ServerPlayer player, CustomPacketPayload payload);
    }

    public static volatile Sender sender = (player, payload) -> player.connection.send(new ClientboundCustomPayloadPacket(payload));

    private Net() {
    }

    public static void toClient(ServerPlayer player, CustomPacketPayload payload) {
        sender.send(player, payload);
    }
}
