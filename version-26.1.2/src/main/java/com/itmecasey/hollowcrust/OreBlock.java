package com.itmecasey.hollowcrust;

import com.itmecasey.hollowcrust.rules.Depth;
import com.itmecasey.hollowcrust.rules.Density;
import com.itmecasey.hollowcrust.rules.OreDef;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

/**
 * A datapack ore in one stratum's rock. The block holds which ore (the slot) and which vein shape (the mask); the color,
 * hardness, tool tier and drops come from the {@link OreTable}.
 */
public final class OreBlock extends Block {
    public static final IntegerProperty SLOT = IntegerProperty.create("slot", 0, OreTable.SLOTS - 1);
    public static final IntegerProperty MASK = IntegerProperty.create("mask", 0, OreDef.MASKS.size() - 1);
    public static final IntegerProperty DENSITY = IntegerProperty.create("density", 0, Density.MAX);
    private final float stratumHardness;

    public OreBlock(float stratumHardness, Properties properties) {
        super(properties);
        this.stratumHardness = stratumHardness;
        registerDefaultState(defaultBlockState().setValue(SLOT, 0).setValue(MASK, 0).setValue(DENSITY, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(SLOT, MASK, DENSITY);
    }

    public BlockState ore(int slot, int mask) {
        return defaultBlockState().setValue(SLOT, slot).setValue(MASK, mask);
    }

    /** Whether this tool is good enough for the tier: 0 wood, 1 stone, 2 iron, 3 diamond. */
    public static boolean mines(ItemStack tool, int tier) {
        Block gauge = tier >= 3 ? Blocks.OBSIDIAN : tier == 2 ? Blocks.DIAMOND_ORE : tier == 1 ? Blocks.IRON_ORE : Blocks.STONE;
        return tool.isCorrectToolForDrops(gauge.defaultBlockState());
    }

    @Override
    protected float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        OreTable.Row row = OreTable.row(state.getValue(SLOT));
        float hardness = stratumHardness + (row == null ? 1.0F : row.hardness());
        boolean right = mines(player.getMainHandItem(), row == null ? 1 : row.tier());
        return player.getDestroySpeed(Blocks.STONE.defaultBlockState()) / hardness / (right ? 30.0F : 100.0F);
    }

    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        OreTable.Entry entry = OreTable.entry(state.getValue(SLOT));
        ItemInstance held = params.getOptionalParameter(LootContextParams.TOOL);
        if (entry == null || !(held instanceof ItemStack tool) || !mines(tool, entry.row().tier())) {
            return List.of();
        }
        ServerLevel level = params.getLevel();
        var enchantments = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        if (EnchantmentHelper.getItemEnchantmentLevel(enchantments.getOrThrow(Enchantments.SILK_TOUCH), tool) > 0) {
            return List.of(stack(this, state.getValue(SLOT), state.getValue(MASK), state.getValue(DENSITY)));
        }
        Vec3 origin = params.getOptionalParameter(LootContextParams.ORIGIN);
        double yield = 1.0;
        if (origin != null) {
            yield = yieldIn(entry.def(), Depth.layer(origin.y));
        }
        yield *= Density.multiplier(state.getValue(DENSITY));
        RandomSource random = level.getRandom();
        int count = (int) yield + (random.nextDouble() < yield - (int) yield ? 1 : 0);
        int fortune = EnchantmentHelper.getItemEnchantmentLevel(enchantments.getOrThrow(Enchantments.FORTUNE), tool);
        if (fortune > 0) {
            count *= Math.max(1, random.nextInt(fortune + 2));
        }
        return count > 0 ? List.of(new ItemStack(entry.drop(), count)) : List.of();
    }

    private static double yieldIn(OreDef def, String layer) {
        for (OreDef.Spawn spawn : def.spawns()) {
            if (spawn.stratum().equals(layer)) {
                return spawn.yield();
            }
        }
        return def.spawns().isEmpty() ? 1.0 : def.spawns().get(0).yield();
    }

    /** The block as an item that remembers its ore. */
    public static ItemStack stack(Block block, int slot, int mask) {
        return stack(block, slot, mask, 0);
    }

    public static ItemStack stack(Block block, int slot, int mask, int density) {
        ItemStack out = new ItemStack(block);
        out.set(DataComponents.BLOCK_STATE, new BlockItemStateProperties(density > 0
                ? Map.of("slot", Integer.toString(slot), "mask", Integer.toString(mask), "density", Integer.toString(density))
                : Map.of("slot", Integer.toString(slot), "mask", Integer.toString(mask))));
        return out;
    }

    /** The name of an ore vein of this density, such as "Dense Iron Ore". */
    public static Component name(int slot, int density) {
        return density > 0 ? Component.translatable("ore.hollowcrust.density." + density, name(slot)) : name(slot);
    }

    /** The name of the ore in a slot, for tooltips and in-world info. */
    public static Component name(int slot) {
        OreTable.Row row = OreTable.row(slot);
        return Component.literal(row == null ? "Ore" : row.name());
    }
}
