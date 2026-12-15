package com.itmecasey.hollowcrust;

import net.minecraft.network.FriendlyByteBuf;

/** The vitals the server sends for the screen: levels in percent, consumables in seconds. */
public record HudPayload(int air, int heat, int pressure, int filter, int coolant, int cell) {
    public void write(FriendlyByteBuf buf) {
        buf.writeVarInt(air);
        buf.writeVarInt(heat);
        buf.writeVarInt(pressure);
        buf.writeVarInt(filter);
        buf.writeVarInt(coolant);
        buf.writeVarInt(cell);
    }

    public static HudPayload read(FriendlyByteBuf buf) {
        return new HudPayload(buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(),
                buf.readVarInt());
    }

    /** What the client last heard. */
    private static volatile HudPayload latest = new HudPayload(100, 0, 0, 0, 0, 0);

    public static HudPayload latest() {
        return latest;
    }

    public static void receive(HudPayload payload) {
        latest = payload;
    }
}
