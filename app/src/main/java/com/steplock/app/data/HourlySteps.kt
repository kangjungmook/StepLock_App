package com.steplock.app.data

import java.time.LocalDate

/** 시간대별 걸음을 보관하는 날 수. 기록 화면의 일간 탭이 고를 수 있는 날과 같습니다. */
const val HOURLY_DAYS = 7

/** 하루를 나눈 칸 수. */
const val HOURS_PER_DAY = 24

/** 아주 빠르게 걷거나 뛸 때의 분당 걸음. 이보다 많이 늘면 밀린 걸음이 한꺼번에 들어온 것입니다. */
private const val MAX_STEPS_PER_MINUTE = 200

/** 이보다 오래 확인하지 못했으면 그사이 걸음이 몇 시에 걸은 것인지 알 수 없습니다. */
private const val WATCH_GAP_MINUTES = 5L

/** 삼성 헬스가 걸음을 모아서 보내는 간격을 감안해, 한 번에 받아 주는 최대 시간. */
private const val MAX_BATCH_MINUTES = 20L

/**
 * 늘어난 걸음 [delta] 를 **지금 시간대에 적어도 되는지** 정합니다.
 *
 * 앱이 멈춰 있었거나 Health Connect 권한을 방금 켰으면 몇 시간 치 걸음이 한꺼번에
 * 들어옵니다. 그걸 지금 시간에 적으면 "밤 9시에 가장 많이 걸었어요" 같은 거짓 기록이
 * 되므로, 걸을 수 있는 양을 넘으면 시간대에는 적지 않습니다(하루 합계에는 남습니다).
 *
 * @param minutesSinceSeen 마지막으로 확인한 뒤 지난 분. 처음이면 null.
 * @param minutesSinceChange 마지막으로 걸음이 늘어난 뒤 지난 분. 처음이면 null.
 */
fun belongsToThisHour(delta: Int, minutesSinceSeen: Long?, minutesSinceChange: Long?): Boolean {
    if (delta <= 0) return false
    val watched = minutesSinceSeen != null && minutesSinceSeen in 0..WATCH_GAP_MINUTES
    val window = if (watched) (minutesSinceChange ?: 1L).coerceIn(1L, MAX_BATCH_MINUTES) else 1L
    return delta <= MAX_STEPS_PER_MINUTE * window
}

/** `날짜|0시,1시,…,23시` 한 줄. */
internal fun encodeHours(date: LocalDate, hours: List<Int>): String = "$date|${hours.joinToString(",")}"

internal fun decodeHours(raw: String): Pair<LocalDate, List<Int>>? = runCatching {
    val hours = raw.substringAfter('|').split(',').map { it.toInt() }
    require(hours.size == HOURS_PER_DAY)
    LocalDate.parse(raw.substringBefore('|')) to hours
}.getOrNull()

/** [saved] 에서 [date] 의 [hour] 시 칸에 [delta] 를 더하고, 최근 [HOURLY_DAYS] 일만 남깁니다. */
internal fun addToHour(saved: Set<String>, date: LocalDate, hour: Int, delta: Int): Set<String> {
    val days = saved.mapNotNull(::decodeHours).toMap()
    val today = days[date] ?: List(HOURS_PER_DAY) { 0 }
    val updated = today.mapIndexed { index, value -> if (index == hour) value + delta else value }
    return (days + (date to updated))
        .toList()
        .sortedByDescending { it.first }
        .take(HOURLY_DAYS)
        .map { (day, hours) -> encodeHours(day, hours) }
        .toSet()
}
