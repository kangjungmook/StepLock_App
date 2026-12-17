package com.steplock.app.ui.screens

import androidx.compose.foundation.background
import com.steplock.app.ui.components.TrailMap
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.layout.layout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.buildAnnotatedString
import com.steplock.app.R
import com.steplock.app.data.DailyStat
import com.steplock.app.data.InstalledApp
import com.steplock.app.data.LockSettings
import com.steplock.app.data.Pomodoro
import com.steplock.app.data.SampleData
import com.steplock.app.data.TemporaryAllow
import com.steplock.app.data.UnlockEvaluator
import com.steplock.app.ui.components.AppIcon
import com.steplock.app.ui.components.BottomNavBar
import com.steplock.app.ui.components.BubbleTail
import com.steplock.app.ui.components.ConditionRow
import com.steplock.app.ui.components.IconTile
import com.steplock.app.ui.components.MascotMood
import com.steplock.app.ui.components.NavTab
import com.steplock.app.ui.components.PrimaryButton
import com.steplock.app.ui.components.SlChevron
import com.steplock.app.ui.components.SlDetailRow
import com.steplock.app.ui.components.SlDivider
import com.steplock.app.ui.components.SlEmptyState
import com.steplock.app.ui.components.SlIcons
import com.steplock.app.ui.components.SlPanel
import com.steplock.app.ui.components.StepLockMascot
import com.steplock.app.ui.components.StepiSays
import com.steplock.app.ui.theme.SlColor
import com.steplock.app.ui.theme.SlDimen
import com.steplock.app.ui.theme.SlText
import com.steplock.app.ui.theme.StepLockTheme
import com.steplock.app.ui.util.UnlockCondition
import com.steplock.app.ui.util.durationLabel
import com.steplock.app.ui.util.enabledConditions
import com.steplock.app.ui.util.formatThousands
import com.steplock.app.ui.util.isAchieved
import com.steplock.app.ui.util.minutesLabel
import com.steplock.app.ui.util.numeralText
import com.steplock.app.ui.util.primaryCondition
import com.steplock.app.ui.util.progress
import com.steplock.app.ui.util.sleepGoalLabel
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.roundToInt

/**
 * 홈. **할 일의 양을 가장 크게** 말하고, 그 아래로 길 → 나머지 조건 → 오늘 한눈에 →
 * 최근 7일 → 오늘 막은 앱 순서입니다.
 *
 * 1. 지금: 어떤 앱이 잠겼는지 한 줄, 그리고 큰 숫자 "2,760보" + "더 걸으면 잠금이 풀려요".
 *    화면을 연 사람이 가장 알고 싶은 "얼마나 더"를 제일 먼저, 제일 크게 답합니다.
 * 2. 길: 스텝이가 굵은 길 위를 걸어가고, 끝에는 자물쇠가 있습니다(2k · 4k · 6k 이정표).
 * 3. 나머지 조건: 옅은 띠 한 줄씩("수면 7시간 채웠어요 ✓").
 * 4. 오늘 한눈에: 숫자 넷을 2×2로. 칸은 선으로만 나눕니다.
 * 5. 최근 7일: 걸음 막대와 목표 점선. 채운 날은 진한 색, 오늘은 가장 진한 색.
 * 6. 오늘 막은 앱: 앱마다 막은 횟수만큼 차는 막대.
 *
 * 카드를 쌓지 않습니다. 구역은 44dp 여백과 섹션 제목으로 나누고, 면을 쓰는 건
 * 나머지 조건 띠뿐입니다. 하단 탭은 내용 위에 떠 있고, 내용은 그 뒤로 흐릅니다.
 */
