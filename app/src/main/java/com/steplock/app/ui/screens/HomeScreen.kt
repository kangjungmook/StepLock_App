package com.steplock.app.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip

import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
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
import com.steplock.app.ui.components.EmojiTile
import com.steplock.app.ui.components.MascotMood
import com.steplock.app.ui.components.NavTab
import com.steplock.app.ui.components.PrimaryButton
import com.steplock.app.ui.components.SlChevron
import com.steplock.app.ui.components.SlDetailRow
import com.steplock.app.ui.components.SlEmptyState
import com.steplock.app.ui.components.SlPanel
import com.steplock.app.ui.components.SlProgressBar
import com.steplock.app.ui.components.SlSection
import com.steplock.app.ui.components.StepLockMascot
import com.steplock.app.ui.components.Wordmark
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
import com.steplock.app.ui.util.primaryCondition
import com.steplock.app.ui.util.progress
import com.steplock.app.ui.util.sleepGoalLabel
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.roundToInt

/**
 * 홈. 회색 바탕 위에 흰 묶음 세 개를 쌓습니다.
 *
 * 1. 지금: 무엇이 잠겼는지 칩 한 개, "**2,760걸음**만 더 걸으면 잠금이 풀려요" 한 문장,
 *    굵은 진행 막대. 오른쪽 위에서 스텝이가 걷습니다.
 * 2. 오늘 채울 조건: 조건마다 한 줄(이모지 칸 · 이름 · 진행 · 오른쪽 결과).
 * 3. 오늘 잠근 앱: 앱마다 한 줄(아이콘 · 막은 횟수 · 쓴 시간).
 *
 * 묶음 안에 묶음을 넣지 않고, 묶음 사이는 바탕 회색 12dp 로만 띄웁니다.
 * 주황은 "얼마나 더"와 누를 곳에만 씁니다.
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
    /** 오늘까지 7일. 마지막 항목이 오늘입니다. 주간 그림은 기록 탭이 맡습니다. */
    @Suppress("UNUSED_PARAMETER") weekly: List<DailyStat> = emptyList(),
    /** 오늘 잠금 화면으로 막은 횟수 — 패키지 이름별. */
    blockedToday: Map<String, Int> = emptyMap(),
    /** 오늘 더 쓸 수 있는 임시 허용 횟수. */
    @Suppress("UNUSED_PARAMETER") temporaryAllowRemaining: Int = TemporaryAllow.DAILY_LIMIT,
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

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(SlColor.Background),
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = SlDimen.ScreenPadding)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            HomeTopBar(userName = userName, streak = streak)

            if (warningTitle != null && warningDescription != null) {
                PermissionWarning(
                    title = warningTitle,
                    description = warningDescription,
                    onClick = onWarningClick,
                )
            } else if (hintTitle != null && hintDescription != null) {
                HomeHint(title = hintTitle, description = hintDescription, onClick = onHintClick)
            }

            when {
                status == HomeStatus.Idle -> {
                    // 잠근 앱이 없으면 막을 게 없으니 조건도 진행하지 않습니다.
                    IdleHero(onPickApps = onManageLocks)
                    if (conditions.isNotEmpty()) {
                        SlSection(
                            title = stringResource(R.string.home_section_conditions_preview),
                            trailing = {
                                SectionLink(
                                    text = stringResource(R.string.home_conditions_edit),
                                    onClick = { onTabSelected(NavTab.Settings) },
                                )
                            },
                        ) {
                            conditions.forEach { condition ->
                                ConditionPreviewRow(condition = condition, settings = settings)
                            }
                        }
                    }
                }

                conditions.isEmpty() -> {
                    SlPanel(contentPadding = PaddingValues(SlDimen.PanelPadding)) {
                        // 조건은 설정 탭에서 켭니다.
                        SlEmptyState(
                            title = stringResource(R.string.home_no_conditions_title),
                            description = stringResource(R.string.home_no_conditions_desc),
                            onClick = { onTabSelected(NavTab.Settings) },
                        )
                    }
                }

                else -> {
                    val hero = primaryCondition(settings)
                    HeroSection(
                        status = status,
                        hero = hero,
                        stat = stat,
                        settings = settings,
                        apps = apps,
                        allowUntil = temporaryAllowUntil,
                        focusing = focusing,
                        onPomodoroClick = onPomodoroClick,
                    )
                    SlSection(title = stringResource(R.string.home_section_conditions)) {
                        conditions.forEach { condition ->
                            ConditionRow(
                                condition = condition,
                                stat = stat,
                                settings = settings,
                                onClick = if (condition == UnlockCondition.Pomodoro) onPomodoroClick else null,
                            )
                        }
                    }
                    LockedAppsSection(
                        apps = apps,
                        blockedToday = blockedToday,
                        usageToday = usageToday,
                        detecting = warningTitle == null,
                        onManageLocks = onManageLocks,
                    )
                    // 쇼츠만 따로 재지 못한다는 걸 숨기지 않습니다 — 유튜브 시간은 앱 전체입니다.
                    Text(
                        text = stringResource(R.string.home_usage_note),
                        style = SlText.Caption,
                        color = SlColor.TextTertiary,
                        modifier = Modifier.padding(horizontal = 8.dp),
                    )
                }
            }
        }

        BottomNavBar(selected = selectedTab, onSelect = onTabSelected)
    }
}

