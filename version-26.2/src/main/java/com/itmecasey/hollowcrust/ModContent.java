package com.itmecasey.hollowcrust;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.BiConsumer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.PressurePlateBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Every block and item the mod adds, built once and handed to the loader's registry event. Gameplay (gear effects, hazards,
 * rope, lift, ores) waits for Barely Core 2; these blocks and items only look right and behave like plain blocks.
 */
public final class ModContent {
    public static final Logger LOGGER = LoggerFactory.getLogger("HollowCrust");
    private static final Map<String, Block> BLOCKS = new LinkedHashMap<>();
    private static final Map<String, Item> ITEMS = new LinkedHashMap<>();
    private static final Map<String, SoundEvent> SOUNDS = new LinkedHashMap<>();

    static {
        for (String name : Content.SOUNDS) {
            SOUNDS.put(name, SoundEvent.createVariableRangeEvent(id(name)));
        }
        MapColor[] colors = {MapColor.SAND, MapColor.COLOR_GRAY, MapColor.TERRACOTTA_BROWN, MapColor.DEEPSLATE, MapColor.COLOR_BLACK};
        float[] hardness = {1.5F, 2.0F, 2.5F, 3.0F, 4.0F};
        for (int i = 0; i < Content.STRATA.size(); i++) {
            stratum(Content.STRATA.get(i), colors[i], hardness[i]);
        }
        for (String name : Content.SIGNATURE_CUBES) {
            cube(name, new Block(stone(name, MapColor.STONE, 2.5F)));
        }
        cube(Content.CORE_PILLAR, new RotatedPillarBlock(stone(Content.CORE_PILLAR, MapColor.COLOR_BLACK, 5.0F)));
        for (int i = 0; i < Content.STRATA.size(); i++) {
            String name = Content.STRATA.get(i) + "_ore";
            Block ore = new OreBlock(hardness[i], stone(name, colors[i], hardness[i]));
            BLOCKS.put(name, ore);
            ITEMS.put(name, new OreItem(ore, itemProps(name).useBlockDescriptionPrefix()));
        }
        traversal();
        armor();
        for (String name : Content.TOOL_ITEMS) {
            ITEMS.put(name, switch (name) {
                case "pressure_tank" -> new AirTankItem(itemProps(name));
                case "explosive_charge" -> new ChargeItem(itemProps(name));
                case "flare_gun" -> new FlareGunItem(itemProps(name).stacksTo(1));
                case "scaffolding_tool" -> new ScaffoldingItem(itemProps(name).stacksTo(1));
                case "mining_hammer" -> new HammerItem(itemProps(name));
                default -> new Item(itemProps(name));
            });
        }
    }

    private ModContent() {
    }

    private static BlockBehaviour.Properties stone(String name, MapColor color, float hardness) {
        return BlockBehaviour.Properties.of().setId(ResourceKey.create(Registries.BLOCK, id(name))).mapColor(color)
                .requiresCorrectToolForDrops().strength(hardness, 6.0F).sound(SoundType.STONE);
    }

    private static void cube(String name, Block block) {
        BLOCKS.put(name, block);
        ITEMS.put(name, new BlockItem(block, itemProps(name).useBlockDescriptionPrefix()));
    }

    private static void stratum(String s, MapColor color, float hardness) {
        cube(s, new Block(stone(s, color, hardness)));
        for (String base : Content.shapedBases(s)) {
            Block full = new Block(stone(base, color, hardness));
            cube(base, full);
            var shapes = Content.shapes(base);
            cube(shapes.get(0), new StairBlock(full.defaultBlockState(), stone(shapes.get(0), color, hardness)) {
            });
            cube(shapes.get(1), new SlabBlock(stone(shapes.get(1), color, hardness)));
            cube(shapes.get(2), new WallBlock(stone(shapes.get(2), color, hardness).forceSolidOn()));
        }
        for (String name : new String[] {"cracked_" + s + "_bricks", "chiseled_" + s}) {
            cube(name, new Block(stone(name, color, hardness)));
        }
        cube(s + "_pillar", new RotatedPillarBlock(stone(s + "_pillar", color, hardness)));
        cube(s + "_button", new ButtonBlock(BlockSetType.STONE, 20,
                stone(s + "_button", color, 0.5F).noCollision()) {
        });
        cube(s + "_pressure_plate", new PressurePlateBlock(BlockSetType.STONE,
                stone(s + "_pressure_plate", color, 0.5F).noCollision().forceSolidOn()) {
        });
    }

    private static BlockBehaviour.Properties metal(String name) {
        return stone(name, MapColor.METAL, 3.0F).sound(SoundType.METAL);
    }

    /** Camp litter: small props that can be walked through, and crates and drums that cannot. */
    private static void clutter(String name, VoxelShape shape, SoundType sound, boolean solid) {
        BlockBehaviour.Properties props = BlockBehaviour.Properties.of().setId(ResourceKey.create(Registries.BLOCK, id(name)))
                .mapColor(MapColor.WOOD).strength(solid ? 1.5F : 0.2F).sound(sound).noOcclusion();
        cube(name, new ShapeBlock(shape, solid ? props : props.noCollision()));
    }