@Composable
fun HomeScreen(
    userName: String?,
    stat: DailyStat,
    settings: LockSettings,
    /** 잠그고 있는 앱. 이미 걸러진 목록입니다. */
    apps: List<InstalledApp>,
    selectedTab: NavTab,
    onTabSelected: (NavTab) -> Unit,
    onManageLocks: () -> Unit,
    onPomodoroClick: () -> Unit,
    streak: Int,
    /** 권한이 꺼져 감시가 멈춘 경우의 제목·설명. 정상이면 둘 다 null입니다. */
    warningTitle: String?,
    warningDescription: String?,
    onWarningClick: () -> Unit,
    modifier: Modifier = Modifier,
    /**
     * 고장은 아니지만 해 두면 좋은 일(삼성 헬스 걸음 연결 · 배터리 제한 풀기). 경고보다
     * 조용하게, 경고가 없을 때만 보입니다. 없으면 null.
     */
    hintTitle: String? = null,
    hintDescription: String? = null,
    onHintClick: () -> Unit = {},
    /** 집중 세션이 도는 중. 감시 서비스는 이 동안 조건과 무관하게 잠급니다. */
    focusing: Boolean = false,
    /** 임시 허용이 끝나는 시각(epoch ms). 이미 지났을 수 있습니다. */
    temporaryAllowUntil: Long? = null,
    /** 오늘까지 7일. 마지막 항목이 오늘입니다. */
    weekly: List<DailyStat> = emptyList(),
    /** 오늘 잠금 화면으로 막은 횟수 — 패키지 이름별. */
    blockedToday: Map<String, Int> = emptyMap(),
    /** 오늘 더 쓸 수 있는 임시 허용 횟수. */
    temporaryAllowRemaining: Int = TemporaryAllow.DAILY_LIMIT,
    /** 오늘 잠근 앱별 사용 시간(ms). */
    usageToday: Map<String, Long> = emptyMap(),
) {
    val conditions = enabledConditions(settings)
    val allowActive = rememberAllowActive(temporaryAllowUntil)

    // 홈의 결론은 **감시 서비스와 같은 규칙**이어야 합니다. 화면과 실제가 어긋나면
    // 사용자는 둘 다 믿지 않습니다. 집중이 허용보다 먼저입니다 — 감시 서비스도
    // 집중 중에는 5분 허용을 듣지 않습니다.
    val status = when {
        apps.isEmpty() && !focusing -> HomeStatus.Idle
        focusing -> HomeStatus.Focusing
        allowActive -> HomeStatus.Allowed
        UnlockEvaluator.isUnlocked(settings, stat) -> HomeStatus.Unlocked
        else -> HomeStatus.Locked
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(SlColor.Background),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(
                    start = SlDimen.ScreenPadding,
                    end = SlDimen.ScreenPadding,
                    top = 12.dp,
                    bottom = SlDimen.FloatingNavReserve,
                )
                .navigationBarsPadding(),
        ) {
            HomeHeader(userName = userName, stat = stat, streak = streak)

            if (warningTitle != null && warningDescription != null) {
                Spacer(Modifier.height(20.dp))
                PermissionWarning(
                    title = warningTitle,
                    description = warningDescription,
                    onClick = onWarningClick,
                )
            } else if (hintTitle != null && hintDescription != null) {
                Spacer(Modifier.height(20.dp))
                HomeHint(title = hintTitle, description = hintDescription, onClick = onHintClick)
            }

            when {
                status == HomeStatus.Idle -> {
                    // 잠근 앱이 없으면 막을 게 없으니 조건도 진행하지 않습니다.
                    IdleHero(onPickApps = onManageLocks)
                    if (conditions.isNotEmpty()) {
                        HomeSectionHeader(
                            title = stringResource(R.string.home_section_conditions_preview),
                            trailing = {
                                SectionLink(
                                    text = stringResource(R.string.home_conditions_edit),
                                    onClick = { onTabSelected(NavTab.Settings) },
                                )
                            },
                        )
                        ConditionPreview(conditions = conditions, settings = settings)
                    }
                }

                conditions.isEmpty() -> {
                    Spacer(Modifier.height(24.dp))
                    SlPanel {
                        // 조건은 설정 탭에서 켭니다.
                        SlEmptyState(
                            title = stringResource(R.string.home_no_conditions_title),
                            description = stringResource(R.string.home_no_conditions_desc),
                            onClick = { onTabSelected(NavTab.Settings) },
                        )
                    }
                }

                else -> LockingContent(
                    status = status,
                    stat = stat,
                    settings = settings,
                    apps = apps,
                    conditions = conditions,
                    streak = streak,
                    focusing = focusing,
                    temporaryAllowUntil = temporaryAllowUntil,
                    weekly = weekly,
                    blockedToday = blockedToday,
                    temporaryAllowRemaining = temporaryAllowRemaining,
                    usageToday = usageToday,
                    detecting = warningTitle == null,
                    onPomodoroClick = onPomodoroClick,
                    onManageLocks = onManageLocks,
                    onOpenStats = { onTabSelected(NavTab.Stats) },
                )
            }
        }

        BottomNavBar(
            selected = selectedTab,
            onSelect = onTabSelected,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

/** 앱을 잠근 뒤의 홈 — 큰 숫자부터 오늘 막은 앱까지. */
@Composable
private fun LockingContent(
    status: HomeStatus,
    stat: DailyStat,
    settings: LockSettings,
    apps: List<InstalledApp>,
    conditions: List<UnlockCondition>,
    streak: Int,
    focusing: Boolean,
    temporaryAllowUntil: Long?,
    weekly: List<DailyStat>,
    blockedToday: Map<String, Int>,
    temporaryAllowRemaining: Int,
    usageToday: Map<String, Long>,
    detecting: Boolean,
    onPomodoroClick: () -> Unit,
    onManageLocks: () -> Unit,
    onOpenStats: () -> Unit,
) {
    val hero = primaryCondition(settings)

    // 1. 지금 — 등산로 위의 스텝이, 그 왼쪽에 "얼마나 더".
    Spacer(Modifier.height(8.dp))
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(TRAIL_HEIGHT),
    ) {
        TrailMap(
            progress = hero.progress(stat, settings),
            ticks = if (hero == UnlockCondition.Steps) stepTicks(settings.stepGoal) else emptyList(),
            mood = when (status) {
                HomeStatus.Focusing -> MascotMood.Focusing
                HomeStatus.Locked -> MascotMood.Walking
                else -> MascotMood.Resting
            },
            modifier = Modifier.fillMaxSize(),
        )
        Column(
            modifier = Modifier
                .fillMaxWidth(0.64f)
                .padding(top = 20.dp),
        ) {
            StatusLine(status = status, apps = apps)
            Spacer(Modifier.height(20.dp))
            BigHero(
                status = status,
                hero = hero,
                stat = stat,
                settings = settings,
                allowUntil = temporaryAllowUntil,
            )
        }
        // 왼쪽 아래 — 지금까지 / 목표. 길의 시작점 곁입니다.
        Text(
            text = buildAnnotatedString {
                withStyle(SlText.TrailProgress.toSpanStyle().copy(color = SlColor.TextPrimary)) {
                    append(hero.currentNumber(stat))
                }
                append(" / ")
                append(hero.goalText(settings))
            },
            style = SlText.LabelSm,
            color = SlColor.TextSecondary,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(bottom = 20.dp),
        )
    }

    // 집중 타이머가 맨 앞 조건이면 타이머로 가는 길을 길 바로 아래에 둡니다.
    if (hero == UnlockCondition.Pomodoro) {
        Spacer(Modifier.height(20.dp))
        PrimaryButton(
            text = stringResource(
                if (focusing) R.string.home_focus_resume else R.string.home_focus_open,
            ),
            onClick = onPomodoroClick,
        )
    }

    // 3. 나머지 조건 — 옅은 띠 한 줄씩.
    val rest = conditions.filter { it != hero }
    if (rest.isNotEmpty()) {
        Spacer(Modifier.height(24.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            rest.forEach { condition ->
                ConditionStrip(
                    condition = condition,
                    stat = stat,
                    settings = settings,
                    onClick = if (condition == UnlockCondition.Pomodoro) onPomodoroClick else null,
                )
            }
        }
    }

    // 4. 오늘 — 옆으로 넘겨 보는 숫자 칸. 맨 앞은 잠근 앱 사용 시간과 잠긴 시간.
    HomeSectionHeader(stringResource(R.string.home_section_today_title))
    val achievedDays = weekly.count { UnlockEvaluator.isUnlocked(settings, it) }
    TodayStrip(
        figures = buildList {
            add(minutesLabel(stat.blockedUsageMinutes) to stringResource(R.string.home_tile_usage))
            add(minutesLabel(stat.lockedMinutes) to stringResource(R.string.home_glance_locked))
            add(
                stringResource(R.string.home_times, blockedToday.values.sum()) to
                    stringResource(R.string.home_glance_blocked),
            )
            add(distanceText(stat.steps) to stringResource(R.string.home_today_distance))
            add(
                stringResource(R.string.home_times, temporaryAllowRemaining) to
                    stringResource(R.string.home_glance_allow_left, TemporaryAllow.MINUTES),
            )
            if (settings.pomodoroEnabled) {
                add(
                    stringResource(
                        R.string.home_glance_focus_value,
                        stat.pomodoroSessions,
                        settings.pomodoroGoal,
                    ) to stringResource(R.string.home_glance_focus),
                )
            }
        },
    )

    // 5. 이번 주 — 일곱 칸. 채운 날은 흑연, 오늘은 주황 테두리.
    if (weekly.isNotEmpty()) {
        HomeSectionHeader(
            title = stringResource(R.string.home_section_week_title),
            trailing = {
                SectionLink(
                    text = stringResource(R.string.home_week_achieved, achievedDays),
                    onClick = onOpenStats,
                )
            },
        )
        WeekSquares(days = weekly, settings = settings, hero = hero, onClick = onOpenStats)
    }

    // 6. 오늘 막은 앱
    HomeSectionHeader(
        title = stringResource(R.string.home_section_usage_title),
        trailing = {
            // 감지는 앱별 상태가 아니라 하나뿐인 감시 서비스의 상태입니다.
            if (detecting) DetectingStatus()
            SectionLink(
                text = stringResource(R.string.home_manage_apps),
                onClick = onManageLocks,
                chevron = false,
            )
        },
    )
    // 오래 쓴 앱이 위로, 같으면 많이 막은 앱이 위로. 같은 값끼리는 이름 순을 지킵니다.
    val sorted = apps.sortedWith(
        compareByDescending<InstalledApp> { usageToday[it.packageName] ?: 0L }
            .thenByDescending { blockedToday[it.packageName] ?: 0 },
    )
    val maxUsage = sorted.maxOfOrNull { usageToday[it.packageName] ?: 0L }?.coerceAtLeast(1L) ?: 1L
    sorted.forEachIndexed { index, app ->
        if (index > 0) Spacer(Modifier.height(8.dp))
        BlockedAppRow(
            app = app,
            usageMs = usageToday[app.packageName] ?: 0L,
            maxUsageMs = maxUsage,
            blockedCount = blockedToday[app.packageName] ?: 0,
        )
    }
    Spacer(Modifier.height(8.dp))
    // 쇼츠만 따로 재지 못한다는 걸 숨기지 않습니다 — 유튜브 시간은 앱 전체입니다.
    Text(
        text = stringResource(R.string.home_usage_note),
        style = SlText.Caption,
        color = SlColor.TextTertiary,
    )
}

/** 날짜와 이름 한 줄, 오른쪽에 연속 달성. 큰 숫자가 주인공이라 인사는 작게 둡니다. */
@Composable
private fun HomeHeader(userName: String?, stat: DailyStat, streak: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 32.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val date = stat.date.format(
            DateTimeFormatter.ofPattern(stringResource(R.string.home_date_pattern), Locale.KOREAN),
        )
        Text(
            text = if (userName != null) {
                stringResource(R.string.home_header_with_name, date, userName)
            } else {
                date
            },
            style = SlText.RowValue,
            color = SlColor.TextSecondary,
            modifier = Modifier.weight(1f),
        )
        // 하루치로는 자랑할 게 없어서 이틀 이상일 때만 보여 줍니다.
        if (streak >= 2) {
            Text(
                text = stringResource(R.string.home_streak, streak),
                style = SlText.Chip,
                color = SlColor.BrandDeep,
            )
        }
    }
}

/** 섹션 제목 줄. 섹션 사이는 카드 대신 이 여백(44)으로 나눕니다. */
@Composable
private fun HomeSectionHeader(
    title: String,
    trailing: (@Composable () -> Unit)? = null,
) {
    Spacer(Modifier.height(36.dp))
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = SlDimen.TouchTarget),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = SlText.SectionTitle,
            color = SlColor.TextPrimary,
            modifier = Modifier.weight(1f),
        )
        trailing?.invoke()
    }
    Spacer(Modifier.height(8.dp))
}

