package com.steplock.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.steplock.app.R
import com.steplock.app.data.DailyStat
import com.steplock.app.data.InstalledApp
import com.steplock.app.data.LockSettings
import com.steplock.app.data.SampleData
import com.steplock.app.data.UnlockEvaluator
import com.steplock.app.ui.components.AppIcon
import com.steplock.app.ui.components.BottomNavBar
import com.steplock.app.ui.components.ConditionProgressRow
import com.steplock.app.ui.components.Confetti
import com.steplock.app.ui.components.MascotMood
import com.steplock.app.ui.components.NavTab
import com.steplock.app.ui.components.PrimaryButton
import com.steplock.app.ui.components.SectionLabel
import com.steplock.app.ui.components.Sky
import com.steplock.app.ui.components.SlBand
import com.steplock.app.ui.components.SlChevron
import com.steplock.app.ui.components.SlDetailRow
import com.steplock.app.ui.components.SlDivider
import com.steplock.app.ui.components.SlIcons
import com.steplock.app.ui.components.SlPanel
import com.steplock.app.ui.components.SlSheet
import com.steplock.app.ui.components.SlSmallButton
import com.steplock.app.ui.components.StepLockMascot
import com.steplock.app.ui.components.StepRing
import com.steplock.app.ui.components.TextLink
import com.steplock.app.ui.components.Wordmark
import com.steplock.app.ui.components.skyBrush
import com.steplock.app.ui.theme.SlColor
import com.steplock.app.ui.theme.SlDimen
import com.steplock.app.ui.theme.SlText
import com.steplock.app.ui.theme.StepLockTheme
import com.steplock.app.ui.util.UnlockCondition
import com.steplock.app.ui.util.currentText
import com.steplock.app.ui.util.durationLabel
import com.steplock.app.ui.util.emphasized
import com.steplock.app.ui.util.enabledConditions
import com.steplock.app.ui.util.formatThousands
import com.steplock.app.ui.util.goalText
import com.steplock.app.ui.util.icon
import com.steplock.app.ui.util.isAchieved
import com.steplock.app.ui.util.opensAlone
import com.steplock.app.ui.util.minutesLabel
import com.steplock.app.ui.util.primaryCondition
import com.steplock.app.ui.util.progress
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * 홈. 위는 하늘과 스텝이, 아래는 올라온 흰 면 하나.
 *
 * 1. 하늘: "**2,760걸음** 더 걸으면 앱이 열려요" 한 문장, 링 안에서 걷는 스텝이, 오늘 숫자.
 *    목표를 채우면 노을로 바뀌고 고리가 열린 스텝이가 크게 웃습니다.
 * 2. 흰 면: 나머지 조건을 막대 한 줄씩, "앱 3개 잠김", 그 아래 앱마다 오늘 쓴 시간.
 *
 * 면 안에 다시 칸을 넣지 않고 여백과 굵은 띠로만 나눕니다. 주황은 남은 양과 진행에만 씁니다.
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
     * 고장은 아니지만 해 두면 좋은 일(삼성 헬스 걸음 연결 · 배터리 제한 풀기 · 알림 켜기). 경고보다
     * 조용하게, 경고가 없을 때만 보입니다. 없으면 null.
     */
    hintTitle: String? = null,
    hintDescription: String? = null,
    onHintClick: () -> Unit = {},
    /** 집중 세션이 도는 중. 감시 서비스는 이 동안 조건과 무관하게 잠급니다. */
    focusing: Boolean = false,
    /** 임시 허용이 끝나는 시각(epoch ms). 이미 지났을 수 있습니다. */
    temporaryAllowUntil: Long? = null,
    /** 오늘 잠금 화면으로 막은 횟수 — 패키지 이름별. */
    blockedToday: Map<String, Int> = emptyMap(),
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
        conditions.isEmpty() && !focusing -> HomeStatus.NoConditions
        focusing -> HomeStatus.Focusing
        allowActive -> HomeStatus.Allowed
        UnlockEvaluator.isUnlocked(settings, stat) -> HomeStatus.Unlocked
        else -> HomeStatus.Locked
    }
    val hero = primaryCondition(settings)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(SlColor.Background),
    ) {
        BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
            val viewport = maxHeight
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = viewport)
                    // 내용이 짧아도 아래 면이 탭 막대까지 이어져 보이게 같은 색을 깝니다.
                    .background(SlColor.Surface),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(skyBrush(if (status == HomeStatus.Unlocked) Sky.Done else Sky.Day)),
                ) {
                    if (status == HomeStatus.Unlocked) Confetti(Modifier.matchParentSize())
                    Column(modifier = Modifier.fillMaxWidth().statusBarsPadding()) {
                        HomeTopBar(userName = userName, streak = streak)
                        if (warningTitle != null && warningDescription != null) {
                            NoticeRow(warningTitle, warningDescription, onWarningClick, isWarning = true)
                        } else if (hintTitle != null && hintDescription != null) {
                            NoticeRow(hintTitle, hintDescription, onHintClick, isWarning = false)
                        }
                        Hero(
                            status = status,
                            hero = hero,
                            stat = stat,
                            settings = settings,
                            allowUntil = temporaryAllowUntil,
                            // 작은 폰에서도 아래 면이 살짝 보여야 더 있다는 걸 압니다.
                            sceneHeight = (viewport * 0.42f).coerceIn(192.dp, 288.dp),
                        )
                    }
                }
                SlSheet(
                    modifier = Modifier.background(SlColor.Background),
                    contentPadding = PaddingValues(top = 24.dp),
                ) {
                    when (status) {
                        HomeStatus.Idle -> IdleSheet(
                            conditions = conditions,
                            settings = settings,
                            onPickApps = onManageLocks,
                            onEditConditions = { onTabSelected(NavTab.Settings) },
                        )

                        HomeStatus.NoConditions -> Padded {
                            PrimaryButton(
                                text = stringResource(R.string.home_no_conditions_cta),
                                onClick = { onTabSelected(NavTab.Settings) },
                            )
                        }

                        else -> {
                            // 링이 이미 보여 준 조건은 되풀이하지 않습니다.
                            val rest = if (status == HomeStatus.Locked) conditions - hero else conditions
                            Padded {
                                if (status == HomeStatus.Focusing || status == HomeStatus.Locked && hero == UnlockCondition.Pomodoro) {
                                    PrimaryButton(
                                        text = stringResource(
                                            if (focusing) R.string.home_focus_resume else R.string.home_focus_open,
                                        ),
                                        onClick = onPomodoroClick,
                                    )
                                }
                                rest.forEach { condition ->
                                    ConditionProgressRow(
                                        condition = condition,
                                        stat = stat,
                                        settings = settings,
                                        trailing = if (
                                            condition == UnlockCondition.Pomodoro &&
                                            status == HomeStatus.Locked &&
                                            !condition.isAchieved(stat, settings)
                                        ) {
                                            {
                                                SlSmallButton(
                                                    text = stringResource(R.string.home_focus_start),
                                                    onClick = onPomodoroClick,
                                                )
                                            }
                                        } else {
                                            null
                                        },
                                    )
                                }
                            }
                            LockedAppsRow(
                                apps = apps,
                                status = status,
                                detecting = warningTitle == null,
                                onClick = onManageLocks,
                            )
                            SlBand()
                            UsageList(apps = apps, blockedToday = blockedToday, usageToday = usageToday)
                        }
                    }
                }
            }
        }

        BottomNavBar(selected = selectedTab, onSelect = onTabSelected)
    }
}

