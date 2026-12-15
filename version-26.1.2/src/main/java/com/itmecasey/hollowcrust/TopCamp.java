package com.itmecasey.hollowcrust;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.PointedDripstoneBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.SpeleothemThickness;

/**
 * Top Camp, the arrival cavern around the Maw (the shaft itself comes from world generation). Built once, block by block,
 * the first time anyone takes the cage down. North is the adit, south the cage, west the foreman's shack. Everything that
 * looks random comes from a hash of the position, so every world gets the same camp.
 */
public final class TopCamp {
    private static final int Y = Content.CAMP_Y;
    private static final int CAGE = Content.CAGE_Z;
    /** How far from the middle the cavern loop reaches, and the nominal radius of the walls. */
    private static final int REACH = 42;
    private static final double RADIUS = 34.0;

    private final ServerLevel level;
    private final BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

    private TopCamp(ServerLevel level) {
        this.level = level;
    }

    public static BlockPos hatch() {
        return new BlockPos(0, Y - 1, CAGE);
    }

    public static void ensure(ServerLevel level) {
        if (!level.getBlockState(hatch()).is(ModContent.blocks().get("camp_hatch"))) {
            new TopCamp(level).build();
        }
    }

    // ---- position noise ----

    private static double hash(int x, int y, int z) {
        long h = x * 0x9E3779B97F4A7C15L + y * 0xC2B2AE3D27D4EB4FL + z * 0x165667B19E3779F9L;
        h = (h ^ (h >>> 29)) * 0xBF58476D1CE4E5B9L;
        h = (h ^ (h >>> 32)) * 0x94D049BB133111EBL;
        return ((h ^ (h >>> 31)) >>> 11) * 0x1.0p-53;
    }

    /** Smooth noise in -1..1 with bumps about {@code scale} blocks across. */
    private static double noise(int x, int y, int z, double scale) {
        double fx = x / scale;
        double fy = y / scale;
        double fz = z / scale;
        int ix = (int) Math.floor(fx);
        int iy = (int) Math.floor(fy);
        int iz = (int) Math.floor(fz);
        double tx = smooth(fx - ix);
        double ty = smooth(fy - iy);
        double tz = smooth(fz - iz);
        double out = 0;
        for (int i = 0; i < 8; i++) {
            double weight = ((i & 1) == 0 ? 1 - tx : tx) * ((i & 2) == 0 ? 1 - ty : ty) * ((i & 4) == 0 ? 1 - tz : tz);
            out += weight * hash(ix + (i & 1), iy + ((i >> 1) & 1), iz + ((i >> 2) & 1));
        }
        return out * 2 - 1;
    }

    private static double smooth(double t) {
        return t * t * (3 - 2 * t);
    }

    // ---- helpers ----

    private static boolean maw(int x, int z, int grow) {
        return Math.abs(x) <= Content.MAW + grow && Math.abs(z) <= Content.MAW + grow && Math.abs(x) + Math.abs(z) <= 17 + grow;
    }

    private static BlockState of(String name) {
        return ModContent.blocks().get(name).defaultBlockState();
    }

    private void set(int x, int y, int z, BlockState state) {
        level.setBlock(cursor.set(x, y, z), state, Block.UPDATE_CLIENTS);
    }

    private void set(int x, int y, int z, String name) {
        set(x, y, z, of(name));
    }

    private boolean air(int x, int y, int z) {
        return level.getBlockState(cursor.set(x, y, z)).isAir();
    }

    /** Whether there is something underfoot to stand a prop on. */
    private boolean grounded(int x, int y, int z) {
        return air(x, y, z) && level.getBlockState(cursor.set(x, y - 1, z)).isSolidRender();
    }

    private void prop(int x, int z, String name) {
        if (grounded(x, Y, z)) {
            set(x, Y, z, name);
        }
    }

    private void build() {
        cavern();
        floor();
        rim();
        winchTower();
        mawLamps();
        adit();
        shack();
        campfire();
        cage();
        talus();
        spikes();
        lamps();
        clutter();
        // Last, so an interrupted build is done again.
        set(0, Y - 1, CAGE, "camp_hatch");
    }

    // ---- the cavern ----

    private static double reach(int x, int y, int z) {
        return Math.sqrt(x * x + z * z) + 4.5 * noise(x, y, z, 9) + 1.5 * noise(x + 91, y, z - 37, 4);
    }

