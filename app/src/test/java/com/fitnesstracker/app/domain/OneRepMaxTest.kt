package com.fitnesstracker.app.domain

import com.fitnesstracker.app.domain.calculator.OneRepMax
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OneRepMaxTest {
    @Test
    fun `single rep returns exact weight`() {
        assertEquals(100.0, OneRepMax.estimateEpley(100.0, 1), 1e-6)
        assertEquals(62.5, OneRepMax.estimateEpley(62.5, 1), 1e-6)
    }

    @Test
    fun `multi rep uses epley formula`() {
        assertEquals(100.0 * (1.0 + 5.0 / 30.0), OneRepMax.estimateEpley(100.0, 5), 1e-6)
        assertEquals(80.0 * (1.0 + 10.0 / 30.0), OneRepMax.estimateEpley(80.0, 10), 1e-6)
        assertEquals(120.0 * (1.0 + 3.0 / 30.0), OneRepMax.estimateEpley(120.0, 3), 1e-6)
    }

    @Test
    fun `zero or negative inputs return zero`() {
        assertEquals(0.0, OneRepMax.estimateEpley(100.0, 0), 1e-6)
        assertEquals(0.0, OneRepMax.estimateEpley(100.0, -3), 1e-6)
        assertEquals(0.0, OneRepMax.estimateEpley(0.0, 8), 1e-6)
        assertEquals(0.0, OneRepMax.estimateEpley(-50.0, 5), 1e-6)
        assertEquals(0.0, OneRepMax.estimateEpley(Double.NaN, 5), 1e-6)
        assertEquals(0.0, OneRepMax.estimateEpley(Double.POSITIVE_INFINITY, 5), 1e-6)
    }

    @Test
    fun `isNewPr checks strictly greater than previous best`() {
        val prevBest = OneRepMax.estimateEpley(100.0, 5) // ~116.6667
        assertFalse(OneRepMax.isNewPr(100.0, 5, prevBest))
        assertFalse(OneRepMax.isNewPr(95.0, 5, prevBest))
        assertTrue(OneRepMax.isNewPr(100.0, 6, prevBest)) // 120.0
        assertTrue(OneRepMax.isNewPr(102.5, 5, prevBest))
        assertFalse(OneRepMax.isNewPr(0.0, 10, 0.0))
    }
}