/** "5일 달성 ›" 같은 섹션 오른쪽 링크. 44dp 터치 높이를 지킵니다. */
@Composable
private fun SectionLink(text: String, onClick: () -> Unit, chevron: Boolean = true) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(SlDimen.RadiusSmall))
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = SlDimen.TouchTarget)
            .padding(start = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = text, style = SlText.LinkSm, color = SlColor.BrandInk)
        if (chevron) SlChevron(tint = SlColor.BrandInk, modifier = Modifier.padding(start = 2.dp))
    }
}

/**
 * 무엇이 잠겼는지 — 표지판 판 하나. 잠김은 **흑연 판에 흰 글자와 자물쇠**, 열림·허용·
 * 집중은 주황 판, 잠근 앱 없음은 회색 판입니다. 색 하나로 상태가 먼저 읽힙니다.
 */
@Composable
private fun StatusLine(status: HomeStatus, apps: List<InstalledApp>) {
    val (container, content) = when (status) {
        HomeStatus.Locked -> SlColor.TextPrimary to SlColor.Background
        HomeStatus.Idle -> SlColor.SurfaceAlt to SlColor.TextSecondary
        else -> SlColor.Brand to SlColor.OnBrand
    }
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(SlDimen.RadiusSmall))
            .background(container)
            .heightIn(min = 32.dp)
            .padding(horizontal = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (status == HomeStatus.Locked) {
            Icon(
                imageVector = SlIcons.PasswordLock,
                contentDescription = null,
                tint = content,
                modifier = Modifier.size(14.dp),
            )
        }
        Text(
            text = when (status) {
                HomeStatus.Locked -> when {
                    apps.size == 1 -> stringResource(R.string.home_status_locked_one, apps[0].label)
                    apps.isNotEmpty() -> stringResource(
                        R.string.home_status_locked_many,
                        apps[0].label,
                        apps.size - 1,
                    )
                    else -> stringResource(R.string.home_pill_locked)
                }
                HomeStatus.Unlocked -> stringResource(R.string.home_pill_unlocked)
                HomeStatus.Allowed -> stringResource(R.string.home_pill_allowed)
                HomeStatus.Focusing -> stringResource(R.string.home_pill_focusing)
                HomeStatus.Idle -> stringResource(R.string.home_pill_idle)
            },
            style = SlText.Chip,
            color = content,
        )
    }
}

