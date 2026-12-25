package com.steplock.app.ui.screens

import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.steplock.app.R
import com.steplock.app.ads.SlBannerAd
import com.steplock.app.data.DailyStat
import com.steplock.app.data.LockSettings
import com.steplock.app.data.SampleData
import com.steplock.app.data.UnlockEvaluator
import com.steplock.app.data.comparableLastWeek
import com.steplock.app.data.hasAnything
import com.steplock.app.data.statAverages
import com.steplock.app.data.estimateWalk
import com.steplock.app.ui.components.BottomNavBar
import com.steplock.app.ui.components.HourlyBars
import com.steplock.app.ui.components.MascotMood
import com.steplock.app.ui.components.NavTab
import com.steplock.app.ui.components.SectionLabel
import com.steplock.app.ui.components.SlBand
import com.steplock.app.ui.components.SlEmptyState
import com.steplock.app.ui.components.SlIcons
import com.steplock.app.ui.components.SlTextTabs
import com.steplock.app.ui.components.StepLockMascot
import com.steplock.app.ui.theme.SlColor
import com.steplock.app.ui.theme.SlDimen
import com.steplock.app.ui.theme.SlText
import com.steplock.app.ui.theme.StepLockTheme
import com.steplock.app.ui.util.UnlockCondition
import com.steplock.app.ui.util.currentText
import com.steplock.app.ui.util.durationLabel
import com.steplock.app.ui.util.emphasized
import com.steplock.app.ui.util.formatThousands
import com.steplock.app.ui.util.goalText
import com.steplock.app.ui.util.isAchieved
import com.steplock.app.ui.util.minutesLabel
import com.steplock.app.ui.util.primaryCondition
import com.steplock.app.ui.util.progress
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.abs

/** 기록 화면이 보여 주는 범위. */
enum class StatsPeriod(@StringRes val labelRes: Int) {
    Day(R.string.stats_tab_day),
    Week(R.string.stats_tab_week),
    Month(R.string.stats_tab_month),
}

/**
 * 기록 — 흰 면 하나에 글자 탭 셋.
 *
 * - 일간: 요일마다 작은 링, 고른 날의 걸음과 시간대별 막대, 거리 · 칼로리 · 걸은 시간,
 *   평소와 견준 한마디.
 * - 주간: 지난주와 견준 한 문장과 막대 일곱 개, 이레 평균.
 * - 월간: 채운 날 수와 연속 기록, 동그라미 달력, 고른 날의 숫자, 30일 평균.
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
    /** 최근 7일의 시간대별 걸음. 이 기기에서 센 날만 있습니다. */
    hourlySteps: Map<LocalDate, List<Int>> = emptyMap(),
    initialPeriod: StatsPeriod = StatsPeriod.Day,
) {
    val days = monthly.ifEmpty { weekly }
    val hasRecords = days.any { it.hasAnything }
    var period by rememberSaveable { mutableStateOf(initialPeriod) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(SlColor.Surface),
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .statusBarsPadding()
                .verticalScroll(rememberScrollState()),
        ) {
            Text(
                text = stringResource(R.string.stats_title),
                style = SlText.Greeting,
                color = SlColor.TextPrimary,
                modifier = Modifier
                    .padding(horizontal = SlDimen.ScreenPadding)
                    .padding(top = 16.dp, bottom = 8.dp),
            )

            if (!hasRecords) {
                SlEmptyState(
                    title = stringResource(R.string.stats_empty_title),
                    description = stringResource(R.string.stats_empty_desc),
                )
                return@Column
            }

            SlTextTabs(
                options = StatsPeriod.entries.map { stringResource(it.labelRes) },
                selectedIndex = period.ordinal,
                onSelect = { period = StatsPeriod.entries[it] },
                modifier = Modifier.padding(horizontal = 12.dp),
            )
            Spacer(Modifier.height(24.dp))
            when (period) {
                StatsPeriod.Day -> DayTab(days = days, settings = settings, hourlySteps = hourlySteps)
                StatsPeriod.Week -> WeekTab(days = days, settings = settings)
                StatsPeriod.Month -> MonthTab(
                    days = days,
                    settings = settings,
                    streak = streak,
                    longest = longestStreak,
                )
            }
            Spacer(Modifier.height(32.dp))
        }

        // 배너는 이 화면에만 둡니다. 기록이 하나도 없을 때는 붙이지 않습니다 —
        // 처음 켠 사람에게 빈 통계와 광고만 보이면 앱의 첫인상이 광고가 됩니다.
        if (hasRecords) {
            SlBannerAd()
        }

        BottomNavBar(selected = selectedTab, onSelect = onTabSelected)
    }
}