    private static double roof(int x, int z) {
        double r = Math.min(1.0, Math.sqrt(x * x + z * z) / 37.0);
        return Y + 10 + 18 * Math.sqrt(1 - r * r) + 4 * noise(x, 0, z, 7) + 2 * noise(x - 53, 0, z + 17, 3);
    }

    private static String rock(int x, int y, int z) {
        double vein = noise(x, y * 2, z, 6);
        if (noise(x + 200, y, z + 200, 5) > 0.42) {
            return "cobbled_fractured_limestone";
        }
        // Bedding planes that dip and rise with the rock.
        if (Math.floorMod(y + (int) Math.round(3 * noise(x, 0, z, 16)), 9) == 0) {
            return "cracked_fractured_limestone_bricks";
        }
        return vein > 0.5 ? "cobbled_fractured_limestone" : "fractured_limestone";
    }

    private void cavern() {
        BlockState air = Blocks.AIR.defaultBlockState();
        for (int x = -REACH; x <= REACH; x++) {
            for (int z = -REACH; z <= REACH; z++) {
                double flat = Math.sqrt(x * x + z * z);
                if (flat > REACH + 1) {
                    continue;
                }
                double top = roof(x, z);
                for (int y = Y; y <= top + 3; y++) {
                    double r = reach(x, y, z);
                    if (r < RADIUS && y < top) {
                        set(x, y, z, air);
                    } else if (r < RADIUS + 5) {
                        // A shell of real rock even where the noise had opened a cave.
                        set(x, y, z, noise(x, y, z, 3) > 0.55 && r < RADIUS + 1 ? Blocks.DRIPSTONE_BLOCK.defaultBlockState()
                                : of(rock(x, y, z)));
                    }
                }
            }
        }
    }

    private void floor() {
        for (int x = -REACH; x <= REACH; x++) {
            for (int z = -REACH; z <= REACH; z++) {
                if (reach(x, Y, z) >= RADIUS + 3) {
                    continue;
                }
                for (int y = Y - 4; y < Y; y++) {
                    if (maw(x, z, 0)) {
                        set(x, y, z, Blocks.AIR.defaultBlockState());
                    } else if (y < Y - 1) {
                        set(x, y, z, "fractured_limestone");
                    } else {
                        set(x, y, z, ground(x, z));
                    }
                }
            }
        }
    }

    /** Trodden paths between the cage, the adit and the shack; rough broken ground everywhere else. */
    private BlockState ground(int x, int z) {
        double wander = 1.6 * noise(x, 7, z, 5);
        boolean ring = !maw(x, z, 2) && maw(x, z, 6 + (int) Math.round(wander));
        boolean toCage = Math.abs(x + wander) <= 2.5 && z > 12 && z < CAGE;
        boolean toAdit = Math.abs(x + wander) <= 2.5 && z < -12 && z > -30;
        boolean toShack = Math.abs(z + wander) <= 1.8 && x < -12 && x > -20;
        if (ring || toCage || toAdit || toShack) {
            double worn = hash(x, 1, z);
            return of(worn < 0.55 ? "polished_fractured_limestone" : worn < 0.8 ? "fractured_limestone_bricks"
                    : "cracked_fractured_limestone_bricks");
        }
        double patch = noise(x, 3, z, 6) + 0.35 * noise(x, 9, z, 2);
        if (patch > 0.4) {
            return of("cobbled_fractured_limestone");
        }
        if (patch < -0.45) {
            return Blocks.GRAVEL.defaultBlockState();
        }
        if (noise(x + 77, 5, z, 7) > 0.5) {
            return Blocks.DRIPSTONE_BLOCK.defaultBlockState();
        }
        return of("fractured_limestone");
    }

    /** Where buildings and paths are, so rock and litter stay off them. */
    private static boolean kept(int x, int z) {
        boolean cage = Math.abs(x) <= 4 && Math.abs(z - CAGE) <= 4;
        boolean shack = x >= -31 && x <= -15 && Math.abs(z) <= 7;
        boolean adit = Math.abs(x) <= 5 && z <= -20;
        boolean path = (Math.abs(x) <= 3 && z > 0) || (Math.abs(z) <= 2 && x < 0);
        return cage || shack || adit || path || maw(x, z, 6);
    }

