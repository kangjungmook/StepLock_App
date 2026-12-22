package com.steplock.app.data

import org.junit.Assert.assertEquals
import org.junit.Test

class WalkEstimateTest {
    @Test
    fun `걸음으로 거리와 칼로리와 시간을 어림한다`() {
        val walk = estimateWalk(5_240)
        assertEquals(3.406, walk.kilometers, 0.001)
        assertEquals(210, walk.kcal)
        assertEquals(52, walk.minutes)
    }

    @Test
    fun `음수 걸음은 0으로 본다`() {
        assertEquals(WalkEstimate(0.0, 0, 0), estimateWalk(-5))
    }

    @Test
    fun `남은 걸음이 있으면 최소 1분이다`() {
        assertEquals(0, minutesToWalk(0))
        assertEquals(0, minutesToWalk(-10))
        assertEquals(1, minutesToWalk(3))
        assertEquals(28, minutesToWalk(2_760))
    }
}