    private static void traversal() {
        Block rope = new RopeBlock(BlockBehaviour.Properties.of().setId(ResourceKey.create(Registries.BLOCK, id("anchor_rope")))
                .mapColor(MapColor.WOOD).strength(0.4F).sound(SoundType.WOOL).noCollision().noOcclusion());
        BLOCKS.put("anchor_rope", rope);
        ITEMS.put("anchor_rope", new BlockItem(rope, itemProps("anchor_rope")));
        BLOCKS.put("winch_cable", new ShapeBlock(Block.box(7, 0, 7, 9, 16, 9), metal("winch_cable").noCollision().noOcclusion()));
        cube("scaffold_grate", new ShapeBlock(Block.box(0, 0, 0, 16, 16, 16), metal("scaffold_grate").noOcclusion()));
        cube("pulley_winch", new WinchBlock(metal("pulley_winch").noOcclusion()));
        cube("elevator_platform", new PlatformBlock(metal("elevator_platform").noOcclusion()));
        // No items: a flare comes from the flare gun, a planted charge from the charge.
        BLOCKS.put("flare", new FlareBlock(BlockBehaviour.Properties.of().setId(ResourceKey.create(Registries.BLOCK, id("flare")))
                .mapColor(MapColor.FIRE).strength(0.0F).sound(SoundType.WOOD).noCollision().noOcclusion().lightLevel(st -> 15)));
        BLOCKS.put("planted_charge", new ChargeBlock(metal("planted_charge").strength(0.5F).noOcclusion()));
        cube("bulkhead_hatch", new HatchBlock(metal("bulkhead_hatch")));
        // The hatch of Top Camp's cage. It cannot be broken: it is the way home, and it marks the camp as built.
        BLOCKS.put("camp_hatch", new HatchBlock(metal("camp_hatch").strength(-1.0F, 3600000.0F).noLootTable()));
        cube("work_lamp", new ShapeBlock(Block.box(4, 0, 4, 12, 14, 12), metal("work_lamp").noOcclusion().lightLevel(s -> 15)));
        cube("steel_beam", new RotatedPillarBlock(metal("steel_beam")));
        clutter("loose_rubble", Block.box(1, 0, 1, 15, 7, 15), SoundType.STONE, false);
        clutter("pebbles", Block.box(1, 0, 1, 15, 3, 15), SoundType.GRAVEL, false);
        clutter("broken_planks", Block.box(0, 0, 0, 16, 3, 16), SoundType.WOOD, false);
        clutter("loose_tools", Block.box(1, 0, 1, 15, 3, 15), SoundType.METAL, false);
        clutter("rope_coil", Block.box(2, 0, 2, 14, 5, 14), SoundType.WOOL, false);
        clutter("supply_crate", Block.box(2, 0, 2, 14, 11, 14), SoundType.WOOD, true);
        clutter("cable_drum", Block.box(1, 0, 1, 15, 13, 15), SoundType.WOOD, true);
        clutter("ore_crate", Block.box(1, 0, 2, 15, 12, 14), SoundType.WOOD, true);
        cube("warning_sign", new ShapeBlock(Block.box(2, 0, 7, 14, 16, 9), metal("warning_sign").noOcclusion()));
    }

    private static void armor() {
        EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
        for (int i = 0; i < Content.ARMOR_SETS.size(); i++) {
            String set = Content.ARMOR_SETS.get(i);
            var asset = ResourceKey.create(EquipmentAssets.ROOT_ID, id(set));
            for (int part = 0; part < slots.length; part++) {
                String name = set + "_" + Content.ARMOR_PARTS.get(i).get(part);
                ITEMS.put(name, new Item(itemProps(name).stacksTo(1)
                        .component(DataComponents.EQUIPPABLE, Equippable.builder(slots[part]).setAsset(asset).build())
                        .attributes(protection(name, i, part, slots[part]))));
            }
        }
    }

    private static ItemAttributeModifiers protection(String name, int set, int part, EquipmentSlot slot) {
        int[][] armor = {{1, 3, 2, 1}, {2, 4, 3, 1}, {2, 5, 4, 2}, {3, 8, 6, 3}};
        ItemAttributeModifiers.Builder out = ItemAttributeModifiers.builder();
        var group = EquipmentSlotGroup.bySlot(slot);
        out.add(Attributes.ARMOR, new AttributeModifier(id(name + "_armor"), armor[set][part], AttributeModifier.Operation.ADD_VALUE), group);
        if (set == 3) {
            out.add(Attributes.ARMOR_TOUGHNESS, new AttributeModifier(id(name + "_toughness"), 2, AttributeModifier.Operation.ADD_VALUE),
                    group);
        }
        if (name.equals("surveyor_harness")) {
            out.add(Attributes.SAFE_FALL_DISTANCE, new AttributeModifier(id(name + "_fall"), 4, AttributeModifier.Operation.ADD_VALUE),
                    group);
        }
        return out.build();
    }

    private static Item.Properties itemProps(String name) {
        return new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id(name)));
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(Content.MODID, path);
    }

    public static Map<String, Block> blocks() {
        return BLOCKS;
    }

    public static Map<String, Item> items() {
        return ITEMS;
    }

    public static SoundEvent sound(String name) {
        return SOUNDS.get(name);
    }

    public static void registerSounds(BiConsumer<String, SoundEvent> out) {
        SOUNDS.forEach(out);
    }

    public static void registerBlocks(BiConsumer<String, Block> out) {
        BLOCKS.forEach(out);
    }

    public static void registerItems(BiConsumer<String, Item> out) {
        ITEMS.forEach(out);
    }

    public static CreativeModeTab creativeTab() {
        return CreativeModeTab.builder().title(Component.translatable("itemGroup." + Content.MODID))
                .icon(() -> new ItemStack(ITEMS.get("surveyor_helmet")))
                .displayItems((params, output) -> ITEMS.values().stream().filter(i -> !(i instanceof OreItem)).forEach(output::accept)).build();
    }
}