/** 면 안에서 좌우 24 를 지키는 묶음. 줄 사이는 24dp. */
@Composable
private fun Padded(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = SlDimen.ScreenPadding)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
        content = content,
    )
}

/** 맨 위 한 줄 — 왼쪽 워드마크, 오른쪽 연속 달성. */
@Composable
private fun HomeTopBar(userName: String?, streak: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .padding(horizontal = SlDimen.ScreenPadding),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Wordmark(text = stringResource(R.string.app_wordmark), modifier = Modifier.weight(1f))
        // 하루치로는 자랑할 게 없어서 이틀 이상일 때만 보여 줍니다.
        if (streak >= 2) {
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(SlColor.Surface)
                    .heightIn(min = 36.dp)
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = SlIcons.Flame,
                    contentDescription = null,
                    tint = SlColor.BrandInk,
                    modifier = Modifier.size(16.dp),
                )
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
 * 하늘 앞의 주인공 — 큰 문장과 스텝이.
 *
 * 잠겨 있을 때는 왼쪽 문장 아래 링 안에서 스텝이가 걷고, 그 밑에 오늘 숫자를 둡니다.
 * 나머지 상태는 "얼마나 왔나"가 주인공이 아니라서 링 없이 스텝이를 크게 세웁니다.
 */
@Composable
private fun Hero(
    status: HomeStatus,
    hero: UnlockCondition,
    stat: DailyStat,
    settings: LockSettings,
    allowUntil: Long?,
    /** 링이나 스텝이가 차지할 높이. */
    sceneHeight: Dp,
) {
    val centered = status != HomeStatus.Locked
    val headline: AnnotatedString = when (status) {
        HomeStatus.Locked -> lockedHeadline(hero, stat, settings)
        HomeStatus.Unlocked -> AnnotatedString(stringResource(R.string.home_h_unlocked))
        HomeStatus.Allowed -> {
            val time = Instant.ofEpochMilli(allowUntil ?: 0L).atZone(ZoneId.systemDefault())
            emphasized(
                stringResource(R.string.home_h_allowed),
                time.format(DateTimeFormatter.ofPattern("a h:mm", Locale.KOREAN)),
            )
        }
        HomeStatus.Focusing -> AnnotatedString(stringResource(R.string.home_h_focusing))
        HomeStatus.Idle -> AnnotatedString(stringResource(R.string.home_hero_idle))
        HomeStatus.NoConditions -> AnnotatedString(stringResource(R.string.home_no_conditions_title))
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = SlDimen.ScreenPadding)
            .padding(top = 8.dp, bottom = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (status == HomeStatus.Unlocked) {
            Text(
                text = stringResource(R.string.home_today_value, hero.currentText(stat)),
                style = SlText.RowTitle,
                color = SlColor.TextPrimary,
            )
            Spacer(Modifier.height(4.dp))
        }
        Text(
            text = headline,
            style = SlText.HeroHeadline,
            color = SlColor.TextPrimary,
            textAlign = if (centered) TextAlign.Center else TextAlign.Start,
            modifier = Modifier.fillMaxWidth(),
        )
        if (status == HomeStatus.Idle || status == HomeStatus.NoConditions) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(
                    if (status == HomeStatus.Idle) R.string.home_stepi_idle else R.string.home_no_conditions_desc,
                ),
                style = SlText.Body,
                color = SlColor.TextSecondary,
                textAlign = TextAlign.Center,
            )
        }

        if (status == HomeStatus.Locked) {
            Spacer(Modifier.height(32.dp))
            StepRing(progress = hero.progress(stat, settings), size = minOf(sceneHeight, 272.dp)) {
                StepLockMascot(
                    height = minOf(sceneHeight, 272.dp) * 0.74f,
                    mood = when (hero) {
                        UnlockCondition.Steps -> MascotMood.Walking
                        UnlockCondition.Sleep -> MascotMood.Sleeping
                        UnlockCondition.Pomodoro -> MascotMood.Standing
                    },
                )
            }
            Spacer(Modifier.height(16.dp))
            HeroNumber(hero = hero, stat = stat, settings = settings)
        } else {
            Spacer(Modifier.height(24.dp))
            StepLockMascot(
                height = if (status == HomeStatus.Unlocked) sceneHeight else sceneHeight * 0.8f,
                mood = when (status) {
                    HomeStatus.Unlocked -> MascotMood.Happy
                    HomeStatus.Focusing -> MascotMood.Focusing
                    HomeStatus.Allowed -> MascotMood.Standing
                    else -> MascotMood.Resting
                },
            )
        }
    }
}

