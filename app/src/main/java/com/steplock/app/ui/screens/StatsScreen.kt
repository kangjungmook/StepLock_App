package com.steplock.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.steplock.app.R
import com.steplock.app.ads.SlBannerAd
import com.steplock.app.data.DailyStat
import com.steplock.app.data.LockSettings
import com.steplock.app.data.SampleData
import com.steplock.app.data.UnlockEvaluator
import com.steplock.app.ui.components.BottomNavBar
import com.steplock.app.ui.components.MascotMood
import com.steplock.app.ui.components.NavTab
import com.steplock.app.ui.components.SlEmptyState
import com.steplock.app.ui.components.SlPanel
import com.steplock.app.ui.components.SlSection
import com.steplock.app.ui.components.StepLockMascot
import com.steplock.app.ui.theme.SlColor
import com.steplock.app.ui.theme.SlDimen
import com.steplock.app.ui.theme.SlText
import com.steplock.app.ui.theme.StepLockTheme
import com.steplock.app.ui.util.durationLabel
import com.steplock.app.ui.util.formatThousands
import com.steplock.app.ui.util.minutesLabel
import com.steplock.app.ui.util.primaryCondition
import com.steplock.app.ui.util.progress
import java.time.DayOfWeek
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.abs

/**
 * 기록. 회색 바탕 위 흰 묶음 넷.
 *
 * 1. 달력: "최근 30일 · **14일** 채웠어요 🎉"와 동그라미 달력. 채운 날은 주황 원,
 *    조금이라도 간 날은 옅은 주황, 오늘(또는 고른 날)은 진한 테두리.
 * 2. 고른 날: 그날의 걸음 · 잠근 앱 사용 · 잠겨 있던 시간.
 * 3. 이번 주 걸음: "지난주보다 8,400걸음 더 걸었어요"와 둥근 막대 일곱 개.
 * 4. 하루 평균: 몇 줄.
 */
@Composable
fun StatsScreen(
    weekly: List<DailyStat>,
    monthly: List<DailyStat>,
    settings: LockSettings,
    streak: Int,
    longestStreak: Int,
    selectedTab: NavTab,
    onTabSelected: (NavTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val days = monthly.ifEmpty { weekly }
    val hasRecords = days.any { it.hasAnything }
    var selectedIndex by rememberSaveable(days.size) { mutableIntStateOf(days.lastIndex) }
    val selected = days.getOrNull(selectedIndex)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(SlColor.Background),
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = SlDimen.ScreenPadding)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.stats_title),
                style = SlText.Wordmark,
                color = SlColor.TextPrimary,
                modifier = Modifier
                    .heightIn(min = 56.dp)
                    .padding(start = 8.dp, top = 14.dp),
            )

            if (!hasRecords) {
                SlPanel(contentPadding = PaddingValues(SlDimen.PanelPadding)) {
                    SlEmptyState(
                        title = stringResource(R.string.stats_empty_title),
                        description = stringResource(R.string.stats_empty_desc),
                    )
                }
                return@Column
            }

            MonthSection(
                days = days,
                settings = settings,
                streak = streak,
                longest = longestStreak,
                selectedIndex = selectedIndex,
                onSelect = { selectedIndex = it },
            )

            if (selected != null) {
                DayDetail(day = selected, isToday = selectedIndex == days.lastIndex)
            }

            if (settings.stepsEnabled && days.size >= 7) {
                WeekSection(days = days, settings = settings)
            }

            AverageSection(days = days, settings = settings)
            Text(
                text = stringResource(R.string.stats_usage_note),
                style = SlText.Caption,
                color = SlColor.TextTertiary,
                modifier = Modifier.padding(horizontal = 8.dp),
            )
        }

        // 배너는 이 화면에만 둡니다. 기록이 하나도 없을 때는 붙이지 않습니다 —
        // 처음 켠 사람에게 빈 통계와 광고만 보이면 앱의 첫인상이 광고가 됩니다.
        if (monthly.any { it.hasAnything }) {
            SlBannerAd()
        }

        BottomNavBar(selected = selectedTab, onSelect = onTabSelected)
    }
}

/** 첫 묶음 — 채운 날 수, 연속 기록, 동그라미 달력. */
@Composable
private fun MonthSection(
    days: List<DailyStat>,
    settings: LockSettings,
    streak: Int,
    longest: Int,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
) {
    val achieved = days.count { UnlockEvaluator.isUnlocked(settings, it) }
    SlPanel(contentPadding = PaddingValues(SlDimen.PanelPadding)) {
        Row(verticalAlignment = Alignment.Bottom) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .semantics(mergeDescendants = true) {},
            ) {
                Text(
                    text = stringResource(R.string.stats_calendar_title, days.size),
                    style = SlText.Label,
                    color = SlColor.TextSecondary,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (achieved > 0) {
                        emphasizeOne(
                            stringResource(R.string.stats_h_month),
                            stringResource(R.string.stats_h_days, achieved),
                        )
                    } else {
                        AnnotatedString(stringResource(R.string.stats_h_month_zero))
                    },
                    style = SlText.HeroHeadline,
                    color = SlColor.TextPrimary,
                )
                if (streak > 0) {
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "🔥 " + stringResource(R.string.stats_streak_chip, streak, maxOf(streak, longest)),
                        style = SlText.Chip,
                        color = SlColor.BrandInk,
                        modifier = Modifier
                            .clip(RoundedCornerShape(SlDimen.RadiusSmall))
                            .background(SlColor.BrandTint)
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }
            StepLockMascot(
                modifier = Modifier.size(width = 56.dp, height = 69.dp),
                mood = if (achieved > 0) MascotMood.Happy else MascotMood.Resting,
            )
        }
        Spacer(Modifier.height(24.dp))
        CalendarGrid(
            days = days,
            settings = settings,
            selectedIndex = selectedIndex,
            onSelect = onSelect,
        )
    }
}

