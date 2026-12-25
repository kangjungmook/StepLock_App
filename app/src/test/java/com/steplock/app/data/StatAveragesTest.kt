package com.steplock.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class StatAveragesTest {

    private val today = LocalDate.of(2026, 12, 25)

    private fun day(steps: Int = 0, sleep: Int = 0, focus: Int = 0, usage: Int = 0, locked: Int = 0) =
        DailyStat("d", null, today, steps, sleep, focus, usage, locked)

    /** 마지막이 오늘인 [size] 일. 앞은 화면이 하듯 빈 날로 채웁니다. */
    private fun days(size: Int, vararg recent: DailyStat): List<DailyStat> =
        (List(size - recent.size) { day() } + recent)
            .mapIndexed { i, it -> it.copy(date = today.minusDays((size - 1 - i).toLong())) }

    @Test
    fun `앱을 쓰기 전 빈 날로 나누지 않는다`() {
        val average = statAverages(days(30, day(steps = 8_000), day(steps = 6_000), day(steps = 100)))
        assertEquals(7_000, average.steps)
        assertFalse(average.todayOnly)
    }

    @Test
    fun `걸음과 수면은 못 센 날을 뺀다`() {
        val average = statAverages(
            days(7, day(steps = 8_000, sleep = 420), day(steps = 0, sleep = 0), day(steps = 6_000), day()),
        )
        assertEquals(7_000, average.steps)
        assertEquals(420, average.sleepMinutes)
    }

    @Test
    fun `집중을 안 한 날은 0회로 세고 소수점을 남긴다`() {
        // 가운데 빈 날은 폰이 꺼져 있던 날이라 세지 않습니다.
        val average = statAverages(days(7, day(steps = 1, focus = 3), day(), day(steps = 1), day(focus = 4)))
        assertEquals(1.5, average.sessions!!, 0.001)
    }

    @Test
    fun `사용 시간은 그 기록을 시작한 날부터 센다`() {
        val average = statAverages(
            days(7, day(steps = 5_000), day(steps = 5_000, usage = 60, locked = 300), day(steps = 5_000), day()),
        )
        assertEquals(30, average.blockedUsageMinutes)
        assertEquals(150, average.lockedMinutes)
    }

    @Test
    fun `지난 기록이 없으면 오늘 값을 보여 준다`() {
        val average = statAverages(days(30, day(steps = 1_200)))
        assertTrue(average.todayOnly)
        assertEquals(1_200, average.steps)
        assertNull(average.sleepMinutes)
        assertNull(average.blockedUsageMinutes)
    }

    @Test
    fun `빈 목록에서도 죽지 않는다`() {
        assertNull(statAverages(emptyList()).steps)
        assertNull(comparableLastWeek(emptyList()))
    }

    @Test
    fun `지난주는 그 이레를 통째로 기록했을 때만 견준다`() {
        val walked = Array(14) { day(steps = 5_000) }
        assertEquals(35_000, comparableLastWeek(days(30, *walked))!!.sumOf { it.steps })
        // 지난주 중간에 앱을 깐 경우.
        assertNull(comparableLastWeek(days(30, *walked.copyOf(13).requireNoNulls())))
        // 지난 이레에 한 걸음도 못 센 경우.
        assertNull(comparableLastWeek(days(30, day(steps = 5_000), *Array(7) { day() }, *Array(7) { day(steps = 1) })))
    }
}