/**
 * 홈의 주인공 — 표지판 숫자 하나와 그 뜻을 푸는 한 줄.
 *
 * 숫자는 도로 표지판에서 온 좁은 숫자체(88sp)로, 단위("보", "번", "오후")는 본문
 * 글꼴로 작게 붙입니다. 이정표의 "2.7 km" 처럼 숫자가 먼저, 단위는 곁에.
 * 숫자가 없는 상태(열림·집중·수면)는 짧은 말을 굵게 씁니다.
 */
@Composable
private fun BigHero(
    status: HomeStatus,
    hero: UnlockCondition,
    stat: DailyStat,
    settings: LockSettings,
    allowUntil: Long?,
) {
    var number: String? = null
    var unit: String? = null
    // "오후 3:05" 처럼 단위가 숫자 앞에 오는 경우.
    var unitFirst = false
    var word: String? = null
    val line: String
    var sub: String? = null
    when (status) {
        HomeStatus.Locked -> when {
            // 전부 만족 모드에서 맨 앞 조건은 채웠지만 다른 조건이 남은 경우.
            hero.isAchieved(stat, settings) -> {
                word = stringResource(R.string.home_big_almost)
                line = stringResource(R.string.home_line_rest)
            }
            hero == UnlockCondition.Steps -> {
                val remaining = (settings.stepGoal - stat.steps).coerceAtLeast(0)
                number = remaining.formatThousands()
                unit = stringResource(R.string.home_unit_steps)
                line = stringResource(R.string.home_line_steps)
                // 보통 걸음(분당 약 100보)으로 몇 분이면 되는지. 너무 길면 나눠 걸으라고.
                val minutes = ceil(remaining / STEPS_PER_MINUTE).toInt().coerceAtLeast(1)
                sub = if (minutes <= 90) {
                    stringResource(R.string.home_sub_steps_minutes, minutes)
                } else {
                    stringResource(R.string.home_sub_steps_long)
                }
            }
            // 지금 당장 채울 수 없는 조건이라 숫자로 재촉하지 않습니다.
            hero == UnlockCondition.Sleep -> {
                word = stringResource(R.string.home_big_sleep)
                line = stringResource(R.string.home_line_sleep)
            }
            else -> {
                number = (settings.pomodoroGoal - stat.pomodoroSessions).coerceAtLeast(1).toString()
                unit = stringResource(R.string.home_unit_times)
                line = stringResource(R.string.home_line_pomodoro)
                sub = stringResource(R.string.home_sub_pomodoro, Pomodoro.SESSION_MINUTES)
            }
        }
        HomeStatus.Unlocked -> {
            word = stringResource(R.string.home_big_unlocked)
            line = stringResource(R.string.home_line_unlocked)
        }
        HomeStatus.Allowed -> {
            val time = Instant.ofEpochMilli(allowUntil ?: 0L).atZone(ZoneId.systemDefault())
            number = time.format(DateTimeFormatter.ofPattern("h:mm", Locale.KOREAN))
            unit = time.format(DateTimeFormatter.ofPattern("a", Locale.KOREAN))
            unitFirst = true
            line = stringResource(R.string.home_line_allowed)
        }
        HomeStatus.Focusing -> {
            word = stringResource(R.string.home_big_focusing)
            line = stringResource(R.string.home_line_focusing)
        }
        HomeStatus.Idle -> {
            line = stringResource(R.string.home_hero_idle)
        }
    }
    Column(modifier = Modifier.semantics(mergeDescendants = true) {}) {
        if (number != null) {
            Text(
                text = buildAnnotatedString {
                    if (unit != null && unitFirst) {
                        withStyle(SlText.HomeUnit.toSpanStyle()) { append("$unit ") }
                    }
                    append(number)
                    if (unit != null && !unitFirst) {
                        withStyle(SlText.HomeUnit.toSpanStyle()) { append(" $unit") }
                    }
                },
                style = SlText.HomeNumeral,
                color = SlColor.TextPrimary,
            )
        } else if (word != null) {
            Text(text = word, style = SlText.HomeBig, color = SlColor.TextPrimary)
        }
        Spacer(Modifier.height(8.dp))
        Text(text = line, style = SlText.HomeLine, color = SlColor.TextPrimary)
        if (sub != null) {
            Spacer(Modifier.height(8.dp))
            Text(text = sub, style = SlText.Body, color = SlColor.TextSecondary)
        }
    }
}

