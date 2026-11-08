package dev.thomascheng.petio.petio.ui.components

import kotlin.test.Test
import kotlin.test.assertEquals

class PetioFitnessRingsTest {

    @Test
    fun testRingSweepClamping() {
        assertEquals(0f, calculateRingSweep(0f))
        assertEquals(180f, calculateRingSweep(0.5f))
        assertEquals(360f, calculateRingSweep(1.0f))
        // Cap single-revolution preview at 360f
        assertEquals(360f, calculateRingSweep(1.5f))
    }

    @Test
    fun testAverageRingCompletion() {
        // (1.0 + 0.5 + 0.5) / 3 = 66.6% -> 67%
        val avg = calculateAverageCompletion(1.0f, 0.5f, 0.5f)
        assertEquals(67, avg)
    }
}