/** 맨 위 한 줄 — 왼쪽 워드마크, 오른쪽 연속 달성 알약. */
@Composable
private fun HomeTopBar(userName: String?, streak: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Wordmark(text = "Steplock", modifier = Modifier.weight(1f))
        // 하루치로는 자랑할 게 없어서 이틀 이상일 때만 보여 줍니다.
        if (streak >= 2) {
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(SlColor.Surface)
                    .heightIn(min = 32.dp)
                    .padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(text = "🔥", style = SlText.Chip)
                Text(
                    text = stringResource(R.string.home_streak, streak),
                    style = SlText.Chip,
                    color = SlColor.TextPrimary,
                )
            }
        } else if (userName != null) {
            Text(
                text = stringResource(R.string.home_hello, userName),
                style = SlText.Chip,
                color = SlColor.TextSecondary,
            )
        }
    }
}

/**
 * 첫 묶음 — 상태 칩, 주인공 문장, 막대. 스텝이는 오른쪽 위에서 상태에 맞는 몸짓을 합니다.
 */
@Composable
private fun HeroSection(
    status: HomeStatus,
    hero: UnlockCondition,
    stat: DailyStat,
    settings: LockSettings,
    apps: List<InstalledApp>,
    allowUntil: Long?,
    focusing: Boolean,
    onPomodoroClick: () -> Unit,
) {
    val emphasis = SpanStyle(color = SlColor.BrandInk)
    var sub: String? = null
    val headline: AnnotatedString = when (status) {
        HomeStatus.Locked -> when {
            // 전부 만족 모드에서 맨 앞 조건은 채웠지만 다른 조건이 남은 경우.
            hero.isAchieved(stat, settings) -> emphasized(
                stringResource(R.string.home_h_almost),
                stringResource(R.string.home_big_almost),
                emphasis,
            )
            hero == UnlockCondition.Steps -> {
                val remaining = (settings.stepGoal - stat.steps).coerceAtLeast(0)
                // 보통 걸음(분당 약 100걸음)으로 몇 분이면 되는지. 너무 길면 나눠 걸으라고.
                val minutes = ceil(remaining / STEPS_PER_MINUTE).toInt().coerceAtLeast(1)
                sub = if (minutes <= 90) {
                    stringResource(R.string.home_sub_steps_minutes, minutes)
                } else {
                    stringResource(R.string.home_sub_steps_long)
                }
                emphasized(
                    stringResource(R.string.home_h_steps),
                    stringResource(R.string.unit_steps, remaining.formatThousands()),
                    emphasis,
                )
            }
            // 지금 당장 채울 수 없는 조건이라 숫자로 재촉하지 않습니다.
            hero == UnlockCondition.Sleep -> emphasized(
                stringResource(R.string.home_h_sleep),
                stringResource(R.string.home_big_sleep),
                emphasis,
            )
            else -> {
                sub = stringResource(R.string.home_sub_pomodoro, Pomodoro.SESSION_MINUTES)
                emphasized(
                    stringResource(R.string.home_h_pomodoro),
                    stringResource(
                        R.string.home_times,
                        (settings.pomodoroGoal - stat.pomodoroSessions).coerceAtLeast(1),
                    ),
                    emphasis,
                )
            }
        }
        HomeStatus.Unlocked -> emphasized(
            stringResource(R.string.home_h_unlocked),
            stringResource(R.string.home_h_unlocked_em),
            emphasis,
        )
        HomeStatus.Allowed -> {
            val time = Instant.ofEpochMilli(allowUntil ?: 0L).atZone(ZoneId.systemDefault())
            emphasized(
                stringResource(R.string.home_h_allowed),
                time.format(DateTimeFormatter.ofPattern("a h:mm", Locale.KOREAN)),
                emphasis,
            )
        }
        HomeStatus.Focusing -> emphasized(
            stringResource(R.string.home_h_focusing),
            stringResource(R.string.home_h_focusing_em),
            emphasis,
        )
        HomeStatus.Idle -> AnnotatedString(stringResource(R.string.home_hero_idle))
    }

    SlPanel(contentPadding = PaddingValues(SlDimen.PanelPadding)) {
        Box(modifier = Modifier.fillMaxWidth()) {
            StepLockMascot(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(width = 64.dp, height = 79.dp),
                mood = when (status) {
                    HomeStatus.Locked -> MascotMood.Walking
                    HomeStatus.Unlocked -> MascotMood.Happy
                    HomeStatus.Focusing -> MascotMood.Focusing
                    else -> MascotMood.Resting
                },
            )
            Column(modifier = Modifier.semantics(mergeDescendants = true) {}) {
                StatusChip(status = status, apps = apps)
                Spacer(Modifier.height(16.dp))
                Text(text = headline, style = SlText.HeroHeadline, color = SlColor.TextPrimary)
                if (sub != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(text = sub, style = SlText.Body, color = SlColor.TextSecondary)
                }
            }
        }

        // 막대는 "얼마나 왔나"가 뜻이 있을 때만 — 잠김과 열림.
        if (status == HomeStatus.Locked || status == HomeStatus.Unlocked) {
            Spacer(Modifier.height(24.dp))
            SlProgressBar(progress = hero.progress(stat, settings))
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics(mergeDescendants = true) {},
            ) {
                Text(
                    text = hero.currentText(stat),
                    style = SlText.LabelSm,
                    color = SlColor.TextPrimary,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = stringResource(R.string.home_goal_value, hero.goalText(settings)),
                    style = SlText.Caption,
                    color = SlColor.TextSecondary,
                )
            }
        }

        // 집중 타이머가 맨 앞 조건이면 타이머로 가는 길을 문장 바로 아래에 둡니다.
        if (hero == UnlockCondition.Pomodoro && status == HomeStatus.Locked || status == HomeStatus.Focusing) {
            Spacer(Modifier.height(20.dp))
            PrimaryButton(
                text = stringResource(
                    if (focusing) R.string.home_focus_resume else R.string.home_focus_open,
                ),
                onClick = onPomodoroClick,
            )
        }
    }
}

