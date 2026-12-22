package com.steplock.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** 시간대별 걸음 — 언제 걸었는지 모르는 걸음을 지금 시간에 적지 않아야 합니다. */
class HourlyStepsTest {
    private val day = LocalDate.of(2026, 7, 26)

    @Test
    fun `지켜보는 동안 걸은 걸음은 적는다`() {
        assertTrue(belongsToThisHour(delta = 110, minutesSinceSeen = 1, minutesSinceChange = 1))
    }

    @Test
    fun `몰아서 들어온 걸음도 쉰 시간만큼 걸을 수 있는 양이면 적는다`() {
        // 삼성 헬스는 10분쯤 모았다가 한 번에 보냅니다.
        assertTrue(belongsToThisHour(delta = 1_000, minutesSinceSeen = 1, minutesSinceChange = 10))
    }

    @Test
    fun `오래 꺼져 있다 들어온 걸음은 적지 않는다`() {
        assertFalse(belongsToThisHour(delta = 3_000, minutesSinceSeen = 180, minutesSinceChange = 180))
        assertFalse(belongsToThisHour(delta = 3_000, minutesSinceSeen = null, minutesSinceChange = null))
    }

    @Test
    fun `지켜봤어도 걸을 수 없는 양이면 적지 않는다`() {
        // 오전에 5,000보를 걷고 오후에 Health Connect 를 연결한 경우.
        assertFalse(belongsToThisHour(delta = 5_000, minutesSinceSeen = 1, minutesSinceChange = 240))
    }

    @Test
    fun `늘지 않았거나 시계가 거꾸로 가면 후하게 치지 않는다`() {
        assertFalse(belongsToThisHour(delta = 0, minutesSinceSeen = 1, minutesSinceChange = 1))
        assertFalse(belongsToThisHour(delta = -20, minutesSinceSeen = 1, minutesSinceChange = 1))
        assertFalse(belongsToThisHour(delta = 900, minutesSinceSeen = -60, minutesSinceChange = -60))
    }

    @Test
    fun `같은 시간대에 더해지고 다른 시간대는 그대로다`() {
        var saved = addToHour(emptySet(), day, hour = 8, delta = 100)
        saved = addToHour(saved, day, hour = 8, delta = 50)
        saved = addToHour(saved, day, hour = 23, delta = 7)
        val hours = saved.mapNotNull(::decodeHours).toMap().getValue(day)
        assertEquals(HOURS_PER_DAY, hours.size)
        assertEquals(150, hours[8])
        assertEquals(7, hours[23])
        assertEquals(157, hours.sum())
    }

    @Test
    fun `최근 7일만 남긴다`() {
        var saved = emptySet<String>()
        repeat(10) { saved = addToHour(saved, day.plusDays(it.toLong()), hour = 9, delta = 1) }
        val dates = saved.mapNotNull(::decodeHours).map { it.first }.sorted()
        assertEquals(HOURLY_DAYS, dates.size)
        assertEquals(day.plusDays(3), dates.first())
        assertEquals(day.plusDays(9), dates.last())
    }

    @Test
    fun `깨진 줄은 건너뛴다`() {
        assertNull(decodeHours("2026-07-26|1,2,3"))
        assertNull(decodeHours("엉뚱한 값"))
        assertEquals(day to List(24) { it }, decodeHours(encodeHours(day, List(24) { it })))
    }
}
