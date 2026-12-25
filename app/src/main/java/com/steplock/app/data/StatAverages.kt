package com.steplock.app.data

/** 걸음 · 수면 · 집중 · 사용 가운데 하나라도 남은 날인지. */
val DailyStat.hasAnything: Boolean
    get() = steps > 0 || sleepMinutes > 0 || pomodoroSessions > 0 ||
        blockedUsageMinutes > 0 || lockedMinutes > 0

/**
 * 기록 화면의 "하루 평균". 평균 낼 날이 없는 값은 null 입니다.
 *
 * 화면에 넘어오는 목록은 빈 날을 0으로 채운 일곱 칸 · 서른 칸이라, 칸 수로 그냥 나누면
 * 안 됩니다. 앱을 사흘 쓴 사람의 월간 평균이 실제의 10분의 1로 보였습니다.
 *
 * @param todayOnly 지난 기록이 없어 오늘 값만으로 낸 것인지.
 */
data class StatAverages(
    val steps: Int?,
    val sleepMinutes: Int?,
    val sessions: Double?,
    val blockedUsageMinutes: Int?,
    val lockedMinutes: Int?,
    val todayOnly: Boolean,
)

/**
 * 0의 뜻이 값마다 달라서 나누는 날도 다릅니다.
 *
 * - 걸음 · 수면이 0이면 못 센 날입니다(폰을 두고 나갔거나 워치를 벗고 잠). **값이 있는 날만** 셉니다.
 * - 집중 0회와 사용 0분은 정말 0입니다. **무엇이든 기록이 남은 날**을 모두 셉니다.
 *
 * 아직 끝나지 않은 오늘은 뺍니다 — 넣으면 아침마다 평균이 뚝 떨어집니다.
 *
 * @param days 오래된 날부터, 마지막이 오늘인 목록.
 */
fun statAverages(days: List<DailyStat>): StatAverages {
    val past = days.dropLast(1)
    val todayOnly = past.none { it.hasAnything }
    val counted = (if (todayOnly) days.takeLast(1) else past).filter { it.hasAnything }
    // 사용 시간은 나중에 생긴 기록이고 서버에서 받은 날에는 없어서 시작한 날을 따로 봅니다.
    val watched = counted.dropWhile { it.blockedUsageMinutes == 0 && it.lockedMinutes == 0 }
    return StatAverages(
        steps = counted.map { it.steps }.filter { it > 0 }.averageOrNull()?.toInt(),
        sleepMinutes = counted.map { it.sleepMinutes }.filter { it > 0 }.averageOrNull()?.toInt(),
        sessions = counted.map { it.pomodoroSessions }.averageOrNull(),
        blockedUsageMinutes = watched.map { it.blockedUsageMinutes }.averageOrNull()?.toInt(),
        lockedMinutes = watched.map { it.lockedMinutes }.averageOrNull()?.toInt(),
        todayOnly = todayOnly,
    )
}

/**
 * 이번 주와 견줄 지난 이레. 그 이레가 시작되기 전에 기록을 시작했을 때만 돌려줍니다 —
 * 지난주 끝에 앱을 깐 사람에게 "지난주보다 3만 걸음 더 걸었어요"라고 하지 않게.
 */
fun comparableLastWeek(days: List<DailyStat>): List<DailyStat>? {
    val firstRecord = days.indexOfFirst { it.hasAnything }
    val start = days.size - 14
    return if (firstRecord in 0..start) days.subList(start, start + 7).takeIf { week -> week.any { it.steps > 0 } } else null
}

private fun List<Int>.averageOrNull(): Double? = if (isEmpty()) null else average()
