package com.itmecasey.hollowcrust;

import net.minecraft.resources.Identifier;

/** Identifiers of this mod. Kept apart from {@link ModContent} so asking for one never creates the blocks and items early. */
public final class Ids {
    private Ids() {
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(Content.MODID, path);
    }
}