/** 좌우 24 를 지키는 묶음. 굵은 띠([SlBand])는 화면 끝까지 닿아야 해서 묶음 밖에 둡니다. */
@Composable
private fun Inset(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = SlDimen.ScreenPadding),
        content = content,
    )
}

// ── 일간 ────────────────────────────────────────────────────────────────

@Composable
private fun DayTab(days: List<DailyStat>, settings: LockSettings, hourlySteps: Map<LocalDate, List<Int>>) {
    val week = days.takeLast(7)
    var selectedIndex by rememberSaveable(week.size) { mutableIntStateOf(week.lastIndex) }
    val day = week[selectedIndex.coerceIn(week.indices)]
    val isToday = selectedIndex == week.lastIndex
    // 걸음 조건을 끈 사람에게 "0걸음"만 크게 보이지 않게, 센 걸음이 없으면 켠 조건을 보여 줍니다.
    val hero = primaryCondition(settings)
    val countsSteps = settings.stepsEnabled || day.steps > 0

    WeekStrip(days = week, settings = settings, selectedIndex = selectedIndex, onSelect = { selectedIndex = it })
    Spacer(Modifier.height(32.dp))
    Inset {
        Text(
            text = if (!countsSteps) {
                stringResource(hero.titleRes)
            } else if (isToday) {
                stringResource(R.string.stats_today_steps)
            } else {
                stringResource(R.string.stats_day_steps, day.date.format(DAY_FORMAT))
            },
            style = SlText.Label,
            color = SlColor.TextSecondary,
        )
        Text(
            text = if (countsSteps) day.steps.formatThousands() else hero.currentText(day),
            style = if (countsSteps) SlText.HeroNumeral else SlText.HomeBig,
            color = SlColor.TextPrimary,
        )

        val hours = hourlySteps[day.date].orEmpty()
        val counted = hours.sum()
        if (counted > 0) {
            val peak = hours.indices.maxBy { hours[it] }
            Text(
                text = stringResource(R.string.stats_peak_hour, hourName(peak)),
                style = SlText.Label,
                color = SlColor.BrandInk,
            )
            Spacer(Modifier.height(24.dp))
            val description = stringResource(R.string.stats_hourly_desc, hourName(peak), hours[peak].formatThousands())
            HourlyBars(
                hours = hours,
                modifier = Modifier
                    .height(112.dp)
                    .semantics { contentDescription = description },
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                listOf(
                    R.string.stats_axis_0,
                    R.string.stats_axis_6,
                    R.string.stats_axis_12,
                    R.string.stats_axis_18,
                    R.string.stats_axis_24,
                ).forEach {
                    Text(text = stringResource(it), style = SlText.Caption, color = SlColor.TextTertiary)
                }
            }
            // 앱이 멈춰 있던 동안의 걸음은 몇 시에 걸었는지 알 수 없습니다. 합계와 막대가
            // 눈에 띄게 다를 때만 이유를 적습니다.
            if (counted < day.steps * 0.9f) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.stats_hourly_partial),
                    style = SlText.Caption,
                    color = SlColor.TextTertiary,
                )
            }
        }

        if (countsSteps) {
            Spacer(Modifier.height(24.dp))
            val walk = estimateWalk(day.steps)
            Figures(
                stringResource(R.string.stats_distance) to
                    stringResource(R.string.stats_distance_value, walk.kilometers),
                stringResource(R.string.stats_kcal) to stringResource(R.string.stats_kcal_value, walk.kcal),
                stringResource(R.string.stats_walk_time) to
                    stringResource(R.string.stats_about, minutesLabel(walk.minutes)),
            )
        }
        Spacer(Modifier.height(24.dp))
    }
    SlBand()
    Spacer(Modifier.height(24.dp))
    if (countsSteps) UsualComparison(day = day, others = days - day, isToday = isToday)
    Inset {
        Spacer(Modifier.height(16.dp))
        ValueRow(SlIcons.Eye, stringResource(R.string.stats_row_usage), minutesLabel(day.blockedUsageMinutes))
        ValueRow(SlIcons.Lock, stringResource(R.string.stats_row_locked), minutesLabel(day.lockedMinutes))
        Spacer(Modifier.height(8.dp))
        UsageNote()
    }
}

