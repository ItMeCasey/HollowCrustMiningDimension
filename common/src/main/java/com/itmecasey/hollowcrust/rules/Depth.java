package com.itmecasey.hollowcrust.rules;

/** What the depth of the Hollow Crust means: which layer a height is in, and how much light it swallows. */
public final class Depth {
    /** Below these heights the air is thin, the rock is hot (down to the pressure line) and the pressure crushes. */
    public static final int THIN_BELOW = 256;
    public static final int HOT_BELOW = 0;
    public static final int CRUSH_BELOW = -256;
    public static final int TOP = 512;
    public static final int BOTTOM = -512;

    private Depth() {
    }

    /** The layer's translation key suffix, which is also the id of its HUD badge art. */
    public static String layer(double y) {
        if (y >= THIN_BELOW) {
            return "fractured_limestone";
        }
        if (y >= HOT_BELOW) {
            return "columnar_basalt";
        }
        if (y >= CRUSH_BELOW) {
            return "thermal_gneiss";
        }
        return y >= -400 ? "compressed_slag" : "core_obsidian";
    }

    public static boolean thinAir(double y) {
        return y < THIN_BELOW;
    }

    public static boolean hot(double y) {
        return y < HOT_BELOW && y >= CRUSH_BELOW;
    }

    public static boolean crushing(double y) {
        return y < CRUSH_BELOW;
    }

    /** Light levels swallowed at this height: none in the Upper Shaft, one more for every 96 blocks under it, 8 at most. */
    public static int dimming(int y) {
        return y >= THIN_BELOW ? 0 : Math.min(8, (THIN_BELOW - y) / 96 + 1);
    }

    /** A light source's level at this height. A light never goes out entirely. */
    public static int dim(int emission, int y) {
        return Math.max(Math.min(emission, 3), emission - dimming(y));
    }
}
