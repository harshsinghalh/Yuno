package com.yuno

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SakugaPullPhysicsTest {
    @Test fun upstreamPullMapping() {
        assertEquals(0f, SakugaPullPhysics.eased(-10f), .0001f)
        assertEquals(56f, SakugaPullPhysics.eased(56f), .0001f)
        assertEquals(72f, SakugaPullPhysics.eased(72f), .0001f)
        assertEquals(94.08f, SakugaPullPhysics.eased(118f), .0001f)
        assertEquals(94.08f, SakugaPullPhysics.eased(500f), .0001f)
    }
    @Test fun reversesWithoutJumpAtResistanceKnee() {
        for (raw in 0..118) assertEquals(raw.toFloat(),
            SakugaPullPhysics.rawForEased(SakugaPullPhysics.eased(raw.toFloat())), .001f)
    }
    @Test fun feedGapCollapsesAndReservesActiveSpace() {
        assertEquals(0f, SakugaPullPhysics.gap(0f, false, 0f), .0001f)
        assertTrue(SakugaPullPhysics.gap(56f, false, 0f) > 70f)
        assertEquals(48f, SakugaPullPhysics.gap(0f, true, 0f), .0001f)
        assertEquals(78f, SakugaPullPhysics.gap(0f, false, 1f), .0001f)
    }
}
