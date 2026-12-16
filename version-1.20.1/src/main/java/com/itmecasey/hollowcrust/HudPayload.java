package com.itmecasey.hollowcrust;

import com.itmecasey.barelycore.api.network.BarelyCorePayload;
import com.itmecasey.barelycore.api.network.PayloadCodec;
import com.itmecasey.barelycore.api.network.PayloadType;
import net.minecraft.network.FriendlyByteBuf;

/** The vitals the server sends for the screen: levels in percent, consumables in seconds. */
public record HudPayload(int air, int heat, int pressure, int filter, int coolant, int cell) implements BarelyCorePayload {
    public static final PayloadType<HudPayload> TYPE = new PayloadType<>(Ids.id("vitals"));
    public static final PayloadCodec<HudPayload> CODEC = PayloadCodec.of((buf, p) -> p.write(buf), HudPayload::read);

    @Override
    public PayloadType<HudPayload> type() {
        return TYPE;
    }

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
