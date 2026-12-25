package com.steplock.app.ui.util

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import com.steplock.app.R
import com.steplock.app.data.DailyStat
import com.steplock.app.data.LockSettings
import com.steplock.app.data.UnlockEvaluator
import com.steplock.app.ui.components.SlIcons

/**
 * 잠금 해제 조건 세 가지.
 *
 * 홈과 잠금 화면이 같은 순서·같은 진행률·같은 문구를 써야 해서 여기로 모았습니다.
 * 두 화면이 따로 계산하면 "홈에서는 66%인데 잠금 화면에서는 다른 말을 하는" 상황이 생깁니다.
 */
enum class UnlockCondition(@StringRes val titleRes: Int) {
    Steps(R.string.condition_steps),
    Sleep(R.string.condition_sleep),
    Pomodoro(R.string.condition_pomodoro),
}

/** 켜 둔 조건만. 끈 조건을 보여 주면 열 수 없는 자물쇠처럼 읽힙니다. */
fun enabledConditions(settings: LockSettings): List<UnlockCondition> = buildList {
    if (settings.stepsEnabled) add(UnlockCondition.Steps)
    if (settings.sleepEnabled) add(UnlockCondition.Sleep)
    if (settings.pomodoroEnabled) add(UnlockCondition.Pomodoro)
}

/** 크게 보여 줄 조건 — 켜 둔 것 중 먼저 오는 하나. */
fun primaryCondition(settings: LockSettings): UnlockCondition =
    enabledConditions(settings).firstOrNull() ?: UnlockCondition.Steps

fun UnlockCondition.progress(stat: DailyStat, settings: LockSettings): Float = when (this) {
    UnlockCondition.Steps -> ratio(stat.steps, settings.stepGoal)
    UnlockCondition.Sleep -> ratio(stat.sleepMinutes, sleepGoalMinutes(settings.sleepGoalHours))
    UnlockCondition.Pomodoro -> ratio(stat.pomodoroSessions, settings.pomodoroGoal)
}

fun UnlockCondition.isAchieved(stat: DailyStat, settings: LockSettings): Boolean =
    progress(stat, settings) >= 1f

/**
 * 이 조건 하나만 마저 채우면 열리는지. "모두 채워야"에서 다른 조건도 모자라면 false —
 * 그때는 "걸으면 열려요"가 아니라 남은 조건도 있다고 말해야 합니다.
 */
fun UnlockCondition.opensAlone(stat: DailyStat, settings: LockSettings): Boolean = UnlockEvaluator.isUnlocked(
    settings,
    when (this) {
        UnlockCondition.Steps -> stat.copy(steps = maxOf(stat.steps, settings.stepGoal))
        UnlockCondition.Sleep ->
            stat.copy(sleepMinutes = maxOf(stat.sleepMinutes, sleepGoalMinutes(settings.sleepGoalHours)))
        UnlockCondition.Pomodoro ->
            stat.copy(pomodoroSessions = maxOf(stat.pomodoroSessions, settings.pomodoroGoal))
    },
)

/** 지금까지 채운 만큼 — "5,240걸음", "6시간 40분", "2번 했어요". */
@Composable
fun UnlockCondition.currentText(stat: DailyStat): String = when (this) {
    UnlockCondition.Steps -> stringResource(R.string.unit_steps, stat.steps.formatThousands())
    UnlockCondition.Sleep -> if (stat.sleepMinutes > 0) {
        durationLabel(stat.sleepMinutes)
    } else {
        stringResource(R.string.condition_sleep_none)
    }
    UnlockCondition.Pomodoro -> if (stat.pomodoroSessions > 0) {
        stringResource(R.string.condition_pomodoro_done, stat.pomodoroSessions)
    } else {
        stringResource(R.string.condition_pomodoro_none)
    }
}

/** 목표 — "8,000걸음", "7시간", "3번". */
@Composable
fun UnlockCondition.goalText(settings: LockSettings): String = when (this) {
    UnlockCondition.Steps -> stringResource(R.string.unit_steps, settings.stepGoal.formatThousands())
    UnlockCondition.Sleep -> sleepGoalLabel(settings.sleepGoalHours)
    UnlockCondition.Pomodoro -> stringResource(R.string.home_times, settings.pomodoroGoal)
}

val UnlockCondition.icon: ImageVector
    get() = when (this) {
        UnlockCondition.Steps -> SlIcons.Steps
        UnlockCondition.Sleep -> SlIcons.Moon
        UnlockCondition.Pomodoro -> SlIcons.Timer
    }

/** 목표가 0이면 이미 채운 것으로 봅니다 — 0으로 나눠 NaN이 링에 흘러가지 않게. */
private fun ratio(value: Int, goal: Int): Float =
    if (goal <= 0) 1f else (value.toFloat() / goal).coerceIn(0f, 1f)
