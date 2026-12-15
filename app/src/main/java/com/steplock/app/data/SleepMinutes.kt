package com.steplock.app.data

import java.time.Duration
import java.time.Instant

/** 수면 세션 하나의 시작과 끝. 안드로이드 타입과 떼어 단위 테스트합니다(SleepMinutesTest). */
data class SleepInterval(val start: Instant, val end: Instant)

/**
 * **오늘 끝난** 수면을 분으로 합칩니다 — 건강 앱들이 "어젯밤 수면"을 깬 날의 몫으로
 * 치는 것과 같은 기준입니다.
 *
 * 전에는 "지금부터 거꾸로 24시간"에 걸친 수면을 잘라 더했습니다. 그러면
 * - 자정을 넘기자마자 **그저께 밤 수면이 오늘 몫**으로 들어가 아침까지 잠금이 풀려 있었고,
 * - 저녁이 되면 창이 밀려 어젯밤 수면 앞부분이 잘려 나가 **멀쩡히 채운 조건이 밤에 다시
 *   잠겼습니다**(22시~6시에 8시간 자고 목표가 8시간이면 22시 30분에 잠김).
 *
 * 그리고 **겹치는 세션은 한 번만** 셉니다. 삼성 헬스와 수면 앱이 같은 밤을 각각
 * 기록하면 Health Connect 에 세션이 두 개 들어오는데, 그냥 더하면 16시간을 잔 것이 됩니다.
 *
 * @param dayStart 오늘 0시. 이 뒤에 끝난 세션만 셉니다.
 * @param now 지금. 이보다 늦게 끝나는 것으로 적힌 세션은 지금까지만 셉니다.
 * @param lookBack 세션 시작을 얼마나 거슬러 인정할지. 잘못 기록된 아주 긴 세션을 묶어 둡니다.
 */
fun sleepMinutesEndingToday(
    sessions: List<SleepInterval>,
    dayStart: Instant,
    now: Instant,
    lookBack: Duration = Duration.ofHours(24),
): Int {
    val earliest = dayStart.minus(lookBack)
    val intervals = sessions
        .filter { it.end > dayStart }
        .map { SleepInterval(maxOf(it.start, earliest), minOf(it.end, now)) }
        .filter { it.end > it.start }
        .sortedBy { it.start }

    var totalMs = 0L
    var runStart: Instant? = null
    var runEnd: Instant? = null
    for (interval in intervals) {
        val end = runEnd
        if (runStart == null || end == null || interval.start > end) {
            if (runStart != null && end != null) totalMs += Duration.between(runStart, end).toMillis()
            runStart = interval.start
            runEnd = interval.end
        } else if (interval.end > end) {
            runEnd = interval.end
        }
    }
    val lastStart = runStart
    val lastEnd = runEnd
    if (lastStart != null && lastEnd != null) totalMs += Duration.between(lastStart, lastEnd).toMillis()
    return (totalMs / 60_000L).toInt()
}
