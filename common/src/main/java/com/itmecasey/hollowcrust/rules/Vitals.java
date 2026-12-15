package com.itmecasey.hollowcrust.rules;

/**
 * A player's air, heat and pressure and what is left in their consumables. Pure rules, one call per second; the game side
 * hands out the consumables, the effects and the damage.
 */
public final class Vitals {
    public static final double FULL = 100.0;
    /** Seconds unprotected from a full breath to none, from cool to heat stroke, and from none to crushed. */
    public static final int BREATH_SECONDS = 90;
    public static final int HEAT_SECONDS = 120;
    public static final int PRESSURE_SECONDS = 60;
    public static final int FILTER_SECONDS = 300;
    public static final int COOLANT_SECONDS = 300;
    public static final int CELL_SECONDS = 300;
    private static final double AIR_FILTERED = 2.0;
    private static final double AIR_OPEN = 10.0;
    private static final double RECOVER = 10.0;

    /** What a player is wearing, as far as the hazards care. */
    public record Gear(boolean filterHelmet, boolean thermalSuit, boolean abyssalSuit) {
        public static final Gear NONE = new Gear(false, false, false);
    }

    public double air = FULL;
    public double heat;
    public double pressure;
    public int filter;
    public int coolant;
    public int cell;

    public boolean wantsFilter(boolean thin, Gear gear) {
        return thin && gear.filterHelmet() && filter <= 0;
    }

    public boolean wantsCoolant(boolean hot, Gear gear) {
        return hot && gear.thermalSuit() && coolant <= 0;
    }

    public boolean wantsCell(boolean crushing, Gear gear) {
        return crushing && gear.abyssalSuit() && cell <= 0;
    }

    /** One second in a place with the given hazards. */
    public void second(boolean thin, boolean hot, boolean crushing, Gear gear) {
        if (!thin) {
            air = Math.min(FULL, air + AIR_OPEN);
        } else if (gear.filterHelmet() && filter > 0) {
            filter--;
            air = Math.min(FULL, air + AIR_FILTERED);
        } else {
            air = fall(air, FULL / BREATH_SECONDS);
        }

        if (!hot) {
            heat = fall(heat, RECOVER);
        } else if (gear.thermalSuit() && coolant > 0) {
            coolant--;
            heat = fall(heat, RECOVER);
        } else {
            // A thermal suit with no coolant still slows the heat to a third.
            heat = rise(heat, FULL / HEAT_SECONDS / (gear.thermalSuit() ? 3 : 1));
        }

        if (!crushing) {
            pressure = fall(pressure, RECOVER);
        } else if (gear.abyssalSuit() && cell > 0) {
            cell--;
            pressure = fall(pressure, RECOVER);
        } else {
            pressure = rise(pressure, FULL / PRESSURE_SECONDS / (gear.abyssalSuit() ? 3 : 1));
        }
    }

    /** 0 for calm, silent breathing, up to 4 for choking. */
    public int breathStage() {
        return air <= 0 ? 4 : air < 15 ? 3 : air < 35 ? 2 : air < 60 ? 1 : 0;
    }

    /** 0 fine, 1 strained (over half), 2 severe (over 80), 3 taking damage. */
    public static int strain(double level) {
        return level >= FULL ? 3 : level > 80 ? 2 : level > 50 ? 1 : 0;
    }

    public boolean resting() {
        return air >= FULL && heat <= 0 && pressure <= 0 && filter <= 0 && coolant <= 0 && cell <= 0;
    }

    public String save() {
        return air + "|" + heat + "|" + pressure + "|" + filter + "|" + coolant + "|" + cell;
    }

    /** Reads what {@link #save} wrote; anything else leaves a rested player. */
    public void load(String saved) {
        String[] p = saved.split("\\|");
        if (p.length != 6) {
            return;
        }
        try {
            air = clamp(Double.parseDouble(p[0]));
            heat = clamp(Double.parseDouble(p[1]));
            pressure = clamp(Double.parseDouble(p[2]));
            filter = Integer.parseInt(p[3]);
            coolant = Integer.parseInt(p[4]);
            cell = Integer.parseInt(p[5]);
        } catch (NumberFormatException e) {
            air = FULL;
        }
    }

    private static double clamp(double v) {
        return Math.max(0, Math.min(FULL, v));
    }

    private static double fall(double value, double by) {
        double next = value - by;
        return next < 0.001 ? 0 : next;
    }

    private static double rise(double value, double by) {
        double next = value + by;
        return next > FULL - 0.001 ? FULL : next;
    }
}
