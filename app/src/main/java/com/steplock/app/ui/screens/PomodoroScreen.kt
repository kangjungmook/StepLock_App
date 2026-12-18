package com.steplock.app.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.steplock.app.R
import com.steplock.app.data.Pomodoro
import com.steplock.app.ui.FocusPhase
import com.steplock.app.ui.PomodoroUiState
import com.steplock.app.ui.components.IconTapTarget
import com.steplock.app.ui.components.MascotMood
import com.steplock.app.ui.components.PrimaryButton
import com.steplock.app.ui.components.SlIcons
import com.steplock.app.ui.components.StepLockMascot
import com.steplock.app.ui.theme.SlColor
import com.steplock.app.ui.theme.SlDimen
import com.steplock.app.ui.theme.SlText
import com.steplock.app.ui.theme.StepLockTheme
import com.steplock.app.ui.util.formatCountdown

/**
 * 집중 타이머 — 흰 화면 가운데 링 하나.
 *
 * 위에 지금 상태를 한 문장(“집중하는 중이에요”)과 스텝이의 말로, 가운데 링 안에
 * 앉아서 집중하는 스텝이와 남은 시간, 아래에 오늘의 세션 점을 둡니다.
 * 링은 이번 세션이 지난 만큼 주황으로 찹니다.
 */
@Composable
fun PomodoroScreen(
    state: PomodoroUiState,
    onBack: () -> Unit,
    /** 다음 세션을 바로 시작. [FocusPhase.Ready] 에서만 보입니다. */
    onStart: () -> Unit,
    /** 잠근 앱이 없을 때 고르러 가는 길. */
    onPickApps: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(SlColor.Surface)
            .safeDrawingPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 8.dp, end = 8.dp, top = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconTapTarget(
                icon = SlIcons.ArrowLeft,
                contentDescription = stringResource(R.string.action_back),
                onClick = onBack,
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = SlDimen.PanelPadding),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(8.dp))
            // 1. 지금 상태 한 문장과 스텝이의 말.
            Text(
                text = stringResource(
                    when (state.phase) {
                        FocusPhase.Running -> R.string.pomodoro_h_running
                        FocusPhase.Ready -> R.string.pomodoro_h_ready
                        FocusPhase.GoalMet -> R.string.pomodoro_h_goal_met
                        FocusPhase.NoApps -> R.string.pomodoro_h_no_apps
                        FocusPhase.ConditionOff -> R.string.pomodoro_h_off
                    },
                ),
                style = SlText.LockTitle,
                color = SlColor.TextPrimary,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = when (state.phase) {
                    FocusPhase.Running -> stringResource(R.string.pomodoro_stepi_running)
                    FocusPhase.Ready -> stringResource(R.string.pomodoro_stepi_ready)
                    FocusPhase.GoalMet -> stringResource(R.string.pomodoro_stepi_goal_met)
                    FocusPhase.NoApps -> stringResource(
                        R.string.pomodoro_stepi_no_apps,
                        Pomodoro.SESSION_MINUTES,
                    )
                    FocusPhase.ConditionOff -> stringResource(R.string.pomodoro_stepi_off)
                },
                style = SlText.Body,
                color = SlColor.TextSecondary,
                textAlign = TextAlign.Center,
            )

            // 2. 링 — 안에 스텝이와 남은 시간.
            Spacer(Modifier.height(40.dp))
            FocusRing(
                progress = if (state.running) state.progress else 0f,
                remainingMs = state.remainingMs,
                running = state.running,
                goalMet = state.phase == FocusPhase.GoalMet,
            )

            // 3. 오늘의 세션 점.
            Spacer(Modifier.height(32.dp))
            SessionDots(done = state.sessionsToday, goal = state.goal, running = state.running)
            Spacer(Modifier.height(12.dp))
            Text(
                text = if (state.running) {
                    stringResource(R.string.pomodoro_session_nth, state.sessionsToday + 1)
                } else {
                    stringResource(R.string.pomodoro_session_count, state.sessionsToday, state.goal)
                },
                style = SlText.Label,
                color = SlColor.TextSecondary,
            )
            Spacer(Modifier.height(24.dp))
        }

        Column(
            modifier = Modifier.padding(
                start = SlDimen.PanelPadding,
                end = SlDimen.PanelPadding,
                bottom = 16.dp,
            ),
        ) {
            // 세션이 도는 동안에는 버튼이 없습니다 — 멈춤도 처음부터도 없습니다.
            // 대신 왜 없는지를 버튼 자리에 적어 둡니다.
            when (state.phase) {
                FocusPhase.Ready -> {
                    PrimaryButton(
                        text = stringResource(R.string.pomodoro_start_next, Pomodoro.SESSION_MINUTES),
                        onClick = onStart,
                    )
                    FocusNote(stringResource(R.string.pomodoro_start_note))
                }

                FocusPhase.NoApps -> {
                    PrimaryButton(
                        text = stringResource(R.string.home_pick_apps),
                        onClick = onPickApps,
                    )
                    FocusNote(stringResource(R.string.pomodoro_no_apps_note))
                }

                FocusPhase.Running -> FocusNote(stringResource(R.string.pomodoro_running_note))

                FocusPhase.GoalMet, FocusPhase.ConditionOff -> Unit
            }
        }
    }
}