/** 요일과 작은 링 일곱 개. 고른 날은 옅은 살구 칸으로 표시합니다. */
@Composable
private fun WeekStrip(
    days: List<DailyStat>,
    settings: LockSettings,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
) {
    val hero = primaryCondition(settings)
    val todayLabel = stringResource(R.string.home_week_today)
    val track = SlColor.TrackOff
    val fill = SlColor.Accent
    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        days.forEachIndexed { index, day ->
            val selected = index == selectedIndex
            val done = UnlockEvaluator.isUnlocked(settings, day)
            val progress = if (done) 1f else hero.progress(day, settings).coerceAtMost(0.96f)
            val name = if (index == days.lastIndex) todayLabel else day.weekday()
            val description = day.date.format(DAY_FORMAT) + ", " + stringResource(day.stateRes(done))
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(SlDimen.RadiusField))
                    .background(if (selected) SlColor.BrandTintAlt else Color.Transparent)
                    .selectable(selected = selected, role = Role.Tab, onClick = { onSelect(index) })
                    .semantics { contentDescription = description }
                    .padding(vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = name,
                    style = if (selected) SlText.Chip else SlText.LabelSm,
                    color = if (selected) SlColor.TextPrimary else SlColor.TextSecondary,
                )
                Canvas(Modifier.size(28.dp)) {
                    val width = 4.dp.toPx()
                    val arc = Size(size.width - width, size.height - width)
                    val at = Offset(width / 2, width / 2)
                    drawArc(track, 0f, 360f, false, at, arc, style = Stroke(width))
                    if (progress > 0f) {
                        drawArc(fill, -90f, 360f * progress, false, at, arc, style = Stroke(width, cap = StrokeCap.Round))
                    }
                }
            }
        }
    }
}

/** 이름과 값 셋을 나란히. */
@Composable
private fun Figures(vararg items: Pair<String, String>) {
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        items.forEach { (label, value) ->
            Column(modifier = Modifier.weight(1f).semantics(mergeDescendants = true) {}) {
                Text(text = label, style = SlText.Caption, color = SlColor.TextSecondary)
                Spacer(Modifier.height(4.dp))
                Text(text = value, style = SlText.StepperValue, color = SlColor.TextPrimary, maxLines = 1)
            }
        }
    }
}

/** 평소(기록이 있는 다른 날들의 평균)와 견준 한마디. 견줄 날이 사흘은 있어야 보입니다. */
@Composable
private fun UsualComparison(day: DailyStat, others: List<DailyStat>, isToday: Boolean) {
    val walked = others.filter { it.steps > 0 }
    if (walked.size < 3) return
    val usual = walked.sumOf { it.steps } / walked.size
    val diff = day.steps - usual
    val amount = abs(diff).formatThousands()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = SlDimen.ScreenPadding)
            .semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = when {
                    diff >= 0 -> stringResource(R.string.stats_usual_more, amount)
                    // 오늘은 아직 끝나지 않아서 "덜 걸었다"고 하지 않습니다.
                    isToday -> stringResource(R.string.stats_usual_left, amount)
                    else -> stringResource(R.string.stats_usual_less, amount)
                },
                style = SlText.StatusTitle,
                color = SlColor.TextPrimary,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.stats_usual_avg, walked.size, usual.formatThousands()),
                style = SlText.BodySm,
                color = SlColor.TextSecondary,
            )
        }
        StepLockMascot(height = 96.dp, mood = if (diff >= 0) MascotMood.Happy else MascotMood.Walking)
    }
}

