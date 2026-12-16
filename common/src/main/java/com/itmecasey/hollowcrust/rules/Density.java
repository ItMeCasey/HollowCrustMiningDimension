package com.itmecasey.hollowcrust.rules;

/**
 * How dense an ore vein is: 0 normal, 1 rich, 2 dense, 3 packed. Denser veins drop more, and grow more often the deeper
 * they are.
 */
public final class Density {
    public static final int MAX = 3;

    private Density() {
    }

    /** The density of a vein that starts at this height, for a roll from 0 (inclusive) to 1 (exclusive). */
    public static int roll(int y, double roll) {
        if (y >= Depth.HOT_BELOW) {
            return 0;
        }
        if (y >= Depth.CRUSH_BELOW) {
            return roll < 0.20 ? 1 : 0;
        }
        if (y >= -400) {
            return roll < 0.15 ? 2 : roll < 0.40 ? 1 : 0;
        }
        return roll < 0.15 ? 3 : roll < 0.40 ? 2 : roll < 0.65 ? 1 : 0;
    }

    /** How many times the normal drop a vein of this density gives. */
    public static int multiplier(int density) {
        return density + 1;
    }
}