/** 248dp 링. 굵기 16, 끝은 둥글게. 값이 바뀌면 부드럽게 따라갑니다. */
@Composable
private fun FocusRing(progress: Float, remainingMs: Long, running: Boolean, goalMet: Boolean) {
    val sweep by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 600),
        label = "focusRing",
    )
    val track = SlColor.TrackOff
    val fill = SlColor.Brand
    val description = stringResource(R.string.pomodoro_grid_desc, formatCountdown(remainingMs))
    Box(
        modifier = Modifier
            .size(248.dp)
            .semantics(mergeDescendants = true) { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 16.dp.toPx()
            val inset = stroke / 2
            val arcSize = androidx.compose.ui.geometry.Size(size.width - stroke, size.height - stroke)
            val topLeft = androidx.compose.ui.geometry.Offset(inset, inset)
            drawArc(track, 0f, 360f, false, topLeft, arcSize, style = Stroke(stroke))
            if (sweep > 0f) {
                drawArc(
                    fill, -90f, 360f * sweep, false, topLeft, arcSize,
                    style = Stroke(stroke, cap = StrokeCap.Round),
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            StepLockMascot(
                modifier = Modifier.size(width = 52.dp, height = 64.dp),
                mood = when {
                    running -> MascotMood.Focusing
                    goalMet -> MascotMood.Happy
                    else -> MascotMood.Resting
                },
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = formatCountdown(remainingMs),
                style = SlText.RingValue,
                color = if (running) SlColor.TextPrimary else SlColor.TextTertiary,
                maxLines = 1,
            )
            Text(
                text = stringResource(if (running) R.string.pomodoro_left else R.string.pomodoro_waiting),
                style = SlText.Label,
                color = SlColor.TextSecondary,
            )
        }
    }
}

/**
 * 오늘의 세션 점. 끝난 세션은 주황, 지금 도는 세션은 옅은 주황, 남은 세션은 회색.
 * 목표를 넘겨 더 한 날은 점이 늘어납니다.
 */
@Composable
private fun SessionDots(done: Int, goal: Int, running: Boolean) {
    val count = maxOf(goal, done + if (running) 1 else 0).coerceIn(1, MAX_DOTS)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for (i in 0 until count) {
            val number = i + 1
            val isDone = i < done
            val isNow = running && i == done
            val description = when {
                isDone -> stringResource(R.string.pomodoro_plate_done, number)
                isNow -> stringResource(R.string.pomodoro_plate_now, number)
                else -> stringResource(R.string.pomodoro_plate_todo, number)
            }
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            isDone -> SlColor.Brand
                            isNow -> SlColor.BrandTint
                            else -> SlColor.TrackOff
                        },
                    )
                    .semantics { contentDescription = description },
            )
        }
    }
}

private const val MAX_DOTS = 8

/** 버튼 아래(또는 버튼 자리)의 한 줄 안내. */
@Composable
private fun FocusNote(text: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = SlDimen.TouchTarget),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = SlText.Caption,
            color = SlColor.TextSecondary,
            textAlign = TextAlign.Center,
        )
    }
}

@Preview(widthDp = 412, heightDp = 892)
@Composable
private fun PomodoroScreenPreview() {
    StepLockTheme {
        PomodoroScreen(
            state = PomodoroUiState(
                remainingMs = 14 * 60_000L + 13_000L,
                progress = 0.43f,
                running = true,
                sessionsToday = 2,
                goal = 3,
                phase = FocusPhase.Running,
            ),
            onBack = {},
            onStart = {},
            onPickApps = {},
        )
    }
}

@Preview(widthDp = 412, heightDp = 892)
@Composable
private fun PomodoroScreenIdlePreview() {
    StepLockTheme {
        PomodoroScreen(
            state = PomodoroUiState(
                remainingMs = Pomodoro.SESSION_MS,
                progress = 0f,
                running = false,
                sessionsToday = 1,
                goal = 3,
                phase = FocusPhase.Ready,
            ),
            onBack = {},
            onStart = {},
            onPickApps = {},
        )
    }
}
