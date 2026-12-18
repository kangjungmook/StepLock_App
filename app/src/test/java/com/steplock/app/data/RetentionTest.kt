package com.steplock.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** 서버의 일별 기록을 "최근 30일분만" 남기는 경계. */
class RetentionTest {
    private val today = LocalDate.of(2026, 12, 18)

    @Test fun cutoffKeepsTodayAndPrevious29Days() {
        assertEquals(LocalDate.of(2026, 11, 19), retentionCutoff(today))
    }

    @Test fun boundaryDayIsKept() {
        val cutoff = retentionCutoff(today)
        assertTrue(isRetained(today, cutoff))
        assertTrue(isRetained(LocalDate.of(2026, 11, 19), cutoff))
        assertFalse(isRetained(LocalDate.of(2026, 11, 18), cutoff))
    }

    @Test fun exactlyThirtyDaysAreKept() {
        val cutoff = retentionCutoff(today)
        val kept = (0L until 40L).map { today.minusDays(it) }.count { isRetained(it, cutoff) }
        assertEquals(HISTORY_DAYS, kept)
    }

    @Test fun crossesYearBoundary() {
        assertEquals(LocalDate.of(2025, 12, 3), retentionCutoff(LocalDate.of(2026, 1, 1)))
    }
}
