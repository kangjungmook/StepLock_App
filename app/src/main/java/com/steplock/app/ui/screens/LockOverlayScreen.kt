package com.steplock.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.steplock.app.R
import com.steplock.app.data.DailyStat
import com.steplock.app.data.LockSettings
import com.steplock.app.data.SampleData
import com.steplock.app.data.TemporaryAllow
import com.steplock.app.ui.components.GhostButton
import com.steplock.app.ui.components.MascotMood
import com.steplock.app.ui.components.PrimaryButton
import com.steplock.app.ui.components.SlProgressBar
import com.steplock.app.ui.components.StepLockMascot
import com.steplock.app.ui.components.StepiSays
import com.steplock.app.ui.theme.SlColor
import com.steplock.app.ui.theme.SlDimen
import com.steplock.app.ui.theme.SlText
import com.steplock.app.ui.theme.StepLockTheme
import com.steplock.app.ui.util.UnlockCondition
import com.steplock.app.ui.util.enabledConditions
import com.steplock.app.ui.util.formatCountdown
import com.steplock.app.ui.util.formatThousands
import com.steplock.app.ui.util.isAchieved
import com.steplock.app.ui.util.minutesLabel
import com.steplock.app.ui.util.primaryCondition
import com.steplock.app.ui.util.progress
import com.steplock.app.ui.util.sleepGoalLabel
import kotlinx.coroutines.delay

/**
 * 차단한 앱을 열면 덮이는 전체 화면.
 *
 * 위에서 스텝이가 말을 걸고("같이 조금만 더 걸어요!"), 가운데 한 문장이 무엇이 막혔고
 * 얼마나 더 하면 열리는지 말합니다. 그 아래 옅은 칸에 켜 둔 조건을 한 줄씩, 맨 아래에
 * 할 수 있는 일(닫기 · 5분만 쓰기)만 둡니다.
 *
 * 집중 중이면 조건 대신 세션의 남은 시간이 그 자리를 차지합니다.
 * 색은 앱의 라이트/다크 설정을 그대로 따릅니다 — 호출하는 쪽이 테마를 씌웁니다.
 */
@Composable
fun LockOverlayScreen(
    appName: String,
    stat: DailyStat,
    settings: LockSettings,
    temporaryAllowRemaining: Int,
    onDismiss: () -> Unit,
    onTemporaryAllow: () -> Unit,
    modifier: Modifier = Modifier,
    /** 광고를 봐서 임시 허용을 더 받을 수 있는 남은 횟수. */
    adBonusRemaining: Int = 0,
    /**
     * 광고를 보고 임시 허용을 한 번 더 받는 선택지. 받아 둔 광고가 없으면 null 이고,
     * 그럴 때 이 줄은 나타나지 않습니다 — 눌러도 안 되는 줄을 남기지 않습니다.
     */
    onWatchAdForBonus: (() -> Unit)? = null,
    /**
     * 집중 세션이 끝나는 시각. null 이 아니면 집중 중이라 잠긴 것이고, 조건 대신 세션의
     * 남은 시간을 그립니다. 세션은 잠금이 걸리는 순간 저절로 시작됩니다.
     */
    focusEndsAt: Long? = null,
    /** 집중 타이머 화면으로 가는 길. 집중 중일 때만 보입니다. */
    onOpenFocus: (() -> Unit)? = null,
    /** 오늘 이 앱을 쓴 시간(분). 사용 기록을 못 읽었으면 null. */
    usedTodayMinutes: Int? = null,
) {
    val focusing = focusEndsAt != null
    val focusRemaining = rememberRemaining(focusEndsAt)
    val hero = primaryCondition(settings)
    val heroDone = hero.isAchieved(stat, settings)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(SlColor.Surface)
            .safeDrawingPadding()
            .padding(horizontal = SlDimen.PanelPadding),
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(40.dp))
            // 1. 스텝이가 먼저 말을 겁니다.
            StepiSays(
                text = stringResource(
                    when {
                        focusing -> R.string.lock_bubble_focus
                        heroDone -> R.string.lock_bubble_almost
                        hero == UnlockCondition.Steps -> R.string.lock_bubble_steps
                        hero == UnlockCondition.Sleep -> R.string.lock_bubble_sleep
                        else -> R.string.lock_bubble_pomodoro
                    },
                ),
                style = SlText.RowTitle,
                containerColor = SlColor.Background,
                borderColor = Color.Transparent,
            )
            Spacer(Modifier.height(8.dp))
            StepLockMascot(
                modifier = Modifier.size(width = 112.dp, height = 138.dp),
                mood = when {
                    focusing -> MascotMood.Focusing
                    heroDone -> MascotMood.Happy
                    hero == UnlockCondition.Sleep -> MascotMood.Resting
                    hero == UnlockCondition.Pomodoro -> MascotMood.Standing
                    else -> MascotMood.Walking
                },
            )
            Spacer(Modifier.height(24.dp))

            if (focusing) {
                FocusLockBody(remainingMs = focusRemaining)
            } else {
                // 2. 무엇이 막혔고, 얼마나 더 하면 열리는지.
                Column(
                    modifier = Modifier.semantics(mergeDescendants = true) {},
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = stringResource(R.string.lock_h_title, appName),
                        style = SlText.LockTitle,
                        color = SlColor.TextPrimary,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = lockSubline(hero = hero, stat = stat, settings = settings),
                        style = SlText.Tagline,
                        color = SlColor.TextSecondary,
                        textAlign = TextAlign.Center,
                    )
                    if (usedTodayMinutes != null && usedTodayMinutes > 0) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = stringResource(R.string.lock_used_today, minutesLabel(usedTodayMinutes)),
                            style = SlText.Caption,
                            color = SlColor.TextTertiary,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
                Spacer(Modifier.height(32.dp))
                // 3. 켜 둔 조건을 한 줄씩.
                ConditionBox(stat = stat, settings = settings)
            }
            Spacer(Modifier.height(24.dp))
        }

        // 4. 할 수 있는 일.
        Column(
            modifier = Modifier.padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (focusing) {
                if (onOpenFocus != null) {
                    PrimaryButton(text = stringResource(R.string.lock_open_focus), onClick = onOpenFocus)
                }
                GhostButton(text = stringResource(R.string.lock_dismiss), onClick = onDismiss)
                // 집중 중에는 임시 허용이 없습니다 — 세션은 멈출 수 없습니다.
                FootNote(stringResource(R.string.lock_focus_no_allow))
            } else {
                // 잠금 화면의 주 동작은 앱을 떠나는 쪽입니다.
                PrimaryButton(
                    text = stringResource(
                        if (hero == UnlockCondition.Steps && !heroDone) {
                            R.string.lock_go_walk
                        } else {
                            R.string.lock_dismiss
                        },
                    ),
                    onClick = onDismiss,
                )
                // 한도를 다 쓰면 버튼 자체를 없앱니다. 광고 버튼은 기본 한도를 다 쓴 뒤에만.
                when {
                    temporaryAllowRemaining > 0 -> GhostButton(
                        text = stringResource(
                            R.string.lock_allow_button,
                            TemporaryAllow.MINUTES,
                            temporaryAllowRemaining,
                        ),
                        onClick = onTemporaryAllow,
                    )

                    onWatchAdForBonus != null && adBonusRemaining > 0 -> GhostButton(
                        text = stringResource(
                            R.string.lock_allow_ad_button,
                            TemporaryAllow.MINUTES,
                            adBonusRemaining,
                        ),
                        onClick = onWatchAdForBonus,
                    )

                    else -> FootNote(stringResource(R.string.lock_temporary_allow_exhausted))
                }
            }
        }
    }
}

