package com.itmecasey.hollowcrust;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;  // core-bypass: Core's payload API takes vanilla payload records

/** The vitals the server sends for the screen: levels in percent, consumables in seconds. */
public record HudPayload(int air, int heat, int pressure, int filter, int coolant, int cell) implements CustomPacketPayload {  // core-bypass: Core's payload API takes vanilla payload records
    public static final Type<HudPayload> TYPE = new Type<>(Ids.id("vitals"));
    public static final StreamCodec<FriendlyByteBuf, HudPayload> CODEC = StreamCodec.of((buf, p) -> {
        buf.writeVarInt(p.air);
        buf.writeVarInt(p.heat);
        buf.writeVarInt(p.pressure);
        buf.writeVarInt(p.filter);
        buf.writeVarInt(p.coolant);
        buf.writeVarInt(p.cell);
    }, buf -> new HudPayload(buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(),
            buf.readVarInt()));

    /** What the client last heard. */
    private static volatile HudPayload latest = new HudPayload(100, 0, 0, 0, 0, 0);

    public static HudPayload latest() {
        return latest;
    }

    public static void receive(HudPayload payload) {
        latest = payload;
    }

    @Override
    public Type<HudPayload> type() {
        return TYPE;
    }
}
