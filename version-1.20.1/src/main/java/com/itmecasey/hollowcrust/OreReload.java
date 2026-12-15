package com.itmecasey.hollowcrust;

import com.google.gson.JsonParser;
import com.itmecasey.hollowcrust.rules.OreDef;
import java.io.Reader;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;

/** Reads every ore file from the datapacks. A broken file is logged and left out. */
public final class OreReload extends SimplePreparableReloadListener<List<OreDef>> {
    private static final FileToIdConverter FILES = FileToIdConverter.json("hollow_crust/ores");

    @Override
    protected List<OreDef> prepare(ResourceManager manager, ProfilerFiller profiler) {
        List<OreDef> out = new ArrayList<>();
        FILES.listMatchingResources(manager).forEach((file, resource) -> {
            try (Reader reader = resource.openAsReader()) {
                out.add(OreDef.parse(JsonParser.parseReader(reader).getAsJsonObject()));
            } catch (Exception e) {
                ModContent.LOGGER.warn("Ore file {} is not usable: {}", file, e.getMessage());
            }
        });
        return out;
    }

    @Override
    protected void apply(List<OreDef> defs, ResourceManager manager, ProfilerFiller profiler) {
        OreTable.load(defs);
    }
}
