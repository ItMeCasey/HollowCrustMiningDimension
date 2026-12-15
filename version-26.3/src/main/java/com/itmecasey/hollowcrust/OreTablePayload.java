package com.itmecasey.hollowcrust;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** The server's ore rows, sent at join and after a reload. */
public record OreTablePayload(List<OreTable.Row> rows) implements CustomPacketPayload {
    public static final Type<OreTablePayload> TYPE = new Type<>(ModContent.id("ores"));
    public static final StreamCodec<FriendlyByteBuf, OreTablePayload> CODEC = StreamCodec.of((buf, p) -> {
        buf.writeVarInt(p.rows.size());
        for (OreTable.Row row : p.rows) {
            buf.writeVarInt(row.slot());
            buf.writeUtf(row.id(), 256);
            buf.writeUtf(row.name(), 256);
            buf.writeInt(row.tint());
            buf.writeVarInt(row.tier());
            buf.writeFloat(row.hardness());
        }
    }, buf -> {
        int count = Math.min(buf.readVarInt(), OreTable.SLOTS);
        List<OreTable.Row> rows = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            rows.add(new OreTable.Row(buf.readVarInt(), buf.readUtf(256), buf.readUtf(256), buf.readInt(), buf.readVarInt(),
                    buf.readFloat()));
        }
        return new OreTablePayload(rows);
    });

    public static OreTablePayload current() {
        return new OreTablePayload(List.copyOf(OreTable.rows()));
    }

    @Override
    public Type<OreTablePayload> type() {
        return TYPE;
    }
}
