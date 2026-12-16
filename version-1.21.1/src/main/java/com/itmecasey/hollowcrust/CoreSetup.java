package com.itmecasey.hollowcrust;

import com.itmecasey.barelycore.api.network.BarelyCorePayloads;
import com.itmecasey.barelycore.api.registration.BarelyCoreRegistrations;
import com.itmecasey.barelycore.api.registration.BarelyCoreTabs;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;

/**
 * Everything the mod registers, through Barely Core. Called from each loader's mod constructor, so nothing here may touch
 * {@link ModContent} until Core calls a factory: ModContent builds the blocks, which is only allowed during registration.
 */
public final class CoreSetup {
    private static final String MOD = Content.MODID;

    private CoreSetup() {
    }

    public static void init() {
        for (String name : Content.SOUNDS) {
            BarelyCoreRegistrations.register(MOD, Registries.SOUND_EVENT, name, id -> ModContent.sound(name));
        }
        BarelyCoreRegistrations.register(MOD, Registries.FEATURE, "datapack_ores", id -> OreFeature.INSTANCE);
        BarelyCoreRegistrations.register(MOD, Registries.FEATURE, "maw", id -> MawFeature.INSTANCE);
        for (String name : names("blocks")) {
            BarelyCoreRegistrations.register(MOD, Registries.BLOCK, name, id -> ModContent.blocks().get(name));
        }
        for (String name : names("items")) {
            BarelyCoreRegistrations.register(MOD, Registries.ITEM, name, id -> ModContent.items().get(name));
        }
        BarelyCoreTabs.register(MOD, "main", Component.translatable("itemGroup." + MOD),
                () -> ModContent.items().get("surveyor_helmet"),
                output -> ModContent.items().values().stream().filter(i -> !(i instanceof OreItem)).forEach(output::accept));
        BarelyCorePayloads.optionalPlayToClient(HudPayload.TYPE, HudPayload.CODEC, (payload, player) -> HudPayload.receive(payload));
        BarelyCorePayloads.optionalPlayToClient(OreTablePayload.TYPE, OreTablePayload.CODEC,
                (payload, player) -> OreTable.receive(payload.rows()));
    }

    /** The ids to register, listed in a resource so they are known before the blocks and items exist. */
    private static List<String> names(String kind) {
        InputStream in = CoreSetup.class.getResourceAsStream("/hollowcrust-registry/" + kind + ".txt");
        if (in == null) {
            throw new IllegalStateException("missing /hollowcrust-registry/" + kind + ".txt");
        }
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            return reader.lines().map(String::trim).filter(line -> !line.isEmpty()).toList();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