/**
 * 나머지 조건 한 줄. 옅은 면(SurfaceAlt) 띠 — 홈에서 면을 쓰는 유일한 곳이라,
 * 카드처럼 테두리를 두르지 않고 색만 살짝 깔아 "곁가지"로 읽히게 합니다.
 */
@Composable
private fun ConditionStrip(
    condition: UnlockCondition,
    stat: DailyStat,
    settings: LockSettings,
    onClick: (() -> Unit)?,
) {
    val achieved = condition.isAchieved(stat, settings)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(SlDimen.RadiusCta))
            .background(SlColor.SurfaceAlt)
            .then(
                if (onClick != null) {
                    Modifier.clickable(role = Role.Button, onClick = onClick)
                } else {
                    Modifier
                },
            )
            .heightIn(min = 52.dp)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = condition.icon(),
            contentDescription = null,
            tint = if (achieved) SlColor.BrandDeep else SlColor.TextSecondary,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = if (achieved) {
                stringResource(R.string.home_strip_done, condition.doneText(settings))
            } else {
                stringResource(condition.titleRes)
            },
            style = SlText.RowTitle,
            color = SlColor.TextPrimary,
            modifier = Modifier.weight(1f),
        )
        if (achieved) {
            Icon(
                imageVector = SlIcons.CheckBold,
                contentDescription = null,
                tint = SlColor.Brand,
                modifier = Modifier.size(18.dp),
            )
        } else {
            Text(
                text = condition.valueText(stat, settings),
                style = SlText.RowValue,
                color = SlColor.TextSecondary,
            )
            if (onClick != null) SlChevron()
        }
    }
}

/**
 * 잠근 앱 한 줄 — 스크린 타임처럼 **줄 바닥이 쓴 시간만큼 차오릅니다**. 오늘 가장 오래 쓴
 * 앱이 줄 끝까지 차고, 나머지는 그에 비례합니다. 오른쪽 큰 숫자가 쓴 시간, 이름 아래가
 * 막은 횟수입니다.
 */
@Composable
private fun BlockedAppRow(app: InstalledApp, usageMs: Long, maxUsageMs: Long, blockedCount: Int) {
    val usageMinutes = (usageMs / 60_000L).toInt()
    val fill = SlColor.TextPrimary.copy(alpha = 0.08f)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(68.dp)
            .clip(RoundedCornerShape(SlDimen.RadiusCard))
            .background(SlColor.SurfaceAlt)
            .semantics(mergeDescendants = true) {},
    ) {
        if (usageMs > 0) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth((usageMs.toFloat() / maxUsageMs).coerceIn(0.04f, 1f))
                    .background(fill),
            )
        }
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // 기기에서 읽은 실제 아이콘. 첫 글자 뱃지로는 "라이트" 같은 변종을 구분할 수 없습니다.
            AppIcon(packageName = app.packageName, label = app.label, size = 40.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = app.label,
                    style = SlText.RowTitle,
                    color = SlColor.TextPrimary,
                    maxLines = 1,
                )
                Text(
                    text = if (blockedCount > 0) {
                        stringResource(R.string.home_app_blocked_times, blockedCount)
                    } else {
                        stringResource(R.string.home_app_blocked_none_today)
                    },
                    style = SlText.LabelSm,
                    color = SlColor.TextSecondary,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
            Text(
                text = numeralText(minutesLabel(usageMinutes), unitSize = 14.sp),
                style = SlText.RowNumeral,
                color = if (usageMinutes > 0) SlColor.TextPrimary else SlColor.TextTertiary,
            )
        }
    }
}