/** 무엇이 잠겼는지 — 옅은 색 칩 하나. 잠김은 주황, 열림은 초록, 나머지는 회색. */
@Composable
private fun StatusChip(status: HomeStatus, apps: List<InstalledApp>) {
    val (container, content) = when (status) {
        HomeStatus.Locked -> SlColor.BrandTint to SlColor.BrandInk
        HomeStatus.Unlocked -> SlColor.SuccessTint to SlColor.Success
        else -> SlColor.SurfaceAlt to SlColor.TextSecondary
    }
    val emoji = when (status) {
        HomeStatus.Locked -> "🔒"
        HomeStatus.Unlocked -> "🔓"
        HomeStatus.Allowed -> "⏳"
        HomeStatus.Focusing -> "🎧"
        HomeStatus.Idle -> "💤"
    }
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(SlDimen.RadiusSmall))
            .background(container)
            .heightIn(min = 32.dp)
            .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = emoji, style = SlText.Chip)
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
 * 조건 한 줄 — 이모지 칸, 이름과 진행, 오른쪽 결과. 채운 조건은 초록 "채웠어요",
 * 걸음은 퍼센트, 집중은 "시작하기 ›"(줄 전체가 버튼)입니다.
 */
@Composable
private fun ConditionRow(
    condition: UnlockCondition,
    stat: DailyStat,
    settings: LockSettings,
    onClick: (() -> Unit)?,
) {
    val achieved = condition.isAchieved(stat, settings)
    ListRow(
        leading = { EmojiTile(emoji = condition.emoji()) },
        title = condition.rowTitle(settings),
        subtitle = condition.rowSubtitle(stat, settings),
        onClick = onClick,
    ) {
        when {
            achieved -> Text(
                text = stringResource(R.string.home_row_done),
                style = SlText.RowTitle,
                color = SlColor.Success,
            )
            onClick != null -> Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.home_row_start),
                    style = SlText.RowTitle,
                    color = SlColor.BrandInk,
                )
                SlChevron(tint = SlColor.BrandInk)
            }
            else -> Text(
                text = stringResource(
                    R.string.home_row_percent,
                    (condition.progress(stat, settings) * 100).roundToInt(),
                ),
                style = SlText.RowNumeral,
                color = SlColor.BrandInk,
            )
        }
    }
}

