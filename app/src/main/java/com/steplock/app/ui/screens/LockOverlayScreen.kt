package com.steplock.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.steplock.app.R
import com.steplock.app.data.DailyStat
import com.steplock.app.data.LockSettings
import com.steplock.app.data.SampleData
import com.steplock.app.data.TemporaryAllow
import com.steplock.app.data.UnlockEvaluator
import com.steplock.app.data.minutesToWalk
import com.steplock.app.ui.components.ConditionProgressRow
import com.steplock.app.ui.components.GhostButton
import com.steplock.app.ui.components.MascotMood
import com.steplock.app.ui.components.PrimaryButton
import com.steplock.app.ui.components.Sky
import com.steplock.app.ui.components.SlProgressBar
import com.steplock.app.ui.components.SlSheet
import com.steplock.app.ui.components.StepLockMascot
import com.steplock.app.ui.components.StepiSays
import com.steplock.app.ui.components.skyBrush
import com.steplock.app.ui.theme.SlColor
import com.steplock.app.ui.theme.SlDimen
import com.steplock.app.ui.theme.SlText
import com.steplock.app.ui.theme.StepLockTheme
import com.steplock.app.ui.util.UnlockCondition
import com.steplock.app.ui.util.currentText
import com.steplock.app.ui.util.emphasized
import com.steplock.app.ui.util.enabledConditions
import com.steplock.app.ui.util.formatCountdown
import com.steplock.app.ui.util.formatThousands
import com.steplock.app.ui.util.goalText
import com.steplock.app.ui.util.isAchieved
import com.steplock.app.ui.util.opensAlone
import com.steplock.app.ui.util.minutesLabel
import com.steplock.app.ui.util.primaryCondition
import com.steplock.app.ui.util.progress
import com.steplock.app.ui.util.withSubjectParticle
import kotlinx.coroutines.delay

/**
 * 차단한 앱을 열면 덮이는 전체 화면.
 *
 * 위 절반은 하늘 앞에 크게 선 스텝이와 한마디, 아래는 올라온 흰 면 — 무엇이 잠겼고
 * "**2,760걸음** 더 걸으면 바로 열어 드릴게요", 굵은 막대, 할 수 있는 일(닫기 · 5분만 쓰기).
 * 버튼은 내용이 길어져도 언제나 화면 아래에 보입니다.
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
    // 이번 세션이 끝나면 정말 열리는지. 세션이 더 남았거나 다른 조건이 모자라면 아닙니다.
    val opensAfterFocus =
        UnlockEvaluator.isUnlocked(settings, stat.copy(pomodoroSessions = stat.pomodoroSessions + 1))

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(skyBrush(Sky.Lock)),
    ) {
        val sheetMax = maxHeight * 0.68f
        Column(Modifier.fillMaxSize()) {
            // 1. 스텝이가 먼저 말을 겁니다. 남는 높이만큼 크게 섭니다.
            LockScene(
                bubble = stringResource(
                    when {
                        focusing && opensAfterFocus -> R.string.lock_bubble_focus
                        focusing -> R.string.lock_bubble_focus_more
                        heroDone -> R.string.lock_bubble_almost
                        hero == UnlockCondition.Steps -> R.string.lock_bubble_steps
                        hero == UnlockCondition.Sleep -> R.string.lock_bubble_sleep
                        else -> R.string.lock_bubble_pomodoro
                    },
                ),
                mood = when {
                    focusing -> MascotMood.Focusing
                    heroDone -> MascotMood.Resting
                    hero == UnlockCondition.Sleep -> MascotMood.Sleeping
                    else -> MascotMood.Standing
                },
                modifier = Modifier.weight(1f).fillMaxWidth(),
            )

            // 2. 무엇이 막혔고, 얼마나 더 하면 열리는지. 그리고 할 수 있는 일.
            SlSheet(
                modifier = Modifier.heightIn(max = sheetMax),
                contentPadding = PaddingValues(0.dp),
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = SlDimen.ScreenPadding)
                        .padding(top = 32.dp, bottom = 24.dp),
                ) {
                    if (focusing) {
                        FocusLockBody(remainingMs = focusRemaining)
                    } else {
                        LockBody(
                            appName = appName,
                            hero = hero,
                            stat = stat,
                            settings = settings,
                            usedTodayMinutes = usedTodayMinutes,
                        )
                    }
                }
                Column(
                    modifier = Modifier
                        .padding(horizontal = SlDimen.ScreenPadding)
                        .navigationBarsPadding()
                        .padding(bottom = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (focusing) {
                        if (onOpenFocus != null) {
                            PrimaryButton(text = stringResource(R.string.lock_open_focus), onClick = onOpenFocus)
                        }
                        GhostButton(text = stringResource(R.string.lock_dismiss), onClick = onDismiss)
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

                            else -> Text(
                                text = stringResource(R.string.lock_temporary_allow_exhausted),
                                style = SlText.LinkSm,
                                color = SlColor.TextTertiary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

/** 말풍선과 스텝이. 자리가 좁으면(작은 폰 · 큰 글씨) 스텝이부터 줄이고, 그래도 모자라면 말풍선을 뺍니다. */
@Composable
private fun LockScene(bubble: String, mood: MascotMood, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier = modifier.statusBarsPadding(), contentAlignment = Alignment.BottomCenter) {
        val showBubble = maxHeight >= 176.dp
        val mascot = (maxHeight - (if (showBubble) 88.dp else 16.dp)).coerceIn(64.dp, 312.dp)
        Column(
            modifier = Modifier.padding(horizontal = SlDimen.ScreenPadding),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (showBubble) {
                StepiSays(text = bubble)
                Spacer(Modifier.height(8.dp))
            }
            StepLockMascot(height = mascot, mood = mood)
            Spacer(Modifier.height(16.dp))
        }
    }
}