/**
 * 오늘의 숫자 칸 — 옆으로 넘겨 봅니다. 화면 끝까지 이어 그려서 다음 칸이 살짝
 * 보이게 하고(넘길 수 있다는 신호), 칸마다 라벨 위 · 숫자 아래로 같은 자리를 지킵니다.
 */
@Composable
private fun TodayStrip(figures: List<Pair<String, String>>) {
    Row(
        modifier = Modifier
            .bleed(SlDimen.ScreenPadding)
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = SlDimen.ScreenPadding),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        figures.forEach { (value, label) ->
            Column(
                modifier = Modifier
                    .width(148.dp)
                    .height(104.dp)
                    .clip(RoundedCornerShape(SlDimen.RadiusCard))
                    .background(SlColor.Surface)
                    .border(1.dp, SlColor.Border, RoundedCornerShape(SlDimen.RadiusCard))
                    .padding(horizontal = 16.dp, vertical = 14.dp)
                    .semantics(mergeDescendants = true) {},
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(text = label, style = SlText.LabelSm, color = SlColor.TextSecondary)
                Text(
                    text = numeralText(value, unitSize = 15.sp),
                    style = SlText.GlanceValue,
                    color = SlColor.TextPrimary,
                    maxLines = 1,
                )
            }
        }
    }
}

/**
 * 이번 주 일곱 칸. 채운 날은 흑연, 못 채운 날은 흐린 회색, 오늘은 주황 테두리
 * (오늘을 채웠으면 주황으로 칠함). 누르면 통계로 갑니다.
 */
@Composable
private fun WeekSquares(
    days: List<DailyStat>,
    settings: LockSettings,
    hero: UnlockCondition,
    onClick: () -> Unit,
) {
    val todayLabel = stringResource(R.string.home_week_today)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(SlDimen.RadiusCard))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        days.forEachIndexed { index, day ->
            val isToday = index == days.lastIndex
            val done = UnlockEvaluator.isUnlocked(settings, day)
            val dayName = day.date.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.KOREAN)
            val description = if (done) {
                stringResource(R.string.home_week_day_done, dayName)
            } else {
                stringResource(
                    R.string.home_week_day_progress,
                    dayName,
                    (hero.progress(day, settings) * 100).roundToInt(),
                )
            }
            val shape = RoundedCornerShape(SlDimen.RadiusSmall)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .semantics(mergeDescendants = true) { contentDescription = description },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .clip(shape)
                        .background(
                            when {
                                isToday && done -> SlColor.Brand
                                done -> SlColor.TextPrimary
                                isToday -> SlColor.Surface
                                else -> SlColor.TrackOff
                            },
                        )
                        .then(
                            if (isToday && !done) Modifier.border(2.dp, SlColor.Brand, shape) else Modifier,
                        ),
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = if (isToday) {
                        todayLabel
                    } else {
                        day.date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.KOREAN)
                    },
                    style = if (isToday) SlText.Chip else SlText.LabelSm,
                    color = if (isToday) SlColor.BrandInk else SlColor.TextSecondary,
                )
            }
        }
    }
}

/** 좌우 여백을 무시하고 화면 끝까지 그립니다(옆으로 넘기는 줄). */
private fun Modifier.bleed(horizontal: Dp): Modifier = layout { measurable, constraints ->
    val extra = horizontal.roundToPx() * 2
    val placeable = measurable.measure(
        constraints.copy(
            minWidth = (constraints.minWidth + extra).coerceAtLeast(0),
            maxWidth = constraints.maxWidth + extra,
        ),
    )
    layout(placeable.width - extra, placeable.height) {
        placeable.place(-horizontal.roundToPx(), 0)
    }
}

/**
 * 잠근 앱이 없을 때의 첫 구역. 진행 트랙 대신 스텝이가 할 일을 알려 주고,
 * 바로 고르러 가는 버튼 하나만 둡니다.
 */
