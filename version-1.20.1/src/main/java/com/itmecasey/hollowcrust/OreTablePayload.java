package com.itmecasey.hollowcrust;

import com.itmecasey.hollowcrust.rules.OreDef;
import java.util.ArrayList;
import java.util.List;
import com.itmecasey.barelycore.api.network.BarelyCorePayload;
import com.itmecasey.barelycore.api.network.PayloadCodec;
import com.itmecasey.barelycore.api.network.PayloadType;
import net.minecraft.network.FriendlyByteBuf;

/** The server's ore rows, sent at join and after a reload. */
public record OreTablePayload(List<OreTable.Row> rows) implements BarelyCorePayload {
    public static final PayloadType<OreTablePayload> TYPE = new PayloadType<>(Ids.id("ores"));
    public static final PayloadCodec<OreTablePayload> CODEC = PayloadCodec.of((buf, p) -> p.write(buf), OreTablePayload::read);

    @Override
    public PayloadType<OreTablePayload> type() {
        return TYPE;
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeVarInt(rows.size());
        for (OreTable.Row row : rows) {
            buf.writeVarInt(row.slot());
            buf.writeUtf(row.id(), 256);
            buf.writeUtf(row.name(), 256);
            buf.writeInt(row.tint());
            buf.writeVarInt(row.tier());
            buf.writeFloat(row.hardness());
            buf.writeUtf(row.drop(), 256);
            buf.writeVarInt(row.spawns().size());
            for (OreDef.Spawn s : row.spawns()) {
                buf.writeUtf(s.stratum(), 64);
                buf.writeVarInt(s.minY() + 4096);
                buf.writeVarInt(s.maxY() + 4096);
                buf.writeVarInt(s.weight());
                buf.writeVarInt(s.veinSize());
                buf.writeDouble(s.yield());
            }
        }
    }

    public static OreTablePayload read(FriendlyByteBuf buf) {
        int count = Math.min(buf.readVarInt(), OreTable.SLOTS);
        List<OreTable.Row> rows = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            int slot = buf.readVarInt();
            String id = buf.readUtf(256);
            String name = buf.readUtf(256);
            int tint = buf.readInt();
            int tier = buf.readVarInt();
            float hardness = buf.readFloat();
            String drop = buf.readUtf(256);
            int spawnCount = Math.min(buf.readVarInt(), 32);
            List<OreDef.Spawn> spawns = new ArrayList<>(spawnCount);
            for (int j = 0; j < spawnCount; j++) {
                spawns.add(new OreDef.Spawn(buf.readUtf(64), buf.readVarInt() - 4096, buf.readVarInt() - 4096, buf.readVarInt(),
                        buf.readVarInt(), buf.readDouble()));
            }
            rows.add(new OreTable.Row(slot, id, name, tint, tier, hardness, drop, spawns));
        }
        return new OreTablePayload(rows);
    }

    public static OreTablePayload current() {
        return new OreTablePayload(List.copyOf(OreTable.rows()));
    }
}