/** "**2,760걸음**만 더 채우면 바로 열어 드릴게요" — 남은 양만 주황. */
@Composable
private fun lockSubline(hero: UnlockCondition, stat: DailyStat, settings: LockSettings): AnnotatedString {
    val em = SpanStyle(color = SlColor.BrandInk, fontWeight = FontWeight.SemiBold)
    return when {
        hero.isAchieved(stat, settings) -> AnnotatedString(stringResource(R.string.lock_remaining_done))
        hero == UnlockCondition.Steps -> emphasize(
            stringResource(R.string.lock_h_steps),
            stringResource(
                R.string.unit_steps,
                (settings.stepGoal - stat.steps).coerceAtLeast(0).formatThousands(),
            ),
            em,
        )
        // 지금 당장 채울 수 없는 조건이라 숫자로 재촉하지 않습니다.
        hero == UnlockCondition.Sleep -> emphasize(
            stringResource(R.string.lock_h_sleep),
            stringResource(R.string.home_big_sleep),
            em,
        )
        else -> emphasize(
            stringResource(R.string.lock_h_pomodoro),
            stringResource(
                R.string.home_times,
                (settings.pomodoroGoal - stat.pomodoroSessions).coerceAtLeast(1),
            ),
            em,
        )
    }
}

/** 옅은 회색 칸 — 켜 둔 조건 한 줄씩. 걸음에는 가는 막대를 붙입니다. */
@Composable
private fun ConditionBox(stat: DailyStat, settings: LockSettings) {
    val conditions = enabledConditions(settings)
    if (conditions.isEmpty()) return
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(SlDimen.RadiusCard))
            .background(SlColor.Background)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        conditions.forEach { condition ->
            val achieved = condition.isAchieved(stat, settings)
            Column(modifier = Modifier.semantics(mergeDescendants = true) {}) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = condition.lockEmoji() + "  " + stringResource(condition.lockLabel()),
                        style = SlText.RowTitle,
                        color = SlColor.TextPrimary,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = when {
                            achieved -> stringResource(R.string.home_row_done)
                            condition == UnlockCondition.Steps -> stringResource(
                                R.string.lock_row_steps_value,
                                stat.steps.formatThousands(),
                                settings.stepGoal.formatThousands(),
                            )
                            condition == UnlockCondition.Sleep -> stringResource(
                                R.string.home_goal_value,
                                sleepGoalLabel(settings.sleepGoalHours),
                            )
                            else -> stringResource(
                                R.string.lock_row_pomodoro_value,
                                stat.pomodoroSessions,
                                settings.pomodoroGoal,
                            )
                        },
                        style = SlText.RowTitle,
                        color = if (achieved) SlColor.Success else SlColor.TextPrimary,
                    )
                }
                if (condition == UnlockCondition.Steps && !achieved) {
                    Spacer(Modifier.height(12.dp))
                    SlProgressBar(progress = condition.progress(stat, settings), height = 8.dp)
                }
            }
        }
        if (conditions.size > 1) {
            Text(
                text = stringResource(
                    if (settings.requireAllConditions) R.string.lock_rule_all else R.string.lock_rule_any,
                ),
                style = SlText.Caption,
                color = SlColor.TextSecondary,
            )
        }
    }
}

