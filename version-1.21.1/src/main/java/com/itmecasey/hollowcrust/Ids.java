package com.itmecasey.hollowcrust;

import net.minecraft.resources.ResourceLocation;

/** Identifiers of this mod. Kept apart from {@link ModContent} so asking for one never creates the blocks and items early. */
public final class Ids {
    private Ids() {
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(Content.MODID, path);
    }
}
