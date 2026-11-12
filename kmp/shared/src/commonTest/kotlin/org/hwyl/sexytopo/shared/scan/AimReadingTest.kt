package org.hwyl.sexytopo.shared.scan

import kotlin.test.Test
import kotlin.test.assertEquals

class AimReadingTest {

    private val flat = List(25) { 2f + it * 0.001f }

    @Test
    fun aWholePatchOfFlatRockTheLidarTrustsIsGood() {
        assertEquals(AimReading.GOOD, AimReading.of(25, flat, trusted = 25, minimum = 5))
    }

    @Test
    fun tooLittleInRangeIsNoReading() {
        assertEquals(AimReading.NONE, AimReading.of(25, flat.take(4), trusted = 4, minimum = 5))
        assertEquals(AimReading.NONE, AimReading.of(25, emptyList(), trusted = 0, minimum = 5))
    }

    @Test
    fun aDistanceFromOnlyAFewPixelsIsPoor() {
        assertEquals(AimReading.POOR, AimReading.of(25, flat.take(8), trusted = 8, minimum = 5))
    }

    @Test
    fun readingsTheLidarDoubtsArePoor() {
        assertEquals(AimReading.POOR, AimReading.of(25, flat, trusted = 12, minimum = 5))
        assertEquals(AimReading.GOOD, AimReading.of(25, flat, trusted = 13, minimum = 5))
    }

    @Test
    fun aPatchAcrossAnEdgeIsPoor() {
        val edge = List(13) { 1.5f } + List(12) { 3f }
        assertEquals(AimReading.POOR, AimReading.of(25, edge, trusted = 25, minimum = 5))
    }

    @Test
    fun aFewStrayPixelsDoNotMakeItPoor() {
        val stray = List(24) { 2f } + 4.9f
        assertEquals(AimReading.GOOD, AimReading.of(25, stray, trusted = 25, minimum = 5))
    }
}