@Composable
private fun lockedHeadline(hero: UnlockCondition, stat: DailyStat, settings: LockSettings): AnnotatedString = when {
    // 전부 만족 모드에서 맨 앞 조건은 채웠지만 다른 조건이 남은 경우.
    hero.isAchieved(stat, settings) -> emphasized(
        stringResource(R.string.home_h_almost),
        stringResource(R.string.home_big_almost),
    )
    hero == UnlockCondition.Steps -> emphasized(
        stringResource(if (hero.opensAlone(stat, settings)) R.string.home_h_steps else R.string.home_h_steps_more),
        stringResource(R.string.unit_steps, (settings.stepGoal - stat.steps).coerceAtLeast(0).formatThousands()),
    )
    // 지금 당장 채울 수 없는 조건이라 숫자로 재촉하지 않습니다.
    hero == UnlockCondition.Sleep -> emphasized(
        stringResource(if (hero.opensAlone(stat, settings)) R.string.home_h_sleep else R.string.home_h_sleep_more),
        stringResource(R.string.home_big_sleep),
    )
    else -> emphasized(
        stringResource(R.string.home_h_pomodoro),
        stringResource(R.string.home_times, (settings.pomodoroGoal - stat.pomodoroSessions).coerceAtLeast(1)),
    )
}