@Composable
private fun IdleHero(onPickApps: () -> Unit) {
    Spacer(Modifier.height(32.dp))
    StatusLine(status = HomeStatus.Idle, apps = emptyList())
    Spacer(Modifier.height(12.dp))
    Text(
        text = stringResource(R.string.home_hero_idle),
        style = SlText.HomeLine,
        color = SlColor.TextPrimary,
    )
    Spacer(Modifier.height(16.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        StepLockMascot(
            modifier = Modifier.size(width = 48.dp, height = 59.dp),
            mood = MascotMood.Resting,
        )
        Spacer(Modifier.width(8.dp))
        StepiSays(
            text = stringResource(R.string.home_stepi_idle),
            tail = BubbleTail.Start,
            textAlign = TextAlign.Start,
            modifier = Modifier.weight(1f, fill = false),
        )
    }
    Spacer(Modifier.height(24.dp))
    PrimaryButton(text = stringResource(R.string.home_pick_apps), onClick = onPickApps)
}

/**
 * 앱을 잠그면 채워야 할 조건 — 목표만 보여 주고 진행률은 그리지 않습니다.
 * 잠그기 전부터 링이 차오르면 "벌써 진행 중"으로 읽힙니다.
 */
@Composable
private fun ConditionPreview(conditions: List<UnlockCondition>, settings: LockSettings) {
    Column {
        conditions.forEachIndexed { index, condition ->
            if (index > 0) SlDivider()
            ConditionRow(
                title = stringResource(condition.titleRes),
                value = stringResource(R.string.home_condition_goal, condition.goalText(settings)),
                leading = {
                    IconTile(
                        icon = condition.icon(),
                        tint = SlColor.TextSecondary,
                        background = SlColor.SurfaceAlt,
                        size = 40.dp,
                        shape = CircleShape,
                        iconSize = 20.dp,
                    )
                },
            )
        }
    }
}

/**
 * 권한이 꺼지면 잠금은 아무것도 못 하는데 화면은 평소와 같아 보입니다.
 * 그 상태를 눈에 띄게 알리고 바로 고치러 갈 수 있게 합니다.
 */
@Composable
private fun PermissionWarning(title: String, description: String, onClick: () -> Unit) {
    SlPanel(
        borderColor = SlColor.Error,
        contentPadding = PaddingValues(SlDimen.PanelPadding),
    ) {
        SlDetailRow(
            title = title,
            description = description,
            modifier = Modifier.clickable(role = Role.Button, onClick = onClick),
            titleColor = SlColor.Error,
            trailing = { SlChevron() },
        )
    }
}

/** 경고(진홍 테두리)보다 한 단계 조용한 안내 — 테두리 없이 옅은 면 한 장. */
@Composable
private fun HomeHint(title: String, description: String, onClick: () -> Unit) {
    SlPanel(
        containerColor = SlColor.SurfaceAlt,
        borderColor = SlColor.SurfaceAlt,
        contentPadding = PaddingValues(SlDimen.PanelPadding),
        modifier = Modifier.clickable(role = Role.Button, onClick = onClick),
    ) {
        SlDetailRow(
            title = title,
            description = description,
            trailing = { SlChevron() },
        )
    }
}

@Composable
private fun DetectingStatus() {
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(SlColor.Brand),
        )
        Text(
            text = stringResource(R.string.home_app_detecting),
            style = SlText.LabelSm,
            color = SlColor.TextSecondary,
        )
    }
}

private fun UnlockCondition.icon(): ImageVector = when (this) {
    UnlockCondition.Steps -> SlIcons.Steps
    UnlockCondition.Sleep -> SlIcons.Moon
    UnlockCondition.Pomodoro -> SlIcons.Timer
}

@Composable
private fun UnlockCondition.valueText(stat: DailyStat, settings: LockSettings): String = when (this) {
    UnlockCondition.Steps -> stringResource(
        R.string.home_steps_value,
        stat.steps.formatThousands(),
        settings.stepGoal.formatThousands(),
    )
    UnlockCondition.Sleep -> stringResource(
        R.string.home_sleep_value,
        durationLabel(stat.sleepMinutes),
        sleepGoalLabel(settings.sleepGoalHours),
    )
    UnlockCondition.Pomodoro -> stringResource(
        R.string.home_pomodoro_value,
        stat.pomodoroSessions,
        settings.pomodoroGoal,
    )
}

/** "수면 7시간 채웠어요"의 앞부분. */
@Composable
private fun UnlockCondition.doneText(settings: LockSettings): String = when (this) {
    UnlockCondition.Steps -> stringResource(
        R.string.home_strip_steps,
        settings.stepGoal.formatThousands(),
    )
    UnlockCondition.Sleep -> stringResource(
        R.string.home_strip_sleep,
        sleepGoalLabel(settings.sleepGoalHours),
    )
    UnlockCondition.Pomodoro -> stringResource(R.string.home_strip_pomodoro, settings.pomodoroGoal)
}

@Composable
private fun UnlockCondition.currentText(stat: DailyStat, settings: LockSettings): String =
    when (this) {
        UnlockCondition.Steps -> stringResource(R.string.home_track_walked, stat.steps.formatThousands())
        UnlockCondition.Sleep -> durationLabel(stat.sleepMinutes)
        UnlockCondition.Pomodoro -> stringResource(R.string.unit_sessions, stat.pomodoroSessions)
    }

/** 길 아래 "5,240 / 8,000보" 의 앞 숫자. */
private fun UnlockCondition.currentNumber(stat: DailyStat): String = when (this) {
    UnlockCondition.Steps -> stat.steps.formatThousands()
    UnlockCondition.Sleep -> "%.1f".format(Locale.KOREA, stat.sleepMinutes / 60f)
    UnlockCondition.Pomodoro -> stat.pomodoroSessions.toString()
}

@Composable
private fun UnlockCondition.goalText(settings: LockSettings): String = when (this) {
    UnlockCondition.Steps -> stringResource(R.string.unit_steps, settings.stepGoal.formatThousands())
    UnlockCondition.Sleep -> sleepGoalLabel(settings.sleepGoalHours)
    UnlockCondition.Pomodoro -> stringResource(R.string.unit_sessions, settings.pomodoroGoal)
}