    /** Broken rock heaped against the walls, so the floor never meets them in a straight line. */
    private void talus() {
        for (int x = -REACH; x <= REACH; x++) {
            for (int z = -REACH; z <= REACH; z++) {
                double r = reach(x, Y, z);
                if (r >= RADIUS || kept(x, z)) {
                    continue;
                }
                double height = (r - (RADIUS - 8)) * 0.45 + 1.8 * noise(x, 11, z, 4) - 0.6;
                int y = Y;
                while (y - Y < (int) height && air(x, y, z)) {
                    set(x, y, z, hash(x, y, z) < 0.6 ? "cobbled_fractured_limestone" : "fractured_limestone");
                    y++;
                }
                if (height - (int) height > 0.45 && height > 0 && grounded(x, y, z)) {
                    double kind = hash(x, y + 3, z);
                    if (kind < 0.45) {
                        set(x, y, z, "cobbled_fractured_limestone_slab");
                    } else if (kind < 0.7) {
                        Direction out = Direction.from2DDataValue((int) (hash(x, y, z + 5) * 4));
                        set(x, y, z, of("cobbled_fractured_limestone_stairs").setValue(StairBlock.FACING, out));
                    }
                }
            }
        }
    }

    private void speleothem(int x, int y, int z, Direction tip, int length) {
        for (int i = 0; i < length; i++) {
            int at = y + tip.getStepY() * i;
            if (!air(x, at, z)) {
                return;
            }
            int left = length - 1 - i;
            SpeleothemThickness thickness = left == 0 ? SpeleothemThickness.TIP : left == 1 ? SpeleothemThickness.FRUSTUM
                    : i == 0 ? SpeleothemThickness.BASE : SpeleothemThickness.MIDDLE;
            set(x, at, z, Blocks.POINTED_DRIPSTONE.defaultBlockState().setValue(PointedDripstoneBlock.TIP_DIRECTION, tip)
                    .setValue(PointedDripstoneBlock.THICKNESS, thickness));
        }
    }

    /** Stalactites from the roof, some on thick rock roots, and stalagmites along the edges. */
    private void spikes() {
        for (int x = -REACH; x <= REACH; x++) {
            for (int z = -REACH; z <= REACH; z++) {
                double pick = hash(x, 41, z);
                if (pick > 0.11 || reach(x, Y + 6, z) >= RADIUS - 1) {
                    continue;
                }
                int y = Y + 6;
                while (y < Y + 36 && air(x, y, z)) {
                    y++;
                }
                if (y >= Y + 36 || y <= Y + 8) {
                    continue;
                }
                int under = y - 1;
                boolean clearOfTower = Math.abs(x) > 12 || Math.abs(z) > 12 || under > Y + 19;
                if (!clearOfTower) {
                    continue;
                }
                if (pick < 0.018) {
                    int root = 2 + (int) (hash(x, 42, z) * 4);
                    for (int i = 0; i < root; i++) {
                        set(x, under - i, z, i < root / 2 ? "fractured_limestone" : "cobbled_fractured_limestone_wall");
                    }
                    under -= root;
                }
                speleothem(x, under, z, Direction.DOWN, 1 + (int) (hash(x, 43, z) * hash(x, 44, z) * 5));
                if (pick < 0.03 && !kept(x, z) && Math.sqrt(x * x + z * z) > 22) {
                    for (int floor = Y; floor < Y + 6; floor++) {
                        if (grounded(x, floor, z)) {
                            speleothem(x, floor, z, Direction.UP, 1 + (int) (hash(x, 45, z) * 3));
                            break;
                        }
                    }
                }
            }
        }
    }

    // ---- structures ----

    /** A mesh walkway and a railing around the edge of the Maw. */
    private void rim() {
        for (int x = -16; x <= 16; x++) {
            for (int z = -16; z <= 16; z++) {
                if (!maw(x, z, 0) && maw(x, z, 2)) {
                    set(x, Y - 1, z, maw(x, z, 1) || hash(x, 2, z) < 0.6 ? "catwalk_mesh" : "caution_trim");
                }
            }
        }
        for (int x = -16; x <= 16; x++) {
            for (int z = -16; z <= 16; z++) {
                boolean edge = !maw(x, z, 0) && (maw(x + 1, z, 0) || maw(x - 1, z, 0) || maw(x, z + 1, 0) || maw(x, z - 1, 0)
                        || maw(x + 1, z + 1, 0) || maw(x - 1, z - 1, 0) || maw(x + 1, z - 1, 0) || maw(x - 1, z + 1, 0));
                if (edge) {
                    set(x, Y, z, Blocks.IRON_BARS.defaultBlockState());
                }
            }
        }
        for (int x = -16; x <= 16; x++) {
            for (int z = -16; z <= 16; z++) {
                connect(x, Y, z);
            }
        }
        for (int x : new int[] {-4, 4}) {
            set(x, Y, 15, "warning_sign");
        }
    }

