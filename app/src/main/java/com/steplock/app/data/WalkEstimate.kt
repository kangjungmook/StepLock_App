package com.steplock.app.data

import kotlin.math.ceil
import kotlin.math.roundToInt

/**
 * 걸음 수로 어림한 거리 · 칼로리 · 시간.
 *
 * 키와 몸무게를 묻지 않으므로 보통 성인의 평균값으로만 계산합니다(보폭 0.65m,
 * 한 걸음 0.04kcal, 1분 100걸음). 화면에는 언제나 "약"을 붙입니다.
 */
data class WalkEstimate(val kilometers: Double, val kcal: Int, val minutes: Int)

fun estimateWalk(steps: Int): WalkEstimate {
    val safe = steps.coerceAtLeast(0)
    return WalkEstimate(
        kilometers = safe * STRIDE_METERS / 1000,
        kcal = (safe * KCAL_PER_STEP).roundToInt(),
        minutes = (safe / STEPS_PER_MINUTE).roundToInt(),
    )
}

/** [steps] 걸음을 더 걷는 데 걸리는 분. 남은 게 있으면 최소 1분입니다. */
fun minutesToWalk(steps: Int): Int =
    if (steps <= 0) 0 else ceil(steps / STEPS_PER_MINUTE).toInt()

private const val STRIDE_METERS = 0.65
private const val KCAL_PER_STEP = 0.04
private const val STEPS_PER_MINUTE = 100.0