/** 집중 중 — 큰 남은 시간 한 줄과 설명. */
@Composable
private fun FocusLockBody(remainingMs: Long) {
    Column(
        modifier = Modifier.semantics(mergeDescendants = true) {},
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.lock_focus_title),
            style = SlText.LockTitle,
            color = SlColor.TextPrimary,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(24.dp))
        Text(text = formatCountdown(remainingMs), style = SlText.RingValue, color = SlColor.BrandInk)
        Text(
            text = stringResource(R.string.lock_focus_left),
            style = SlText.Body,
            color = SlColor.TextSecondary,
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.lock_focusing),
            style = SlText.Body,
            color = SlColor.TextSecondary,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun FootNote(text: String) {
    Text(
        text = text,
        style = SlText.LinkSm,
        color = SlColor.TextTertiary,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
    )
}

/** [template] 의 %1$s 자리에 [value] 를 넣고 그 부분만 [style] 로 칠합니다. */
private fun emphasize(template: String, value: String, style: SpanStyle): AnnotatedString {
    val marker = "%1\$s"
    val at = template.indexOf(marker)
    if (at < 0) return AnnotatedString(template)
    return buildAnnotatedString {
        append(template.substring(0, at))
        withStyle(style) { append(value) }
        append(template.substring(at + marker.length))
    }
}

private fun UnlockCondition.lockEmoji(): String = when (this) {
    UnlockCondition.Steps -> "👟"
    UnlockCondition.Sleep -> "🌙"
    UnlockCondition.Pomodoro -> "⏱️"
}

private fun UnlockCondition.lockLabel(): Int = when (this) {
    UnlockCondition.Steps -> R.string.lock_row_steps
    UnlockCondition.Sleep -> R.string.lock_row_sleep
    UnlockCondition.Pomodoro -> R.string.lock_row_pomodoro
}

/** [endsAt] 까지 남은 시간(ms). 1초마다 다시 셉니다. 없으면 0. */
@Composable
private fun rememberRemaining(endsAt: Long?): Long {
    val remaining by produceState(
        initialValue = endsAt?.let { (it - System.currentTimeMillis()).coerceAtLeast(0L) } ?: 0L,
        endsAt,
    ) {
        if (endsAt == null) {
            value = 0L
            return@produceState
        }
        while (true) {
            value = (endsAt - System.currentTimeMillis()).coerceAtLeast(0L)
            if (value == 0L) break
            delay(1_000)
        }
    }
    return remaining
}

@Preview(widthDp = 412, heightDp = 892)
@Composable
private fun LockOverlayScreenPreview() {
    StepLockTheme {
        LockOverlayScreen(
            appName = "YouTube",
            stat = SampleData.today,
            settings = SampleData.settings,
            temporaryAllowRemaining = TemporaryAllow.DAILY_LIMIT,
            onDismiss = {},
            onTemporaryAllow = {},
            usedTodayMinutes = 32,
        )
    }
}

/** 집중 중이라 잠긴 상태 — 조건 대신 남은 시간. */
@Preview(widthDp = 412, heightDp = 892)
@Composable
private fun LockOverlayScreenFocusPreview() {
    StepLockTheme {
        LockOverlayScreen(
            appName = "YouTube",
            stat = SampleData.today,
            settings = SampleData.settings,
            temporaryAllowRemaining = TemporaryAllow.DAILY_LIMIT,
            onDismiss = {},
            onTemporaryAllow = {},
            focusEndsAt = System.currentTimeMillis() + 18 * 60_000L,
            onOpenFocus = {},
        )
    }
}

/** 기본 한도를 다 써서 광고 줄로 바뀐 상태. */
@Preview(widthDp = 412, heightDp = 892)
@Composable
private fun LockOverlayScreenAdBonusPreview() {
    StepLockTheme {
        LockOverlayScreen(
            appName = "YouTube",
            stat = SampleData.today,
            settings = SampleData.settings,
            temporaryAllowRemaining = 0,
            onDismiss = {},
            onTemporaryAllow = {},
            adBonusRemaining = TemporaryAllow.AD_BONUS_LIMIT,
            onWatchAdForBonus = {},
        )
    }
}
