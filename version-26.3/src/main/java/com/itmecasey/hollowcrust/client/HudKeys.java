package com.itmecasey.hollowcrust.client;

import com.itmecasey.hollowcrust.Ids;
import com.itmecasey.hollowcrust.ModContent;
import com.itmecasey.barelycore.api.client.BarelyCoreClient;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

/** The key that opens the gauge editor. Client only. */
public final class HudKeys {
    /** Holds the key category so the client-only classes load only when the key is made, never on a server. */
    private static final class Holder {
        static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(Ids.id("keys"));
        // core-bypass: BarelyCoreClient.keyMapping takes a vanilla KeyMapping
        static final KeyMapping EDIT = new KeyMapping("key.hollowcrust.hud", InputConstants.Type.KEYBOARD, InputConstants.KEY_H, CATEGORY);
    }

    private HudKeys() {
    }

    public static KeyMapping editKey() {
        return Holder.EDIT;
    }

    /** Makes the key known to the game through Barely Core. */
    public static void install() {
        BarelyCoreClient.keyMapping(Holder.EDIT, HudKeys::open);
    }

    private static void open(Minecraft game) {
        if (game.player != null && game.gui.screen() == null) {
            game.gui.setScreen(new HudEditScreen());
        }
    }
}