/** 링 아래 "5,240 / 8,000걸음" — 앞 숫자만 크게. */
@Composable
private fun HeroNumber(hero: UnlockCondition, stat: DailyStat, settings: LockSettings) {
    val current = when (hero) {
        UnlockCondition.Steps -> stat.steps.formatThousands()
        UnlockCondition.Sleep -> durationLabel(stat.sleepMinutes)
        UnlockCondition.Pomodoro -> stat.pomodoroSessions.toString()
    }
    Row(modifier = Modifier.semantics(mergeDescendants = true) {}) {
        Text(
            text = current,
            style = if (hero == UnlockCondition.Sleep) SlText.HomeBig else SlText.HeroNumeral,
            color = SlColor.TextPrimary,
            modifier = Modifier.alignByBaseline(),
        )
        Text(
            text = " / " + hero.goalText(settings),
            style = SlText.Tab,
            color = SlColor.TextSecondary,
            modifier = Modifier.alignByBaseline(),
        )
    }
}

/** 잠근 앱이 없을 때 — 버튼 하나와, 앱을 잠그면 채울 조건 미리 보기. */
@Composable
private fun IdleSheet(
    conditions: List<UnlockCondition>,
    settings: LockSettings,
    onPickApps: () -> Unit,
    onEditConditions: () -> Unit,
) {
    Padded {
        PrimaryButton(text = stringResource(R.string.home_pick_apps), onClick = onPickApps)
        if (conditions.isNotEmpty()) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SectionLabel(
                        text = stringResource(R.string.home_section_conditions_preview),
                        modifier = Modifier.weight(1f),
                    )
                    TextLink(
                        text = stringResource(R.string.home_conditions_edit),
                        onClick = onEditConditions,
                        style = SlText.Label,
                        color = SlColor.BrandInk,
                        underline = false,
                    )
                }
                conditions.forEach { condition ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .semantics(mergeDescendants = true) {},
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = condition.icon,
                            contentDescription = null,
                            tint = SlColor.BrandInk,
                            modifier = Modifier.size(24.dp),
                        )
                        Text(
                            text = stringResource(condition.titleRes),
                            style = SlText.RowTitle,
                            color = SlColor.TextPrimary,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = condition.goalText(settings),
                            style = SlText.RowTitle,
                            color = SlColor.TextSecondary,
                        )
                    }
                }
            }
        }
    }
}

/** "앱 3개 잠김 ›" — 겹친 아이콘과 지금 상태. 누르면 잠글 앱을 고칩니다. */
@Composable
private fun LockedAppsRow(
    apps: List<InstalledApp>,
    status: HomeStatus,
    /** 감시가 돌고 있는지. 앱별 상태가 아니라 하나뿐인 감시 서비스의 상태입니다. */
    detecting: Boolean,
    onClick: () -> Unit,
) {
    val open = status == HomeStatus.Unlocked || status == HomeStatus.Allowed
    SlDivider(Modifier.padding(horizontal = SlDimen.ScreenPadding))
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 80.dp)
            .padding(horizontal = SlDimen.ScreenPadding),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy((-12).dp)) {
            apps.take(3).forEach { app ->
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(SlDimen.RadiusBadge))
                        .background(SlColor.Surface)
                        .padding(2.dp),
                ) {
                    AppIcon(packageName = app.packageName, label = app.label, size = 40.dp)
                }
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(if (open) R.string.home_apps_open else R.string.home_apps_locked, apps.size),
                style = SlText.RowTitle,
                color = SlColor.TextPrimary,
            )
            if (detecting && !open) {
                Text(
                    text = stringResource(R.string.home_app_detecting),
                    style = SlText.Caption,
                    color = SlColor.TextSecondary,
                )
            }
        }
        SlChevron()
    }
}

