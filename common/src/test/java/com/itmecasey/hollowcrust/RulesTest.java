package com.itmecasey.hollowcrust;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.itmecasey.hollowcrust.rules.Depth;
import com.itmecasey.hollowcrust.rules.Vitals;
import org.junit.jupiter.api.Test;

class RulesTest {
    private static final Vitals.Gear MASK = new Vitals.Gear(true, false, false);
    private static final Vitals.Gear THERMAL = new Vitals.Gear(true, true, false);
    private static final Vitals.Gear ABYSSAL = new Vitals.Gear(true, false, true);

    private static void run(Vitals v, int seconds, boolean thin, boolean hot, boolean crush, Vitals.Gear gear) {
        for (int i = 0; i < seconds; i++) {
            v.second(thin, hot, crush, gear);
        }
    }

    @Test
    void layersFollowTheDesignBands() {
        assertEquals("fractured_limestone", Depth.layer(256));
        assertEquals("columnar_basalt", Depth.layer(255));
        assertEquals("columnar_basalt", Depth.layer(0));
        assertEquals("thermal_gneiss", Depth.layer(-1));
        assertEquals("thermal_gneiss", Depth.layer(-256));
        assertEquals("compressed_slag", Depth.layer(-257));
        assertEquals("core_obsidian", Depth.layer(-401));
        assertTrue(Depth.hot(-1) && !Depth.hot(0) && !Depth.hot(-257));
        assertTrue(Depth.crushing(-257) && !Depth.crushing(-256));
    }

    @Test
    void lightDimsWithDepthButNeverGoesOut() {
        assertEquals(14, Depth.dim(14, 440));
        assertEquals(14, Depth.dim(14, 256));
        assertEquals(13, Depth.dim(14, 255));
        int last = 15;
        for (int y = 255; y >= Depth.BOTTOM; y--) {
            int now = Depth.dim(15, y);
            assertTrue(now <= last);
            last = now;
        }
        assertEquals(7, Depth.dim(15, -512));
        assertEquals(3, Depth.dim(7, -512));
        assertEquals(1, Depth.dim(1, -512));
        assertEquals(0, Depth.dim(0, -512));
    }

    @Test
    void airRunsOutAndComesBack() {
        Vitals v = new Vitals();
        run(v, Vitals.BREATH_SECONDS, true, false, false, Vitals.Gear.NONE);
        assertEquals(0, v.air);
        assertEquals(4, v.breathStage());
        run(v, 10, false, false, false, Vitals.Gear.NONE);
        assertEquals(Vitals.FULL, v.air);
        assertEquals(0, v.breathStage());
    }

    @Test
    void maskNeedsAFilter() {
        Vitals v = new Vitals();
        assertTrue(v.wantsFilter(true, MASK));
        assertFalse(v.wantsFilter(false, MASK));
        assertFalse(v.wantsFilter(true, Vitals.Gear.NONE));
        v.filter = Vitals.FILTER_SECONDS;
        run(v, 100, true, false, false, MASK);
        assertEquals(Vitals.FULL, v.air);
        assertEquals(Vitals.FILTER_SECONDS - 100, v.filter);
    }

    @Test
    void heatNeedsSuitAndCoolant() {
        Vitals bare = new Vitals();
        run(bare, Vitals.HEAT_SECONDS, false, true, false, Vitals.Gear.NONE);
        assertEquals(Vitals.FULL, bare.heat);
        assertEquals(3, Vitals.strain(bare.heat));
        Vitals dry = new Vitals();
        run(dry, Vitals.HEAT_SECONDS, false, true, false, THERMAL);
        assertTrue(dry.heat > 30 && dry.heat < 35, "heat " + dry.heat);
        Vitals cooled = new Vitals();
        cooled.coolant = Vitals.COOLANT_SECONDS;
        run(cooled, 200, false, true, false, THERMAL);
        assertEquals(0, cooled.heat);
        assertEquals(Vitals.COOLANT_SECONDS - 200, cooled.coolant);
    }

    @Test
    void pressureNeedsSuitAndCell() {
        Vitals bare = new Vitals();
        run(bare, Vitals.PRESSURE_SECONDS, false, false, true, Vitals.Gear.NONE);
        assertEquals(Vitals.FULL, bare.pressure);
        Vitals suited = new Vitals();
        suited.cell = Vitals.CELL_SECONDS;
        run(suited, 100, false, false, true, ABYSSAL);
        assertEquals(0, suited.pressure);
        run(bare, 10, false, false, false, Vitals.Gear.NONE);
        assertEquals(0, bare.pressure);
    }

    @Test
    void savedVitalsLoadAgain() {
        Vitals v = new Vitals();
        v.air = 41.5;
        v.heat = 12;
        v.filter = 33;
        v.cell = 7;
        Vitals copy = new Vitals();
        copy.load(v.save());
        assertEquals(v.save(), copy.save());
        copy.load("junk");
        assertEquals(v.save(), copy.save());
        assertTrue(new Vitals().resting());
        assertFalse(v.resting());
    }
}
