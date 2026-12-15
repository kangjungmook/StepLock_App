package com.steplock.app.data

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * 오늘 날짜를 내보내고, **자정이 지나면 새 날짜를 한 번 더** 내보냅니다.
 *
 * 걸음 센서와 DataStore는 값이 바뀔 때만 흐름을 내보냅니다. 그래서 자정을 넘겨도
 * 아무도 걷지 않고 아무것도 저장하지 않으면, 화면과 감시 서비스는 **어제 값을 오늘
 * 날짜로** 들고 있게 됩니다 — 어제 걸음으로 오늘 잠금이 풀리고, 그 값이 오늘 기록에
 * 남았습니다. 이 흐름을 함께 묶어 날짜가 바뀌는 순간 다시 계산하게 합니다.
 *
 * 대기는 [MAX_WAIT_MS] 를 넘기지 않습니다. 코루틴의 delay 는 기기가 깊이 잠든 시간을
 * 세지 않아서, 자정까지 한 번에 기다리면 그만큼 늦을 수 있습니다.
 */
fun currentDates(zone: ZoneId = ZoneId.systemDefault()): Flow<LocalDate> = flow {
    while (true) {
        val now = ZonedDateTime.now(zone)
        emit(now.toLocalDate())
        delay(millisUntilNextDay(now).coerceIn(MIN_WAIT_MS, MAX_WAIT_MS))
    }
}.distinctUntilChanged()

/** [now] 에서 다음 자정까지 남은 밀리초. 일광 절약 시간으로 하루가 23·25시간이어도 맞습니다. */
fun millisUntilNextDay(now: ZonedDateTime): Long {
    val nextDay = now.toLocalDate().plusDays(1).atStartOfDay(now.zone)
    return java.time.Duration.between(now, nextDay).toMillis()
}

private const val MIN_WAIT_MS = 50L
private const val MAX_WAIT_MS = 60_000L
