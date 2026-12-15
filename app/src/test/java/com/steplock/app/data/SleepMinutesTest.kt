package com.steplock.app.data

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset

/** 오늘 끝난 수면만, 겹치는 세션은 한 번만 세는 규칙([sleepMinutesEndingToday]). */
class SleepMinutesTest {

    private fun at(day: Int, hour: Int, minute: Int = 0): Instant =
        LocalDateTime.of(2026, 12, day, hour, minute).toInstant(ZoneOffset.UTC)

    private fun sleep(from: Instant, to: Instant) = SleepInterval(from, to)

    /** 2026-12-15 0시. */
    private val dayStart = at(15, 0)

    @Test
    fun `어젯밤 잠들어 오늘 깬 수면은 통째로 오늘 몫`() {
        val minutes = sleepMinutesEndingToday(
            listOf(sleep(at(14, 23), at(15, 7))),
            dayStart = dayStart,
            now = at(15, 9),
        )
        assertEquals(8 * 60, minutes)
    }

    @Test
    fun `밤이 되어도 어젯밤 수면이 줄지 않는다`() {
        // 예전 24시간 창은 22시 30분에 앞 30분이 잘려 7시간 30분이 됐습니다.
        val minutes = sleepMinutesEndingToday(
            listOf(sleep(at(14, 22), at(15, 6))),
            dayStart = dayStart,
            now = at(15, 22, 30),
        )
        assertEquals(8 * 60, minutes)
    }

    @Test
    fun `자정을 막 넘겼을 때 그저께 밤 수면은 세지 않는다`() {
        // 14일 아침에 깬 수면은 14일 몫입니다. 15일 0시 10분에 다시 세면 안 됩니다.
        val minutes = sleepMinutesEndingToday(
            listOf(sleep(at(13, 23), at(14, 7))),
            dayStart = dayStart,
            now = at(15, 0, 10),
        )
        assertEquals(0, minutes)
    }

    @Test
    fun `두 앱이 같은 밤을 기록해도 한 번만 센다`() {
        val minutes = sleepMinutesEndingToday(
            listOf(
                sleep(at(14, 23), at(15, 7)),
                sleep(at(14, 23, 10), at(15, 6, 50)),
            ),
            dayStart = dayStart,
            now = at(15, 9),
        )
        assertEquals(8 * 60, minutes)
    }

    @Test
    fun `일부만 겹치면 합친 구간을 센다`() {
        val minutes = sleepMinutesEndingToday(
            listOf(
                sleep(at(15, 1), at(15, 5)),
                sleep(at(15, 4), at(15, 8)),
            ),
            dayStart = dayStart,
            now = at(15, 9),
        )
        assertEquals(7 * 60, minutes)
    }

    @Test
    fun `밤잠과 낮잠은 떨어져 있으면 더한다`() {
        val minutes = sleepMinutesEndingToday(
            listOf(
                sleep(at(15, 0, 30), at(15, 6, 30)),
                sleep(at(15, 14), at(15, 14, 40)),
            ),
            dayStart = dayStart,
            now = at(15, 18),
        )
        assertEquals(6 * 60 + 40, minutes)
    }

    @Test
    fun `지금보다 늦게 끝나는 것으로 적힌 세션은 지금까지만`() {
        val minutes = sleepMinutesEndingToday(
            listOf(sleep(at(15, 1), at(15, 9))),
            dayStart = dayStart,
            now = at(15, 6),
        )
        assertEquals(5 * 60, minutes)
    }

    @Test
    fun `잘못 기록된 아주 긴 세션은 하루 전까지만 인정한다`() {
        val minutes = sleepMinutesEndingToday(
            listOf(sleep(at(12, 0), at(15, 6))),
            dayStart = dayStart,
            now = at(15, 9),
        )
        assertEquals(30 * 60, minutes)
    }

    @Test
    fun `세션이 없으면 0`() {
        assertEquals(0, sleepMinutesEndingToday(emptyList(), dayStart, at(15, 9)))
    }
}
