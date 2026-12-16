package com.itmecasey.hollowcrust.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class DensityTest {
    private static int best(int y) {
        return Density.roll(y, 0.0);
    }

    @Test
    void veinsGetDenserWithDepth() {
        assertEquals(0, best(400));
        assertEquals(0, best(0));
        assertEquals(1, best(-1));
        assertEquals(1, best(-256));
        assertEquals(2, best(-257));
        assertEquals(2, best(-400));
        assertEquals(3, best(-401));
        assertEquals(3, best(-512));
    }

    @Test
    void mostVeinsStayNormalOutsideTheCore() {
        assertEquals(0, Density.roll(-100, 0.5));
        assertEquals(0, Density.roll(-300, 0.5));
        assertEquals(1, Density.roll(-450, 0.5));
        assertEquals(0, Density.roll(-450, 0.99));
    }

    @Test
    void eachStepDropsOneMore() {
        assertEquals(1, Density.multiplier(0));
        assertEquals(4, Density.multiplier(Density.MAX));
    }
}