/** 걸음 목표를 4등분한 이정표 — 8,000보면 2k · 4k · 6k. */
private fun stepTicks(goal: Int): List<String> = (1..3).map { i ->
    val value = goal * i / 4f / 1000f
    if (value % 1f == 0f) "${value.toInt()}k" else "%.1fk".format(Locale.US, value)
}

/** 걸음 폭으로 어림한 거리. "약"은 붙이지 않고 소수 한 자리로만 — 칸이 좁습니다. */
@Composable
private fun distanceText(steps: Int): String =
    stringResource(R.string.home_today_km, "%.1f".format(Locale.KOREA, steps * STRIDE_METERS / 1000f))

/**
 * 걸음 하나의 폭(m). 성인 보통 걸음 0.65~0.78m 의 가운데쯤입니다.
 */
private const val STRIDE_METERS = 0.7f

/** 보통 빠르기로 걸을 때 1분 걸음 수. "약 25분이면 충분해요"를 어림하는 데만 씁니다. */
private const val STEPS_PER_MINUTE = 100.0


/** 등산로 구역 높이. 큰 숫자 · 두 줄 설명 · 길의 굽이가 모두 들어가는 높이입니다. */
private val TRAIL_HEIGHT = 460.dp

/**
 * 홈 맨 위 한 줄이 말하는 상태. 감시 서비스의 판단 순서와 같습니다.
 * [Idle] 은 잠근 앱이 없어 아무것도 막지 않는 상태입니다.
 */
private enum class HomeStatus { Allowed, Focusing, Unlocked, Locked, Idle }

/**
 * 임시 허용이 **지금** 유효한지. 끝나는 순간 스스로 false 로 바뀝니다 —
 * 화면 상태는 설정이나 걸음이 바뀔 때만 새로 오므로, 가만히 앉아 있으면
 * 허용이 끝나도 "열려 있어요"가 남습니다.
 */
@Composable
private fun rememberAllowActive(until: Long?): Boolean {
    val active by produceState(
        initialValue = until != null && System.currentTimeMillis() < until,
        until,
    ) {
        if (until == null) return@produceState
        val left = until - System.currentTimeMillis()
        if (left > 0) {
            value = true
            delay(left)
        }
        value = false
    }
    return active
}

@Preview(widthDp = 412, heightDp = 892)
@Composable
private fun HomeScreenPreview() {
    StepLockTheme {
        HomeScreen(
            userName = SampleData.settings.displayName,
            stat = SampleData.today,
            settings = SampleData.settings,
            apps = SampleData.apps,
            selectedTab = NavTab.Home,
            onTabSelected = {},
            onManageLocks = {},
            onPomodoroClick = {},
            streak = 5,
            warningTitle = null,
            warningDescription = null,
            onWarningClick = {},
            weekly = SampleData.weekly,
            blockedToday = SampleData.blockedToday,
            usageToday = SampleData.usageToday,
        )
    }
}

/** 고장은 아니지만 해 두면 좋은 일 — 삼성 헬스 걸음 연결 안내. */
@Preview(widthDp = 412, heightDp = 892, name = "Hint")
@Composable
private fun HomeScreenHintPreview() {
    StepLockTheme {
        HomeScreen(
            userName = SampleData.settings.displayName,
            stat = SampleData.today.copy(steps = 0),
            settings = SampleData.settings,
            apps = SampleData.apps,
            selectedTab = NavTab.Home,
            onTabSelected = {},
            onManageLocks = {},
            onPomodoroClick = {},
            streak = 5,
            warningTitle = null,
            warningDescription = null,
            onWarningClick = {},
            hintTitle = stringResource(R.string.home_hint_health_title),
            hintDescription = stringResource(R.string.home_hint_health_desc),
            weekly = SampleData.weekly,
            blockedToday = SampleData.blockedToday,
            usageToday = SampleData.usageToday,
        )
    }
}

/** 다크 모드 — 같은 데이터로 색만 바뀌는지 봅니다. */
@Preview(widthDp = 412, heightDp = 892, name = "Dark")
@Composable
private fun HomeScreenPreviewDark() {
    StepLockTheme(darkTheme = true) {
        HomeScreen(
            userName = SampleData.settings.displayName,
            stat = SampleData.today,
            settings = SampleData.settings,
            apps = SampleData.apps,
            selectedTab = NavTab.Home,
            onTabSelected = {},
            onManageLocks = {},
            onPomodoroClick = {},
            streak = 5,
            warningTitle = null,
            warningDescription = null,
            onWarningClick = {},
            weekly = SampleData.weekly,
            blockedToday = SampleData.blockedToday,
            usageToday = SampleData.usageToday,
        )
    }
}

/** 잠근 앱이 없는 첫 상태 — 조건이 진행되지 않고 고르러 가는 길만 보입니다. */
@Preview(widthDp = 412, heightDp = 892, name = "No apps")
@Composable
private fun HomeScreenNoAppsPreview() {
    StepLockTheme {
        HomeScreen(
            userName = null,
            stat = SampleData.today,
            settings = SampleData.settings.copy(blockedAppIds = emptySet()),
            apps = emptyList(),
            selectedTab = NavTab.Home,
            onTabSelected = {},
            onManageLocks = {},
            onPomodoroClick = {},
            streak = 0,
            warningTitle = null,
            warningDescription = null,
            onWarningClick = {},
        )
    }
}