/** 오늘 잠근 앱을 쓴 시간 — 오래 쓴 앱이 위로. */
@Composable
private fun UsageList(
    apps: List<InstalledApp>,
    blockedToday: Map<String, Int>,
    usageToday: Map<String, Long>,
) {
    // 오래 쓴 앱이 위로, 같으면 많이 막은 앱이 위로. 같은 값끼리는 이름 순을 지킵니다.
    val sorted = apps.sortedWith(
        compareByDescending<InstalledApp> { usageToday[it.packageName] ?: 0L }
            .thenByDescending { blockedToday[it.packageName] ?: 0 },
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = SlDimen.ScreenPadding)
            .padding(top = 24.dp, bottom = 32.dp),
    ) {
        SectionLabel(text = stringResource(R.string.home_section_usage))
        Spacer(Modifier.height(8.dp))
        sorted.forEach { app ->
            val blocked = blockedToday[app.packageName] ?: 0
            val minutes = ((usageToday[app.packageName] ?: 0L) / 60_000L).toInt()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 64.dp)
                    .semantics(mergeDescendants = true) {},
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // 기기에서 읽은 실제 아이콘. 첫 글자 뱃지로는 "라이트" 같은 변종을 구분할 수 없습니다.
                AppIcon(packageName = app.packageName, label = app.label, size = 40.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = app.label, style = SlText.RowTitle, color = SlColor.TextPrimary, maxLines = 1)
                    Text(
                        text = if (blocked > 0) {
                            stringResource(R.string.home_app_blocked_count, blocked)
                        } else {
                            stringResource(R.string.home_app_blocked_none_today)
                        },
                        style = SlText.Caption,
                        color = SlColor.TextSecondary,
                    )
                }
                Text(
                    text = minutesLabel(minutes),
                    style = SlText.RowNumeral,
                    color = if (minutes > 0) SlColor.TextPrimary else SlColor.TextTertiary,
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        // 쇼츠만 따로 재지 못한다는 걸 숨기지 않습니다 — 유튜브 시간은 앱 전체입니다.
        Text(
            text = stringResource(R.string.home_usage_note),
            style = SlText.Caption,
            color = SlColor.TextTertiary,
        )
    }
}

/**
 * 하늘 위의 안내 한 칸. 권한이 꺼지면 잠금은 아무것도 못 하는데 화면은 평소와 같아
 * 보이므로, 경고는 제목을 빨강으로 적고 누르면 바로 고치러 갑니다.
 */
@Composable
private fun NoticeRow(title: String, description: String, onClick: () -> Unit, isWarning: Boolean) {
    SlPanel(
        modifier = Modifier
            .padding(horizontal = SlDimen.ScreenPadding)
            .padding(top = 8.dp, bottom = 16.dp),
        containerColor = SlColor.Surface,
        contentPadding = PaddingValues(0.dp),
    ) {
        SlDetailRow(
            title = title,
            description = description,
            modifier = Modifier
                .clickable(role = Role.Button, onClick = onClick)
                .padding(20.dp),
            titleColor = if (isWarning) SlColor.Error else SlColor.TextPrimary,
            trailing = { SlChevron() },
        )
    }
}

/**
 * 홈이 말하는 상태. 감시 서비스의 판단 순서와 같습니다.
 * [Idle] 은 잠근 앱이 없어서, [NoConditions] 는 켠 조건이 없어서 아무것도 막지 않는 상태입니다.
 */
private enum class HomeStatus { Allowed, Focusing, Unlocked, Locked, Idle, NoConditions }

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

/** 목표를 채운 상태 — 노을과 종이 조각, 고리가 열린 스텝이. */
@Preview(widthDp = 412, heightDp = 892, name = "Unlocked")
@Composable
private fun HomeScreenUnlockedPreview() {
    StepLockTheme {
        HomeScreen(
            userName = SampleData.settings.displayName,
            stat = SampleData.today.copy(steps = 8214, pomodoroSessions = 3),
            settings = SampleData.settings,
            apps = SampleData.apps,
            selectedTab = NavTab.Home,
            onTabSelected = {},
            onManageLocks = {},
            onPomodoroClick = {},
            streak = 6,
            warningTitle = null,
            warningDescription = null,
            onWarningClick = {},
            blockedToday = SampleData.blockedToday,
            usageToday = SampleData.usageToday,
        )
    }
}