    private void connect(int x, int y, int z) {
        BlockState state = level.getBlockState(cursor.set(x, y, z));
        if (state.is(Blocks.IRON_BARS)) {
            level.setBlock(cursor, Block.updateFromNeighbourShapes(state, level, cursor), Block.UPDATE_CLIENTS);
        }
    }

    private void chain(int x, int from, int to, int z) {
        for (int y = from; y <= to; y++) {
            set(x, y, z, Blocks.IRON_CHAIN.defaultBlockState());
        }
    }

    private void lantern(int x, int y, int z) {
        set(x, y, z, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
    }

    private void winchTower() {
        int top = Y + 15;
        for (int x : new int[] {-10, 10}) {
            for (int z : new int[] {-10, 10}) {
                for (int y = Y; y <= top; y++) {
                    set(x, y, z, "steel_beam");
                }
                set(x, top + 1, z, "work_lamp");
            }
        }
        BlockState alongX = of("steel_beam").setValue(RotatedPillarBlock.AXIS, Direction.Axis.X);
        BlockState alongZ = of("steel_beam").setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z);
        for (int i = -9; i <= 9; i++) {
            set(i, top, -10, alongX);
            set(i, top, 10, alongX);
            set(i, top, 0, alongX);
            set(-10, top, i, alongZ);
            set(10, top, i, alongZ);
            if (i != 0) {
                set(0, top, i, alongZ);
            }
        }
        set(0, top, 0, "pulley_winch");
        for (int y = top - 1; y >= Y - 40; y--) {
            set(0, y, 0, "winch_cable");
        }
        set(0, Y - 41, 0, "elevator_platform");
        // Stray chains and lanterns hanging from the beams, at different lengths.
        int[][] hung = {{-5, 0, 3}, {6, 0, 5}, {-7, -10, 7}, {4, 10, 4}, {10, -5, 6}, {-10, 6, 2}, {0, 7, 8}};
        for (int[] h : hung) {
            chain(h[0], top - h[2], top - 1, h[1]);
            lantern(h[0], top - h[2] - 1, h[1]);
        }
    }

    /** Lamps set into the walls of the Maw, so its depth can be seen from the top. */
    private void mawLamps() {
        int step = 0;
        for (int y = Y - 8; y > -480; y -= 14, step++) {
            int side = step % 2 == 0 ? 13 : -13;
            set(side, y, step % 4 < 2 ? 3 : -3, "work_lamp");
            set(step % 4 < 2 ? -3 : 3, y - 7, side, "work_lamp");
        }
        for (int[] s : new int[][] {{13, 0}, {-13, 0}, {0, 13}, {0, -13}, {9, 9}, {-9, 9}, {9, -9}, {-9, -9}}) {
            set(s[0], Y - 3, s[1], "work_lamp");
        }
    }