/** 잠그기 전 미리 보는 조건 — 목표만 적고 진행은 그리지 않습니다. */
@Composable
private fun ConditionPreviewRow(condition: UnlockCondition, settings: LockSettings) {
    ListRow(
        leading = { EmojiTile(emoji = condition.emoji()) },
        title = condition.rowTitle(settings),
        subtitle = stringResource(R.string.home_condition_goal, condition.goalText(settings)),
        onClick = null,
    )
}

/** 오늘 잠근 앱 묶음 — 오래 쓴 앱이 위로. */
@Composable
private fun LockedAppsSection(
    apps: List<InstalledApp>,
    blockedToday: Map<String, Int>,
    usageToday: Map<String, Long>,
    detecting: Boolean,
    onManageLocks: () -> Unit,
) {
    SlSection(
        title = stringResource(R.string.home_section_locked_apps),
        trailing = {
            // 감지는 앱별 상태가 아니라 하나뿐인 감시 서비스의 상태입니다.
            if (detecting) DetectingStatus()
            SectionLink(
                text = stringResource(R.string.home_manage_apps),
                onClick = onManageLocks,
            )
        },
    ) {
        // 오래 쓴 앱이 위로, 같으면 많이 막은 앱이 위로. 같은 값끼리는 이름 순을 지킵니다.
        val sorted = apps.sortedWith(
            compareByDescending<InstalledApp> { usageToday[it.packageName] ?: 0L }
                .thenByDescending { blockedToday[it.packageName] ?: 0 },
        )
        sorted.forEach { app ->
            val blocked = blockedToday[app.packageName] ?: 0
            val minutes = ((usageToday[app.packageName] ?: 0L) / 60_000L).toInt()
            ListRow(
                leading = {
                    // 기기에서 읽은 실제 아이콘. 첫 글자 뱃지로는 "라이트" 같은 변종을 구분할 수 없습니다.
                    AppIcon(packageName = app.packageName, label = app.label, size = 44.dp)
                },
                title = app.label,
                subtitle = if (blocked > 0) {
                    stringResource(R.string.home_app_blocked_count, blocked)
                } else {
                    stringResource(R.string.home_app_blocked_none_today)
                },
                onClick = null,
            ) {
                Text(
                    text = minutesLabel(minutes),
                    style = SlText.RowNumeral,
                    color = if (minutes > 0) SlColor.TextPrimary else SlColor.TextTertiary,
                )
            }
        }
    }
}

/**
 * 묶음 안의 한 줄. 좌우 여백 24 를 줄이 스스로 가져서, 누르면 리플이 묶음 끝까지 닿습니다.
 */
@Composable
private fun ListRow(
    leading: @Composable () -> Unit,
    title: String,
    subtitle: String?,
    onClick: (() -> Unit)?,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) {
                    Modifier.clickable(role = Role.Button, onClick = onClick)
                } else {
                    Modifier
                },
            )
            .heightIn(min = 68.dp)
            .padding(horizontal = SlDimen.PanelPadding, vertical = 12.dp)
            .semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        leading()
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = SlText.RowTitle, color = SlColor.TextPrimary, maxLines = 1)
            if (subtitle != null) {
                Spacer(Modifier.height(2.dp))
                Text(text = subtitle, style = SlText.Caption, color = SlColor.TextSecondary)
            }
        }
        trailing?.invoke()
    }
}

/** "조건 바꾸기 ›" 같은 묶음 제목 오른쪽 링크. 44dp 터치 높이를 지킵니다. */
@Composable
private fun SectionLink(text: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(SlDimen.RadiusSmall))
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = SlDimen.TouchTarget)
            .padding(start = 8.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = text, style = SlText.Label, color = SlColor.TextSecondary)
        SlChevron(modifier = Modifier.padding(start = 2.dp))
    }
}

/**
 * 잠근 앱이 없을 때의 첫 묶음. 스텝이는 쉬고, 할 일 한 문장과 버튼 하나만 둡니다.
 */
