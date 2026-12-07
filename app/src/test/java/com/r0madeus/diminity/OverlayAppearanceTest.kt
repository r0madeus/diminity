package com.r0madeus.diminity

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OverlayAppearanceTest {

    @Test
    fun zeroLevelsProduceTransparentBlack() {
        val result = calculateOverlayAppearance(dimLevel = 0.0f, blueFilterLevel = 0.0f)
        assertEquals(0, result.red)
        assertEquals(0, result.green)
        assertEquals(0, result.blue)
        assertEquals(0.0f, result.alpha, 0.0001f)
    }

    @Test
    fun pureDimmingProducesBlackWithClampedAlpha() {
        val result = calculateOverlayAppearance(dimLevel = 0.55f, blueFilterLevel = 0.0f)
        assertEquals(0, result.red)
        assertEquals(0, result.green)
        assertEquals(0, result.blue)
        assertEquals(0.55f, result.alpha, 0.0001f)
    }

    @Test
    fun outOfRangeInputsAreClampedToSafeBounds() {
        val low = calculateOverlayAppearance(dimLevel = -0.5f, blueFilterLevel = -1.0f)
        assertEquals(0.0f, low.alpha, 0.0001f)

        val high = calculateOverlayAppearance(dimLevel = 1.5f, blueFilterLevel = 2.0f)
        assertTrue(high.alpha <= 0.80f)
        assertEquals(0.80f, high.alpha, 0.0001f)
    }

    @Test
    fun blueFilterAddsWarmRgbTint() {
        val result = calculateOverlayAppearance(dimLevel = 0.0f, blueFilterLevel = 1.0f)
        assertEquals(255, result.red)
        assertEquals(185, result.green)
        assertEquals(85, result.blue)
        assertEquals(0.28f, result.alpha, 0.0001f)
    }

    @Test
    fun combinedDimAndBlueFilterNeverExceedsMaxAlpha() {
        val result = calculateOverlayAppearance(dimLevel = 0.80f, blueFilterLevel = 1.0f)
        assertEquals(0.80f, result.alpha, 0.0001f)
        assertTrue(result.red > 0)
        assertTrue(result.green > 0)
        assertTrue(result.blue > 0)
    }
}