    private void adit() {
        BlockState air = Blocks.AIR.defaultBlockState();
        // A rock face for the portal to be cut into.
        for (int x = -8; x <= 8; x++) {
            int high = 11 - Math.abs(x) / 2 + (int) (2 * noise(x, 13, 0, 3));
            for (int y = 0; y < high; y++) {
                for (int z = -34; z <= -29 + (hash(x, y, 17) < 0.35 ? 1 : 0); z++) {
                    set(x, Y + y, z, rock(x, Y + y, z));
                }
            }
        }
        for (int z = -28; z >= -62; z--) {
            boolean frame = (z + 28) % 5 == 0;
            for (int x = -3; x <= 3; x++) {
                for (int y = -1; y <= 5; y++) {
                    BlockState state;
                    boolean inside = Math.abs(x) <= 1 && y >= 0 && y <= 3;
                    if (inside) {
                        state = air;
                    } else if (y == -1) {
                        state = hash(x, 19, z) < 0.3 ? Blocks.GRAVEL.defaultBlockState() : of("cobbled_fractured_limestone");
                    } else if (frame && (Math.abs(x) == 2 && y <= 3 || Math.abs(x) <= 2 && y == 4)) {
                        state = Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState()
                                .setValue(RotatedPillarBlock.AXIS, y == 4 ? Direction.Axis.X : Direction.Axis.Y);
                    } else if (Math.abs(x) == 2 && y <= 3 && hash(x, y, z) < 0.45) {
                        // Bites out of the walls between the timbers.
                        state = air;
                    } else {
                        state = of(rock(x, Y + y, z));
                    }
                    set(x, Y + y, z, state);
                }
            }
            if (frame && (z + 28) % 10 == 0) {
                lantern(z % 20 == 0 ? -1 : 1, Y + 3, z);
            }
            set(0, Y, z, Blocks.RAIL.defaultBlockState());
            for (int x : new int[] {-1, 1}) {
                double litter = hash(x, 23, z);
                if (litter < 0.14) {
                    set(x, Y, z, "loose_rubble");
                } else if (litter < 0.28) {
                    set(x, Y, z, "pebbles");
                } else if (litter > 0.96) {
                    set(x, Y, z, "broken_planks");
                }
                if (hash(x, 29, z) < 0.04 && air(x, Y + 3, z)) {
                    set(x, Y + 3, z, Blocks.COBWEB.defaultBlockState());
                }
            }
        }
        // The fall at the far end.
        for (int x = -2; x <= 2; x++) {
            for (int z = -62; z >= -63; z--) {
                for (int y = 0; y < 4; y++) {
                    if (z == -63 || y < 3 - Math.abs(x) || hash(x, y, z) < 0.3) {
                        set(x, Y + y, z, "cobbled_fractured_limestone");
                    }
                }
            }
        }
        set(1, Y, -60, "loose_rubble");
        set(-1, Y, -61, "loose_tools");
        for (int z = -27; z <= -18; z++) {
            set(0, Y, z, Blocks.RAIL.defaultBlockState());
        }
        // The portal face.
        for (int x : new int[] {-2, 2}) {
            for (int y = 0; y <= 3; y++) {
                set(x, Y + y, -28, "steel_beam");
                set(x, Y + y, -27, air);
            }
            set(x, Y + 4, -28, "work_lamp");
        }
        for (int x = -1; x <= 1; x++) {
            set(x, Y + 4, -28, "caution_trim");
        }
        set(-3, Y, -26, "warning_sign");
        set(3, Y, -26, "warning_sign");
    }