@Composable
private fun IdleHero(onPickApps: () -> Unit) {
    SlPanel(contentPadding = PaddingValues(SlDimen.PanelPadding)) {
        Box(modifier = Modifier.fillMaxWidth()) {
            StepLockMascot(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(width = 64.dp, height = 79.dp),
                mood = MascotMood.Resting,
            )
            Column {
                StatusChip(status = HomeStatus.Idle, apps = emptyList())
                Spacer(Modifier.height(16.dp))
                Text(
                    text = stringResource(R.string.home_hero_idle),
                    style = SlText.HeroHeadline,
                    color = SlColor.TextPrimary,
                    modifier = Modifier.padding(end = 72.dp),
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.home_stepi_idle),
                    style = SlText.Body,
                    color = SlColor.TextSecondary,
                )
            }
        }
        Spacer(Modifier.height(24.dp))
        PrimaryButton(text = stringResource(R.string.home_pick_apps), onClick = onPickApps)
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

/** 경고(진홍 테두리)보다 한 단계 조용한 안내 — 다른 묶음과 같은 흰 면, 테두리 없음. */
@Composable
private fun HomeHint(title: String, description: String, onClick: () -> Unit) {
    SlPanel(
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
                .size(8.dp)
                .clip(CircleShape)
                .background(SlColor.Success),
        )
        Text(
            text = stringResource(R.string.home_app_detecting),
            style = SlText.LabelSm,
            color = SlColor.TextSecondary,
        )
        Spacer(Modifier.width(4.dp))
    }
}

/** [template] 의 %1$s 자리에 [value] 를 넣고 그 부분만 [style] 로 칠합니다. */
private fun emphasized(template: String, value: String, style: SpanStyle): AnnotatedString {
    val marker = "%1\$s"
    val at = template.indexOf(marker)
    if (at < 0) return AnnotatedString(template)
    return buildAnnotatedString {
        append(template.substring(0, at))
        withStyle(style) { append(value) }
        append(template.substring(at + marker.length))
    }
}

private fun UnlockCondition.emoji(): String = when (this) {
    UnlockCondition.Steps -> "👟"
    UnlockCondition.Sleep -> "🌙"
    UnlockCondition.Pomodoro -> "⏱️"
}

@Composable
private fun UnlockCondition.rowTitle(settings: LockSettings): String = when (this) {
    UnlockCondition.Sleep -> stringResource(
        R.string.home_row_sleep_title,
        sleepGoalLabel(settings.sleepGoalHours),
    )
    else -> stringResource(titleRes)
}

@Composable
private fun UnlockCondition.rowSubtitle(stat: DailyStat, settings: LockSettings): String = when (this) {
    UnlockCondition.Steps -> stringResource(
        R.string.home_steps_value,
        stat.steps.formatThousands(),
        settings.stepGoal.formatThousands(),
    )
    UnlockCondition.Sleep -> if (stat.sleepMinutes > 0) {
        stringResource(R.string.home_row_sleep_sub, durationLabel(stat.sleepMinutes))
    } else {
        stringResource(R.string.home_row_sleep_none)
    }
    UnlockCondition.Pomodoro -> stringResource(
        R.string.home_row_pomodoro_sub,
        stat.pomodoroSessions,
        settings.pomodoroGoal,
    )
}

/** 막대 아래 왼쪽 "5,240걸음". */
@Composable
private fun UnlockCondition.currentText(stat: DailyStat): String = when (this) {
    UnlockCondition.Steps -> stringResource(R.string.unit_steps, stat.steps.formatThousands())
    UnlockCondition.Sleep -> durationLabel(stat.sleepMinutes)
    UnlockCondition.Pomodoro -> stringResource(R.string.home_times, stat.pomodoroSessions)
}

@Composable
private fun UnlockCondition.goalText(settings: LockSettings): String = when (this) {
    UnlockCondition.Steps -> stringResource(R.string.unit_steps, settings.stepGoal.formatThousands())
    UnlockCondition.Sleep -> sleepGoalLabel(settings.sleepGoalHours)
    UnlockCondition.Pomodoro -> stringResource(R.string.home_times, settings.pomodoroGoal)
}

/** 보통 빠르기로 걸을 때 1분 걸음 수. "약 25분이면 충분해요"를 어림하는 데만 씁니다. */
private const val STEPS_PER_MINUTE = 100.0

/**
 * 홈 맨 위 칩이 말하는 상태. 감시 서비스의 판단 순서와 같습니다.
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
