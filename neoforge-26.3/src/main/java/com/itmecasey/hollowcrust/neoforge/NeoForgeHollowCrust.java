package com.itmecasey.hollowcrust.neoforge;

import com.itmecasey.hollowcrust.Content;
import com.itmecasey.hollowcrust.ModContent;
import net.minecraft.core.registries.Registries;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.registries.RegisterEvent;

@Mod(Content.MODID)
public final class NeoForgeHollowCrust {
    public NeoForgeHollowCrust(IEventBus modBus) {
        modBus.addListener(NeoForgeHollowCrust::register);
        startDevTools();
    }

    private static void register(RegisterEvent event) {
        event.register(Registries.SOUND_EVENT, helper -> ModContent.registerSounds((name, v) -> helper.register(ModContent.id(name), v)));
        event.register(Registries.BLOCK, helper -> ModContent.registerBlocks((name, v) -> helper.register(ModContent.id(name), v)));
        event.register(Registries.ITEM, helper -> ModContent.registerItems((name, v) -> helper.register(ModContent.id(name), v)));
        event.register(Registries.CREATIVE_MODE_TAB, helper -> helper.register(ModContent.id("main"), ModContent.creativeTab()));
    }

    /** The self test lives in src/dev and only exists in -PdevTools builds. */
    private static void startDevTools() {
        if (Boolean.getBoolean("hollowcrust.dev")) {
            try {
                Class.forName("com.itmecasey.hollowcrust.neoforge.dev.NeoForgeDev").getMethod("init").invoke(null);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("dev tools are missing from this build", e);
            }
        }
    }
}