/** 자정은 "밤 12시", 낮 12시는 "낮 12시"로. 말로 할 때처럼 때를 붙입니다. */
@Composable
private fun hourName(hour: Int): String = stringResource(
    when (hour) {
        in 1..4 -> R.string.hour_dawn
        in 5..10 -> R.string.hour_morning
        in 11..16 -> R.string.hour_day
        in 17..20 -> R.string.hour_evening
        else -> R.string.hour_night
    },
    if (hour % 12 == 0) 12 else hour % 12,
)

// ── 주간 ────────────────────────────────────────────────────────────────

/** 지난주와 견준 한 문장과 둥근 막대 일곱 개. 목표를 채운 날은 주황, 아닌 날은 살구입니다. */
@Composable
private fun WeekTab(days: List<DailyStat>, settings: LockSettings) {
    val thisWeek = days.takeLast(7)
    val lastWeek = comparableLastWeek(days)
    val thisSum = thisWeek.sumOf { it.steps }
    val hero = primaryCondition(settings)
    // 걸음을 세지 않는 주에는 막대가 켠 조건의 달성률이 됩니다.
    val countsSteps = settings.stepsEnabled || thisSum > 0
    val headline = if (!countsSteps) {
        emphasized(
            stringResource(R.string.stats_h_month),
            stringResource(R.string.stats_h_days, thisWeek.count { UnlockEvaluator.isUnlocked(settings, it) }),
        )
    } else if (lastWeek != null) {
        val diff = thisSum - lastWeek.sumOf { it.steps }
        emphasized(
            stringResource(if (diff >= 0) R.string.stats_h_week_more else R.string.stats_h_week_less),
            stringResource(R.string.unit_steps, abs(diff).formatThousands()),
        )
    } else {
        emphasized(
            stringResource(R.string.stats_h_week_first),
            stringResource(R.string.unit_steps, thisSum.formatThousands()),
        )
    }
    val goal = settings.stepGoal
    val max = maxOf(thisWeek.maxOf { it.steps }, goal, 1)
    val todayLabel = stringResource(R.string.home_week_today)

    Inset {
        Text(
            text = thisWeek.first().date.format(DAY_FORMAT) + " – " + thisWeek.last().date.format(DAY_FORMAT),
            style = SlText.Label,
            color = SlColor.TextSecondary,
        )
        Spacer(Modifier.height(4.dp))
        Text(text = headline, style = SlText.HeroHeadline, color = SlColor.TextPrimary)
        Spacer(Modifier.height(32.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            thisWeek.forEachIndexed { index, day ->
                val isToday = index == thisWeek.lastIndex
                val dayName = if (isToday) todayLabel else day.weekday()
                val description = if (countsSteps) {
                    stringResource(R.string.stats_week_bar_desc, dayName, day.steps.formatThousands())
                } else {
                    dayName + ", " + hero.currentText(day)
                }
                val fraction = if (countsSteps) day.steps.toFloat() / max else hero.progress(day, settings)
                val reached = if (countsSteps) day.steps >= goal else hero.isAchieved(day, settings)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .semantics(mergeDescendants = true) { contentDescription = description },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(modifier = Modifier.height(168.dp).fillMaxWidth(), contentAlignment = Alignment.BottomCenter) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .fillMaxHeight(fraction.coerceIn(0.04f, 1f))
                                .clip(RoundedCornerShape(SlDimen.RadiusSmall))
                                .background(
                                    when {
                                        reached -> SlColor.Accent
                                        fraction > 0f -> SlColor.BrandTint
                                        else -> SlColor.TrackOff
                                    },
                                ),
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = dayName,
                        style = if (isToday) SlText.Chip else SlText.LabelSm,
                        color = if (isToday) SlColor.TextPrimary else SlColor.TextSecondary,
                    )
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = stringResource(
                R.string.stats_week_goal_note,
                (if (countsSteps) UnlockCondition.Steps else hero).goalText(settings),
            ),
            style = SlText.Caption,
            color = SlColor.TextTertiary,
        )
        Spacer(Modifier.height(24.dp))
    }
    SlBand()
    Averages(title = stringResource(R.string.stats_average_week), days = thisWeek, settings = settings)
}

// ── 월간 ────────────────────────────────────────────────────────────────

/** 채운 날 수, 연속 기록, 동그라미 달력, 고른 날의 숫자. */
@Composable
private fun MonthTab(days: List<DailyStat>, settings: LockSettings, streak: Int, longest: Int) {
    val achieved = days.count { UnlockEvaluator.isUnlocked(settings, it) }
    var selectedIndex by rememberSaveable(days.size) { mutableIntStateOf(days.lastIndex) }
    val selected = days[selectedIndex.coerceIn(days.indices)]
    Inset {
        Row(verticalAlignment = Alignment.Bottom) {
            Column(modifier = Modifier.weight(1f).semantics(mergeDescendants = true) {}) {
                Text(
                    text = stringResource(R.string.stats_calendar_title, days.size),
                    style = SlText.Label,
                    color = SlColor.TextSecondary,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (achieved > 0) {
                        emphasized(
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
                    Spacer(Modifier.height(8.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(SlIcons.Flame, null, tint = SlColor.BrandInk, modifier = Modifier.size(16.dp))
                        Text(
                            text = stringResource(R.string.stats_streak_chip, streak, maxOf(streak, longest)),
                            style = SlText.Label,
                            color = SlColor.TextPrimary,
                        )
                    }
                }
            }
            StepLockMascot(height = 96.dp, mood = if (achieved > 0) MascotMood.Happy else MascotMood.Resting)
        }
        Spacer(Modifier.height(32.dp))
        CalendarGrid(
            days = days,
            settings = settings,
            selectedIndex = selectedIndex,
            onSelect = { selectedIndex = it },
        )
        Spacer(Modifier.height(24.dp))
        Text(
            text = selected.date.format(DateTimeFormatter.ofPattern("M월 d일 EEEE", Locale.KOREAN)),
            style = SlText.StatusTitle,
            color = SlColor.TextPrimary,
        )
        Spacer(Modifier.height(12.dp))
        Figures(
            stringResource(R.string.condition_steps) to
                stringResource(R.string.unit_steps, selected.steps.formatThousands()),
            stringResource(R.string.stats_row_usage) to minutesLabel(selected.blockedUsageMinutes),
            stringResource(R.string.stats_row_locked) to minutesLabel(selected.lockedMinutes),
        )
        Spacer(Modifier.height(24.dp))
    }
    SlBand()
    Averages(title = stringResource(R.string.stats_average_title), days = days, settings = settings)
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
    val label = day.date.format(DAY_FORMAT)
    val state = stringResource(day.stateRes(done))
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

// ── 함께 쓰는 줄 ──────────────────────────────────────────────────────────

/** 하루 평균 — 아이콘 · 이름 · 값 한 줄씩. 어떤 날로 나누는지는 [statAverages] 에 있습니다. */
@Composable
private fun Averages(title: String, days: List<DailyStat>, settings: LockSettings) {
    val average = remember(days) { statAverages(days) }
    val none = stringResource(R.string.stats_day_empty)
    Inset(Modifier.padding(top = 24.dp)) {
        SectionLabel(text = title)
        Spacer(Modifier.height(8.dp))
        if (settings.stepsEnabled) {
            ValueRow(
                SlIcons.Steps,
                stringResource(R.string.condition_steps),
                average.steps?.let { stringResource(R.string.unit_steps, it.formatThousands()) } ?: none,
            )
        }
        if (settings.sleepEnabled) {
            ValueRow(
                SlIcons.Moon,
                stringResource(R.string.condition_sleep),
                average.sleepMinutes?.let { durationLabel(it) } ?: none,
            )
        }
        if (settings.pomodoroEnabled) {
            ValueRow(
                SlIcons.Timer,
                stringResource(R.string.condition_pomodoro),
                average.sessions?.let { stringResource(R.string.unit_sessions_average, it) } ?: none,
            )
        }
        ValueRow(
            SlIcons.Eye,
            stringResource(R.string.stats_row_usage),
            average.blockedUsageMinutes?.let { minutesLabel(it) } ?: none,
        )
        ValueRow(
            SlIcons.Lock,
            stringResource(R.string.stats_row_locked),
            average.lockedMinutes?.let { minutesLabel(it) } ?: none,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(
                if (average.todayOnly) R.string.stats_average_note_today else R.string.stats_average_note,
            ),
            style = SlText.Caption,
            color = SlColor.TextTertiary,
        )
    }
}

@Composable
private fun ValueRow(icon: ImageVector, label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = SlColor.BrandInk, modifier = Modifier.size(22.dp))
        Text(text = label, style = SlText.ListItem, color = SlColor.TextPrimary, modifier = Modifier.weight(1f))
        Text(text = value, style = SlText.RowNumeral, color = SlColor.TextPrimary)
    }
}

@Composable
private fun UsageNote() {
    Text(
        text = stringResource(R.string.stats_usage_note),
        style = SlText.Caption,
        color = SlColor.TextTertiary,
    )
}

private val DAY_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("M월 d일", Locale.KOREAN)

private fun DailyStat.weekday(): String = date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.KOREAN)

@StringRes
private fun DailyStat.stateRes(done: Boolean): Int = when {
    done -> R.string.stats_day_done
    !hasAnything -> R.string.stats_day_empty
    else -> R.string.stats_day_not
}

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
            hourlySteps = SampleData.hourlySteps,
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
            hourlySteps = SampleData.hourlySteps,
            selectedTab = NavTab.Stats,
            onTabSelected = {},
        )
    }
}

