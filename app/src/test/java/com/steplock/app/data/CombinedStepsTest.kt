package com.steplock.app.data

import org.junit.Assert.assertEquals
import org.junit.Test

/** 폰 센서 걸음 + Health Connect 걸음 → 오늘 걸음([combinedSteps]). */
class CombinedStepsTest {

    @Test
    fun `센서가 0이면 삼성 헬스 걸음을 쓴다`() {
        assertEquals(4_210, combinedSteps(sensorSteps = 0, healthSteps = 4_210))
    }

    @Test
    fun `헬스 권한이 없으면 센서 걸음 그대로`() {
        assertEquals(3_000, combinedSteps(sensorSteps = 3_000, healthSteps = 0))
    }

    @Test
    fun `같은 걸음을 두 곳이 세도 더하지 않고 큰 쪽`() {
        assertEquals(5_240, combinedSteps(sensorSteps = 5_240, healthSteps = 5_100))
        assertEquals(5_300, combinedSteps(sensorSteps = 5_240, healthSteps = 5_300))
    }

    @Test
    fun `음수는 0으로 본다`() {
        assertEquals(0, combinedSteps(sensorSteps = -1, healthSteps = -5))
    }

    @Test
    fun `센서가 첫 값을 주기 전에는 기록해 둔 걸음에서 이어 간다`() {
        assertEquals(8_120, combinedSteps(sensorSteps = 0, healthSteps = 0, recordedToday = 8_120))
        assertEquals(8_150, combinedSteps(sensorSteps = 8_150, healthSteps = 0, recordedToday = 8_120))
    }
}
