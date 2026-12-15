package com.steplock.app.data

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

/** 다음 자정까지 남은 시간([millisUntilNextDay]). 자정에 다시 계산하는 기준입니다. */
class DayClockTest {

    private val seoul = ZoneId.of("Asia/Seoul")

    @Test
    fun `자정 1초 전이면 1초`() {
        val now = LocalDateTime.of(2026, 12, 15, 23, 59, 59).atZone(seoul)
        assertEquals(1_000L, millisUntilNextDay(now))
    }

    @Test
    fun `자정 정각이면 하루 뒤`() {
        val now = LocalDateTime.of(2026, 12, 16, 0, 0).atZone(seoul)
        assertEquals(24 * 60 * 60_000L, millisUntilNextDay(now))
    }

    @Test
    fun `일광 절약 시간이 시작되는 날은 23시간`() {
        // 미국 동부: 2026-03-08 02시에 03시로 건너뜁니다.
        val newYork = ZoneId.of("America/New_York")
        val now = LocalDateTime.of(2026, 3, 8, 0, 0).atZone(newYork)
        assertEquals(23 * 60 * 60_000L, millisUntilNextDay(now))
    }
}