    private void shack() {
        int west = -27;
        int east = -20;
        BlockState planks = Blocks.SPRUCE_PLANKS.defaultBlockState();
        BlockState log = Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState();
        for (int x = west - 1; x <= east + 3; x++) {
            for (int z = -6; z <= 6; z++) {
                for (int y = 0; y <= 10; y++) {
                    set(x, Y + y, z, Blocks.AIR.defaultBlockState());
                }
                set(x, Y - 1, z, x <= east + 2 && Math.abs(z) <= 4 ? planks : of("cobbled_fractured_limestone"));
            }
        }
        for (int x = west; x <= east; x++) {
            for (int z = -4; z <= 4; z++) {
                boolean wall = x == west || x == east || Math.abs(z) == 4;
                boolean corner = (x == west || x == east) && Math.abs(z) == 4;
                for (int y = Y; y < Y + 4; y++) {
                    if (corner) {
                        set(x, y, z, log);
                    } else if (wall) {
                        boolean window = y == Y + 1 && Math.floorMod(x + z, 3) == 0;
                        set(x, y, z, window ? Blocks.IRON_BARS.defaultBlockState() : planks);
                    }
                }
            }
        }
        // A pitched roof with a ridge running north to south and boarded gables.
        for (int i = 0; i <= 4; i++) {
            for (int z = -5; z <= 5; z++) {
                set(west - 1 + i, Y + 4 + i, z, Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.EAST));
                set(east + 1 - i, Y + 4 + i, z, Blocks.SPRUCE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.WEST));
            }
            for (int x = west + i; x <= east - i; x++) {
                set(x, Y + 4 + i, -4, planks);
                set(x, Y + 4 + i, 4, planks);
            }
        }
        BlockState door = Blocks.SPRUCE_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.WEST);
        set(east, Y, 0, door);
        set(east, Y + 1, 0, door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        for (int x = west; x <= east; x++) {
            for (int z = -4; z <= 4; z++) {
                connect(x, Y + 1, z);
            }
        }
        // The porch.
        for (int z : new int[] {-3, 3}) {
            for (int y = 0; y < 3; y++) {
                set(east + 2, Y + y, z, Blocks.SPRUCE_FENCE.defaultBlockState());
            }
        }
        for (int z = -3; z <= 3; z++) {
            set(east + 1, Y + 3, z, Blocks.SPRUCE_SLAB.defaultBlockState());
            set(east + 2, Y + 3, z, Blocks.SPRUCE_SLAB.defaultBlockState());
        }
        lantern(east + 2, Y + 2, 1);
        set(west + 1, Y, -3, Blocks.CRAFTING_TABLE.defaultBlockState());
        set(west + 2, Y, -3, Blocks.FURNACE.defaultBlockState());
        set((west + east) / 2, Y + 7, 0, Blocks.IRON_CHAIN.defaultBlockState());
        chain((west + east) / 2, Y + 4, Y + 7, 0);
        lantern((west + east) / 2, Y + 3, 0);
        barrel(west + 1, Y, 3, "surveyor_helmet", "surveyor_harness", "surveyor_trousers", "surveyor_boots");
        barrel(west + 2, Y, 3, "mining_hammer", "depth_gauge", "anchor_rope", "flare_gun", "flare_shell");
        // Air for the trip down.
        barrel(west + 3, Y, 3, "respirator_mask", "clean_filter", "clean_filter", "clean_filter", "clean_filter", "pressure_tank", "coolant_pack", "pressure_cell");
        set(west + 1, Y, 0, "rope_coil");
        set(west + 4, Y, -3, "supply_crate");
        set(west + 3, Y, 2, "loose_tools");
        set(east + 1, Y, -3, "supply_crate");
        set(east + 1, Y, 3, "ore_crate");
    }

    private void barrel(int x, int y, int z, String... items) {
        set(x, y, z, Blocks.BARREL.defaultBlockState());
        if (level.getBlockEntity(cursor.set(x, y, z)) instanceof Container container) {
            for (int i = 0; i < items.length; i++) {
                container.setItem(i, new ItemStack(ModContent.items().get(items[i])));
            }
        }
    }

    private void campfire() {
        int x = -13;
        int z = 17;
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                // A scorched, ragged ring of ground round the fire.
                if (Math.abs(dx) + Math.abs(dz) + 2 * hash(dx, 32, dz) < 3.5) {
                    set(x + dx, Y - 1, z + dz, hash(dx, 31, dz) < 0.3 ? Blocks.GRAVEL.defaultBlockState()
                            : of("cobbled_fractured_limestone"));
                }
                for (int y = 0; y < 4; y++) {
                    set(x + dx, Y + y, z + dz, Blocks.AIR.defaultBlockState());
                }
            }
        }
        set(x, Y, z, Blocks.CAMPFIRE.defaultBlockState());
        BlockState seat = Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState();
        for (int i = -1; i <= 0; i++) {
            set(x + i, Y, z - 2, seat.setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
            set(x - 2, Y, z + i + 1, seat.setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z));
        }
        prop(x + 2, z - 1, "supply_crate");
        prop(x + 2, z + 1, "pebbles");
    }

    /** Lamp posts of different heights, and lamps on chains from the roof. */
    private void lamps() {
        int[][] posts = {{-19, -18, 3}, {20, -16, 2}, {-19, 20, 2}, {18, 19, 4}, {27, 1, 3}, {-9, -23, 2}, {8, -22, 3},
                {-9, 27, 3}, {11, 25, 2}, {25, -11, 4}, {-24, -13, 3}};
        for (int[] post : posts) {
            int y = Y;
            while (y < Y + 8 && !air(post[0], y, post[1])) {
                y++;
            }
            for (int i = 0; i < post[2]; i++) {
                set(post[0], y + i, post[1], Blocks.SPRUCE_FENCE.defaultBlockState());
            }
            set(post[0], y + post[2], post[1], "work_lamp");
        }
        int[][] hung = {{-15, -15}, {15, -15}, {-15, 15}, {15, 15}, {0, -18}, {19, 0}, {-17, 3}, {2, 16}, {-5, -5}, {5, 5},
                {24, 14}, {-22, -22}};
        for (int[] spot : hung) {
            int top = Y + 9;
            while (top < Y + 36 && air(spot[0], top, spot[1])) {
                top++;
            }
            int lamp = Math.max(Y + 8, top - 6 - (int) (hash(spot[0], 37, spot[1]) * 6));
            if (lamp < top - 1 && air(spot[0], lamp, spot[1])) {
                chain(spot[0], lamp + 1, top - 1, spot[1]);
                set(spot[0], lamp, spot[1], "work_lamp");
            }
        }
    }

    private void cage() {
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                boolean edge = Math.abs(x) == 2 || Math.abs(z) == 2;
                set(x, Y - 1, CAGE + z, edge ? "caution_trim" : "riveted_plating");
                for (int y = Y; y <= Y + 4; y++) {
                    set(x, y, CAGE + z, Blocks.AIR.defaultBlockState());
                }
            }
        }
        for (int x : new int[] {-2, 2}) {
            for (int z : new int[] {-2, 2}) {
                for (int y = Y; y <= Y + 4; y++) {
                    set(x, y, CAGE + z, "steel_beam");
                }
            }
        }
        BlockState alongX = of("steel_beam").setValue(RotatedPillarBlock.AXIS, Direction.Axis.X);
        for (int i = -1; i <= 1; i++) {
            set(i, Y + 4, CAGE - 2, alongX);
            set(i, Y + 4, CAGE + 2, alongX);
        }
        for (int i = -2; i <= 2; i++) {
            if (i != 0) {
                set(i, Y + 4, CAGE, alongX);
            }
            set(i, Y, CAGE + 2, i == -2 || i == 2 ? of("steel_beam") : Blocks.IRON_BARS.defaultBlockState());
        }
        set(0, Y + 4, CAGE, "pulley_winch");
        for (int y = Y + 5; y < Y + 36 && air(0, y, CAGE); y++) {
            set(0, y, CAGE, "winch_cable");
        }
        set(0, Y + 3, CAGE - 2, "work_lamp");
        for (int i = -2; i <= 2; i++) {
            connect(i, Y, CAGE + 2);
        }
    }

    // ---- litter ----

    private void clutter() {
        // Heaps where people work.
        Object[][] placed = {
                {4, 20, "supply_crate"}, {4, 21, "supply_crate"}, {5, 21, "rope_coil"}, {-4, 23, "cable_drum"},
                {-5, 24, "ore_crate"}, {4, 24, "loose_tools"}, {-4, 19, "broken_planks"},
                {-12, -12, "rope_coil"}, {12, -11, "cable_drum"}, {12, 11, "supply_crate"}, {11, 12, "loose_tools"},
                {-5, -23, "ore_crate"}, {-6, -22, "ore_crate"}, {-5, -21, "loose_rubble"}, {5, -22, "supply_crate"},
                {6, -23, "cable_drum"}, {4, -20, "loose_tools"}, {-4, -25, "broken_planks"},
                {-17, -8, "cable_drum"}, {-18, -9, "supply_crate"}, {-16, 7, "broken_planks"}, {-18, 8, "rope_coil"},
                {19, -4, "ore_crate"}, {20, -5, "supply_crate"}, {20, -3, "loose_tools"}, {21, -4, "loose_rubble"}};
        for (Object[] p : placed) {
            prop((Integer) p[0], (Integer) p[1], (String) p[2]);
        }
        // Fallen rock: thick by the walls, thin where people walk.
        for (int x = -REACH; x <= REACH; x++) {
            for (int z = -REACH; z <= REACH; z++) {
                double r = reach(x, Y, z);
                if (r >= RADIUS || maw(x, z, 2) || (Math.abs(x) <= 3 && Math.abs(z - CAGE) <= 3)
                        || (x >= -28 && x <= -18 && Math.abs(z) <= 5) || (Math.abs(x) <= 1 && z < -10)) {
                    continue;
                }
                double pick = hash(x, 47, z);
                double near = Math.max(0, (r - 20) / 14);
                for (int y = Y; y < Y + 8; y++) {
                    if (grounded(x, y, z)) {
                        if (pick < 0.02 + 0.16 * near) {
                            set(x, y, z, "loose_rubble");
                        } else if (pick < 0.08 + 0.32 * near) {
                            set(x, y, z, "pebbles");
                        } else if (pick > 0.992) {
                            set(x, y, z, "broken_planks");
                        }
                        break;
                    }
                }
            }
        }
    }
}