/** 조건으로 잠긴 경우 — 남은 양 한 문장, 굵은 막대, 켜 둔 나머지 조건. */
@Composable
private fun LockBody(
    appName: String,
    hero: UnlockCondition,
    stat: DailyStat,
    settings: LockSettings,
    usedTodayMinutes: Int?,
) {
    val heroDone = hero.isAchieved(stat, settings)
    Column(modifier = Modifier.semantics(mergeDescendants = true) {}) {
        Text(
            text = stringResource(R.string.lock_h_title, withSubjectParticle(appName)),
            style = SlText.Tagline,
            color = SlColor.TextSecondary,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = lockHeadline(hero = hero, stat = stat, settings = settings),
            style = SlText.LockTitle,
            color = SlColor.TextPrimary,
        )
        Spacer(Modifier.height(24.dp))
        SlProgressBar(progress = hero.progress(stat, settings), height = 16.dp, gradient = true)
        Spacer(Modifier.height(8.dp))
        Row {
            Text(
                text = hero.currentText(stat),
                style = SlText.Label,
                color = SlColor.TextPrimary,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = if (hero == UnlockCondition.Steps && !heroDone) {
                    timeLeftText(settings.stepGoal - stat.steps)
                } else {
                    stringResource(R.string.home_goal_value, hero.goalText(settings))
                },
                style = SlText.Label,
                color = SlColor.TextSecondary,
            )
        }
    }
    val rest = enabledConditions(settings) - hero
    if (rest.isNotEmpty()) {
        Spacer(Modifier.height(24.dp))
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            rest.forEach { ConditionProgressRow(condition = it, stat = stat, settings = settings) }
            Text(
                text = stringResource(
                    if (settings.requireAllConditions) R.string.lock_rule_all else R.string.lock_rule_any,
                ),
                style = SlText.Caption,
                color = SlColor.TextSecondary,
            )
        }
    }
    if (usedTodayMinutes != null && usedTodayMinutes > 0) {
        Spacer(Modifier.height(if (rest.isEmpty()) 16.dp else 4.dp))
        Text(
            text = stringResource(R.string.lock_used_today, minutesLabel(usedTodayMinutes)),
            style = SlText.Caption,
            color = SlColor.TextSecondary,
        )
    }
}

/** 보통 걸음으로 몇 분이면 되는지. 너무 길면 나눠 걸으라고 합니다. */
@Composable
private fun timeLeftText(stepsLeft: Int): String {
    val minutes = minutesToWalk(stepsLeft)
    return if (minutes <= 90) {
        stringResource(R.string.lock_minutes_left, minutes)
    } else {
        stringResource(R.string.lock_minutes_long)
    }
}

/** "**2,760걸음** 더 걸으면 바로 열어 드릴게요" — 남은 양만 주황. */
@Composable
private fun lockHeadline(hero: UnlockCondition, stat: DailyStat, settings: LockSettings): AnnotatedString = when {
    hero.isAchieved(stat, settings) -> AnnotatedString(stringResource(R.string.lock_remaining_done))
    hero == UnlockCondition.Steps -> emphasized(
        stringResource(if (hero.opensAlone(stat, settings)) R.string.lock_h_steps else R.string.lock_h_steps_more),
        stringResource(R.string.unit_steps, (settings.stepGoal - stat.steps).coerceAtLeast(0).formatThousands()),
    )
    // 지금 당장 채울 수 없는 조건이라 숫자로 재촉하지 않습니다.
    hero == UnlockCondition.Sleep -> emphasized(
        stringResource(if (hero.opensAlone(stat, settings)) R.string.lock_h_sleep else R.string.lock_h_sleep_more),
        stringResource(R.string.home_big_sleep),
    )
    else -> emphasized(
        stringResource(R.string.lock_h_pomodoro),
        stringResource(R.string.home_times, (settings.pomodoroGoal - stat.pomodoroSessions).coerceAtLeast(1)),
    )
}

/** 집중 중 — 큰 남은 시간과 설명. 집중 중에는 임시 허용이 없습니다. */
@Composable
private fun FocusLockBody(remainingMs: Long) {
    Column(modifier = Modifier.semantics(mergeDescendants = true) {}) {
        Text(
            text = stringResource(R.string.lock_focus_title),
            style = SlText.LockTitle,
            color = SlColor.TextPrimary,
        )
        Spacer(Modifier.height(16.dp))
        Row {
            Text(
                text = formatCountdown(remainingMs),
                style = SlText.RingValue,
                color = SlColor.BrandInk,
                modifier = Modifier.alignByBaseline(),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.lock_focus_left),
                style = SlText.Tab,
                color = SlColor.TextSecondary,
                modifier = Modifier.alignByBaseline(),
            )
        }
        Spacer(Modifier.height(16.dp))
        Text(text = stringResource(R.string.lock_focus_no_allow), style = SlText.Body, color = SlColor.TextSecondary)
    }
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