@Preview(widthDp = 412, heightDp = 892, name = "Week")
@Composable
private fun StatsScreenWeekPreview() {
    StepLockTheme {
        StatsScreen(
            weekly = SampleData.weekly,
            monthly = SampleData.monthly,
            settings = SampleData.settings,
            streak = 5,
            longestStreak = 12,
            selectedTab = NavTab.Stats,
            onTabSelected = {},
            initialPeriod = StatsPeriod.Week,
        )
    }
}

@Preview(widthDp = 412, heightDp = 892, name = "Month")
@Composable
private fun StatsScreenMonthPreview() {
    StepLockTheme {
        StatsScreen(
            weekly = SampleData.weekly,
            monthly = SampleData.monthly,
            settings = SampleData.settings,
            streak = 5,
            longestStreak = 12,
            selectedTab = NavTab.Stats,
            onTabSelected = {},
            initialPeriod = StatsPeriod.Month,
        )
    }
}

/** 걸음 조건을 끄고 수면만 쓰는 경우 — "0걸음" 대신 수면이 주인공입니다. */
@Preview(widthDp = 412, heightDp = 892, name = "No steps")
@Composable
private fun StatsScreenNoStepsPreview() {
    StepLockTheme {
        StatsScreen(
            weekly = SampleData.weekly.map { it.copy(steps = 0) },
            monthly = SampleData.monthly.map { it.copy(steps = 0) },
            settings = SampleData.settings.copy(stepsEnabled = false),
            streak = 0,
            longestStreak = 0,
            selectedTab = NavTab.Stats,
            onTabSelected = {},
        )
    }
}