/**
 * 지난 날들을 요일에 맞춰 7칸씩. 첫 줄은 첫날의 요일만큼 비워 둡니다.
 * 동그라미는 40dp, 누르는 칸은 44dp 입니다.
 */
@Composable
private fun CalendarGrid(
    days: List<DailyStat>,
    settings: LockSettings,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
) {
    val hero = primaryCondition(settings)
    // 일요일부터 시작하는 달력 — 한국 달력의 흔한 순서입니다.
    val lead = days.firstOrNull()?.date?.dayOfWeek?.let { it.value % 7 } ?: 0
    val cells: List<Int?> = List(lead) { null } + days.indices.toList()
    val weekdays = listOf(DayOfWeek.SUNDAY) + DayOfWeek.entries.filter { it != DayOfWeek.SUNDAY }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row {
            weekdays.forEach { day ->
                Text(
                    text = day.getDisplayName(TextStyle.SHORT, Locale.KOREAN),
                    style = SlText.LabelSm,
                    color = SlColor.TextTertiary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        cells.chunked(7).forEach { week ->
            Row {
                week.forEach { index ->
                    if (index == null) {
                        Spacer(Modifier.weight(1f))
                    } else {
                        DayCell(
                            day = days[index],
                            done = UnlockEvaluator.isUnlocked(settings, days[index]),
                            progress = hero.progress(days[index], settings),
                            selected = index == selectedIndex,
                            onClick = { onSelect(index) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                repeat(7 - week.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun DayCell(
    day: DailyStat,
    done: Boolean,
    progress: Float,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val empty = !day.hasAnything
    val (container, content) = when {
        done -> SlColor.Brand to SlColor.OnBrand
        empty -> Color.Transparent to SlColor.TextTertiary
        progress > 0f -> SlColor.BrandTint to SlColor.BrandInk
        else -> Color.Transparent to SlColor.TextSecondary
    }
    val label = day.date.format(DateTimeFormatter.ofPattern("M월 d일", Locale.KOREAN))
    val state = stringResource(
        when {
            done -> R.string.stats_day_done
            empty -> R.string.stats_day_empty
            else -> R.string.stats_day_not
        },
    )
    Box(
        modifier = modifier
            .height(44.dp)
            .selectable(selected = selected, role = Role.Tab, onClick = onClick)
            .semantics { contentDescription = "$label, $state" },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(container)
                .then(
                    if (selected) Modifier.border(2.dp, SlColor.TextPrimary, CircleShape) else Modifier,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = day.date.dayOfMonth.toString(),
                style = SlText.LabelSm,
                color = content,
            )
        }
    }
}

/** 고른 날의 숫자 셋 — 흰 묶음 하나. */
@Composable
private fun DayDetail(day: DailyStat, isToday: Boolean) {
    val title = day.date.format(DateTimeFormatter.ofPattern("M월 d일 EEEE", Locale.KOREAN))
    SlPanel(contentPadding = PaddingValues(SlDimen.PanelPadding)) {
        Text(
            text = if (isToday) stringResource(R.string.stats_day_today, title) else title,
            style = SlText.Label,
            color = SlColor.TextSecondary,
        )
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            listOf(
                stringResource(R.string.unit_steps, day.steps.formatThousands()) to
                    stringResource(R.string.condition_steps),
                minutesLabel(day.blockedUsageMinutes) to stringResource(R.string.stats_row_usage),
                minutesLabel(day.lockedMinutes) to stringResource(R.string.stats_row_locked),
            ).forEach { (value, label) ->
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .semantics(mergeDescendants = true) {},
                ) {
                    Text(text = value, style = SlText.FigureValue, color = SlColor.TextPrimary, maxLines = 1)
                    Spacer(Modifier.height(2.dp))
                    Text(text = label, style = SlText.Caption, color = SlColor.TextSecondary)
                }
            }
        }
    }
}

/**
 * 이번 주 걸음 — 지난주와 견준 한 문장, 그리고 둥근 막대 일곱 개.
 * 목표를 채운 날은 주황, 아닌 날은 옅은 회색입니다.
 */
@Composable
private fun WeekSection(days: List<DailyStat>, settings: LockSettings) {
    val thisWeek = days.takeLast(7)
    val lastWeek = days.dropLast(7).takeLast(7)
    val thisSum = thisWeek.sumOf { it.steps }
    val headline = if (lastWeek.size == 7 && lastWeek.any { it.steps > 0 }) {
        val diff = thisSum - lastWeek.sumOf { it.steps }
        emphasizeOne(
            stringResource(if (diff >= 0) R.string.stats_h_week_more else R.string.stats_h_week_less),
            stringResource(R.string.unit_steps, abs(diff).formatThousands()),
        )
    } else {
        emphasizeOne(
            stringResource(R.string.stats_h_week_first),
            stringResource(R.string.unit_steps, thisSum.formatThousands()),
        )
    }
    val max = maxOf(thisWeek.maxOf { it.steps }, settings.stepGoal, 1)
    val todayLabel = stringResource(R.string.home_week_today)

    SlPanel(contentPadding = PaddingValues(SlDimen.PanelPadding)) {
        Text(
            text = stringResource(R.string.stats_week_label),
            style = SlText.Label,
            color = SlColor.TextSecondary,
        )
        Spacer(Modifier.height(4.dp))
        Text(text = headline, style = SlText.HeroHeadline, color = SlColor.TextPrimary)
        Spacer(Modifier.height(24.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            thisWeek.forEachIndexed { index, day ->
                val isToday = index == thisWeek.lastIndex
                val dayName = if (isToday) {
                    todayLabel
                } else {
                    day.date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.KOREAN)
                }
                val reached = day.steps >= settings.stepGoal
                val description = stringResource(
                    R.string.stats_week_bar_desc,
                    dayName,
                    day.steps.formatThousands(),
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .semantics(mergeDescendants = true) { contentDescription = description },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.BottomCenter,
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .fillMaxHeight((day.steps.toFloat() / max).coerceIn(0.04f, 1f))
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (reached) SlColor.Brand else SlColor.TrackOff),
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = dayName,
                        style = if (isToday) SlText.Chip else SlText.LabelSm,
                        color = if (isToday) SlColor.TextPrimary else SlColor.TextTertiary,
                    )
                }
            }
        }
    }
}

/** 하루 평균 — 이름과 값 한 줄씩. */
@Composable
private fun AverageSection(days: List<DailyStat>, settings: LockSettings) {
    val averages = buildList {
        if (settings.stepsEnabled) {
            add(
                stringResource(R.string.condition_steps) to
                    stringResource(R.string.unit_steps, days.average { it.steps }.formatThousands()),
            )
        }
        add(stringResource(R.string.stats_row_usage) to minutesLabel(days.average { it.blockedUsageMinutes }))
        add(stringResource(R.string.stats_row_locked) to minutesLabel(days.average { it.lockedMinutes }))
        if (settings.sleepEnabled) {
            add(stringResource(R.string.condition_sleep) to durationLabel(days.average { it.sleepMinutes }))
        }
        if (settings.pomodoroEnabled) {
            add(
                stringResource(R.string.condition_pomodoro) to
                    stringResource(R.string.unit_sessions, days.average { it.pomodoroSessions }),
            )
        }
    }
    SlSection(title = stringResource(R.string.stats_average_title)) {
        averages.forEach { (label, value) ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .padding(horizontal = SlDimen.PanelPadding)
                    .semantics(mergeDescendants = true) {},
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = label,
                    style = SlText.Body,
                    color = SlColor.TextSecondary,
                    modifier = Modifier.weight(1f),
                )
                Text(text = value, style = SlText.RowNumeral, color = SlColor.TextPrimary)
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

/** [template] 의 %1$s 자리에 [value] 를 넣고 그 부분만 주황으로 칠합니다. */
@Composable
private fun emphasizeOne(template: String, value: String): AnnotatedString {
    val marker = "%1\$s"
    val at = template.indexOf(marker)
    if (at < 0) return AnnotatedString(template)
    val color = SlColor.BrandInk
    return buildAnnotatedString {
        append(template.substring(0, at))
        withStyle(SpanStyle(color = color)) { append(value) }
        append(template.substring(at + marker.length))
    }
}

private val DailyStat.hasAnything: Boolean
    get() = steps > 0 || sleepMinutes > 0 || pomodoroSessions > 0 ||
        blockedUsageMinutes > 0 || lockedMinutes > 0

private inline fun List<DailyStat>.average(value: (DailyStat) -> Int): Int =
    if (isEmpty()) 0 else sumOf(value) / size

@Preview(widthDp = 412, heightDp = 892)
@Composable
private fun StatsScreenPreview() {
    StepLockTheme {
        StatsScreen(
            weekly = SampleData.weekly,
            monthly = SampleData.monthly,
            settings = SampleData.settings,
            streak = 5,
            longestStreak = 12,
            selectedTab = NavTab.Stats,
            onTabSelected = {},
        )
    }
}

@Preview(widthDp = 412, heightDp = 892, name = "Dark")
@Composable
private fun StatsScreenPreviewDark() {
    StepLockTheme(darkTheme = true) {
        StatsScreen(
            weekly = SampleData.weekly,
            monthly = SampleData.monthly,
            settings = SampleData.settings,
            streak = 5,
            longestStreak = 12,
            selectedTab = NavTab.Stats,
            onTabSelected = {},
        )
    }
}
