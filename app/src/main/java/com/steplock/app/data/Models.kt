package com.steplock.app.data

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.roundToInt

/**
 * 조건을 **느슨하게** 바꿀 때 기다리는 기간.
 *
 * 엄하게 바꾸는 것(목표 올리기, 앱 추가)은 언제나 즉시 적용됩니다. 조건을 켜고 끄는 건
 * "모두 채워야"인지 "하나만 채워도"인지에 따라 방향이 뒤집힙니다([isLooserThan]).
 * 느슨하게 바꾸는 것만 기다립니다 — 막고 싶은 건 "지금 보고 싶어서" 설정을 고치는
 * 행동이고, 스스로를 더 옥죄는 방향은 막을 이유가 없습니다.
 *
 * **이 기간을 줄이는 것도 "느슨하게"에 들어갑니다.** 그러지 않으면 기간을 0으로
 * 바꾼 다음 아무거나 풀 수 있어서 장치 전체가 무의미해집니다. 7일로 두었다가
 * 마음이 바뀌면, 0으로 돌아가는 데도 7일이 걸립니다.
 */
enum class RelaxDelay(val days: Int) {
    Immediate(0),
    NextDay(1),
    ThreeDays(3),
    SevenDays(7),
    ;

    companion object {
        /**
         * 기본값은 **즉시**입니다.
         *
         * 이건 스스로를 묶는 장치라 사용자가 직접 고르는 편이 맞습니다. 기본으로
         * 켜 두면 처음 설치해서 목표를 자기에게 맞게 낮추는 사람이 영문도 모르고
         * 하루를 기다리게 되고, 그 사람은 앱을 지웁니다.
         */
        val Default = Immediate

        /** 저장은 일수로 합니다 — 항목 순서가 바뀌어도 값이 어긋나지 않습니다. */
        fun fromDays(days: Int): RelaxDelay = entries.firstOrNull { it.days == days } ?: Default
    }
}

/**
 * 화면 색 모드. 잠금 조건이 아니라 **이 기기의 취향**이라 서버로 보내지 않고,
 * 완화 대기도 걸지 않습니다.
 */
enum class ThemeMode {
    /** 기기의 다크 모드 설정을 따릅니다. 처음 설치했을 때의 값입니다. */
    System,
    Light,
    Dark,
    ;

    companion object {
        /** 저장은 이름으로 합니다. 모르는 값이면 기기 설정을 따릅니다. */
        fun fromName(name: String?): ThemeMode = entries.firstOrNull { it.name == name } ?: System
    }
}

/**
 * 로컬 레코드는 기기별 UUID로 저장하고, 로그인 후 서버 계정에 귀속(claim)시킬 수 있도록
 * accountId를 nullable로 함께 들고 갑니다.
 */
data class LockSettings(
    val deviceUuid: String,
    val accountId: String? = null,
    /** 로그인 전에는 비어 있고, 계정이 붙으면 채워집니다. */
    val displayName: String? = null,
    val accountEmail: String? = null,
    val stepGoal: Int = 8000,
    val sleepGoalHours: Float = 7f,
    val pomodoroGoal: Int = 3,
    val stepsEnabled: Boolean = true,
    /** 수면·집중 타이머는 아직 데이터 소스가 없어 기본값을 꺼 둡니다. */
    val sleepEnabled: Boolean = false,
    val pomodoroEnabled: Boolean = false,
    val requireAllConditions: Boolean = false,
    /** 잠글 앱의 **패키지 이름**. 사용자가 기기에 깔린 앱에서 직접 고릅니다. */
    val blockedAppIds: Set<String> = emptySet(),
    val relaxDelay: RelaxDelay = RelaxDelay.Default,
    /**
     * [blockedAppIds] 중 **쇼츠·릴스 화면만** 막는 앱. 비어 있으면 모두 앱 전체를 막습니다.
     * 접근성 서비스가 꺼져 있으면 감시 서비스는 이 값을 무시하고 앱 전체를 막습니다.
     * 기기에만 두고 서버로 보내지 않습니다.
     */
    val shortFormOnly: Set<String> = emptySet(),
)

/**
 * 앱 하나를 얼마나 막는지 — 0 안 막음, 1 쇼츠 화면만, 2 앱 전체.
 * 엄한 쪽·느슨한 쪽을 앱마다 비교할 때 씁니다.
 */
fun LockSettings.lockLevel(packageName: String): Int = when {
    packageName !in blockedAppIds -> 0
    packageName in shortFormOnly -> 1
    else -> 2
}

/**
 * 이 규칙(조건 · 목표 · 하나만/모두)으로 열리는 날이면 [other] 로도 **언제나** 열리는지.
 *
 * 스위치 하나하나로는 엄해졌는지 알 수 없습니다. "모두 채워야"에서는 조건을 켜면 열기
 * 어려워지지만, "하나만 채워도"에서는 길이 하나 더 생겨 **쉬워집니다** — 이미 7시간을 잔
 * 날 수면 조건을 켜면 그 자리에서 풀립니다. 그래서 규칙 전체를 견줍니다.
 */
private fun LockSettings.opensOnlyWhen(other: LockSettings): Boolean {
    val mine = enabledGoals()
    val theirs = other.enabledGoals()
    // 켠 조건이 없으면 언제나 열려 있습니다.
    if (theirs.isEmpty()) return true
    if (mine.isEmpty()) return false

    // 내 규칙이 열리는 길 하나하나가, 상대 규칙이 요구하는 것마다 하나씩은 채워야 합니다.
    val ways = if (requireAllConditions) listOf(mine.keys) else mine.keys.map { setOf(it) }
    val needs = if (other.requireAllConditions) theirs.keys.map { setOf(it) } else listOf(theirs.keys)
    return ways.all { way ->
        needs.all { need -> (way intersect need).any { mine.getValue(it) >= theirs.getValue(it) } }
    }
}

private enum class Goal { Steps, Sleep, Pomodoro }

/** 켜 둔 조건과 목표. 꺼 둔 조건의 목표는 잠금에 쓰이지 않아 견주지 않습니다. */
private fun LockSettings.enabledGoals(): Map<Goal, Float> = buildMap {
    if (stepsEnabled) put(Goal.Steps, stepGoal.toFloat())
    if (sleepEnabled) put(Goal.Sleep, sleepGoalHours)
    if (pomodoroEnabled) put(Goal.Pomodoro, pomodoroGoal.toFloat())
}

/**
 * 바꾸려는 값(이것)과 적용 중인 값([other])에서 **지금 바로 적용해도 되는 엄한 쪽**을 모은 값.
 * 결과는 [other] 보다 쉽게 열리지 않습니다.
 *
 * 한 번의 저장에 엄해지는 변경과 느슨해지는 변경이 섞여 있으면, 엄한 쪽은 지금
 * 적용하고 느슨한 쪽만 기다려야 합니다. 그러지 않으면 완화를 기다리는 동안 앱을
 * 하나 추가해도 **대기가 끝날 때까지 그 앱이 막히지 않습니다** — 새로 막겠다고
 * 고른 앱이 일주일 동안 열리는 셈이라, 장치가 거꾸로 작동합니다.
 */
fun LockSettings.strictestWith(other: LockSettings): LockSettings = strictestRule(other).copy(
    // 앱은 합집합입니다 — 목록에서 빼는 건 느슨해지는 쪽이라 기다려야 합니다.
    blockedAppIds = blockedAppIds + other.blockedAppIds,
    // 앱마다 더 엄한 쪽. 한쪽은 "쇼츠만", 다른 쪽은 아예 안 막으면 "쇼츠만"입니다 —
    // 단순 교집합이면 앱을 뺀 순간 오히려 앱 전체가 막혀 버립니다.
    shortFormOnly = (blockedAppIds + other.blockedAppIds).filterTo(mutableSetOf()) {
        maxOf(lockLevel(it), other.lockLevel(it)) == 1
    },
    relaxDelay = if (relaxDelay.days >= other.relaxDelay.days) relaxDelay else other.relaxDelay,
)

/** [strictestWith] 의 조건 · 목표 · 하나만/모두 부분. */
private fun LockSettings.strictestRule(other: LockSettings): LockSettings {
    // 느슨해진 게 없으면 바꾼 규칙 그대로.
    if (opensOnlyWhen(other)) return this

    val bothAll = requireAllConditions && other.requireAllConditions
    val bothAny = !requireAllConditions && !other.requireAllConditions
    // 양쪽 다 켠 조건이 하나도 없으면(걸음 → 수면으로 갈아타기) 지금 조건을 남깁니다.
    val shared = enabledGoals().keys intersect other.enabledGoals().keys
    fun enabled(mine: Boolean, theirs: Boolean) = when {
        bothAll -> mine || theirs
        bothAny && shared.isNotEmpty() -> mine && theirs
        else -> theirs
    }
    return copy(
        requireAllConditions = other.requireAllConditions,
        stepsEnabled = enabled(stepsEnabled, other.stepsEnabled),
        sleepEnabled = enabled(sleepEnabled, other.sleepEnabled),
        pomodoroEnabled = enabled(pomodoroEnabled, other.pomodoroEnabled),
        stepGoal = maxOf(stepGoal, other.stepGoal),
        sleepGoalHours = maxOf(sleepGoalHours, other.sleepGoalHours),
        pomodoroGoal = maxOf(pomodoroGoal, other.pomodoroGoal),
    )
}

/**
 * [other] 보다 느슨한 점이 하나라도 있으면 true.
 *
 * 조건은 규칙 전체로 견주고([opensOnlyWhen]), 잠글 앱은 **앱마다 막는 정도가 줄었는지**로
 * 봅니다 — 목록에서 빼거나 "앱 전체"를 "쇼츠만"으로 바꾸는 건 그 앱의 잠금을 푸는 것과 같습니다.
 */
fun LockSettings.isLooserThan(other: LockSettings): Boolean =
    !opensOnlyWhen(other) ||
        other.blockedAppIds.any { lockLevel(it) < other.lockLevel(it) } ||
        relaxDelay.days < other.relaxDelay.days

data class DailyStat(
    val deviceUuid: String,
    val accountId: String? = null,
    val date: LocalDate,
    val steps: Int,
    val sleepMinutes: Int,
    val pomodoroSessions: Int,
    /**
     * 잠근 앱을 앞에 띄워 둔 시간(분) — 안드로이드 사용 기록 기준. 기기에만 두고
     * 서버로 보내지 않습니다(서버 표에 칸이 없어 동기화로 받은 날은 0).
     */
    val blockedUsageMinutes: Int = 0,
    /** 잠금이 걸려 있던 시간(분) — 감시 서비스가 1초마다 셉니다. 기기에만 둡니다. */
    val lockedMinutes: Int = 0,
)

sealed interface AuthState {
    data object Unknown : AuthState
    data object Guest : AuthState
    data class SignedIn(val accountId: String) : AuthState
}

data class AppPreferences(
    /** **실제로 적용 중인** 설정. 잠금 판정과 홈 화면이 이걸 씁니다. */
    val settings: LockSettings,
    /**
     * 사용자가 설정 화면에서 정해 둔 값. 예약된 완화가 있으면 [settings] 와 다릅니다.
     * 설정 화면은 이걸 보여 줘야 방금 누른 게 반영돼 보입니다.
     */
    val desiredSettings: LockSettings,
    /** 예약된 완화가 적용되는 날. null 이면 예약이 없습니다. */
    val settingsApplyOn: LocalDate?,
    val onboardingCompleted: Boolean,
    val authState: AuthState,
    val pomodoro: PomodoroState,
    val temporaryAllow: TemporaryAllowState,
    /** Health Connect에서 마지막으로 읽어 둔 오늘의 수면 분. */
    val sleepMinutesToday: Int,
    /** 통계용 일별 기록. 오래된 날부터 정렬됩니다. */
    val history: List<DailyStat>,
    /** 설정을 마지막으로 바꾼 시각. 서버와 비교해 최신 쪽을 택합니다. */
    val settingsUpdatedAt: Long,
    /**
     * 오늘 잠금 화면으로 막은 횟수 — 패키지 이름별. 홈이 "오늘 3번 막았어요"를
     * 보여 주는 데 씁니다. 날짜가 바뀌면 비어 있습니다.
     */
    val blockedToday: Map<String, Int> = emptyMap(),
    /** 오늘 잠근 앱별 사용 시간(ms). 감시 서비스와 화면이 사용 기록에서 읽어 둡니다. */
    val usageToday: Map<String, Long> = emptyMap(),
    /** 오늘 잠금이 걸려 있던 시간(초). */
    val lockedSecondsToday: Long = 0L,
    /**
     * 이 값을 계산한 날. "오늘" 값들(수면 · 세션 수 · 임시 허용 · 막은 횟수 …)은 읽는
     * 순간의 날짜로 고르는데, DataStore 흐름은 저장할 때만 새 값을 내보냅니다. 그래서
     * 자정을 넘겨 아무것도 저장하지 않으면 **어제의 "오늘" 값**이 남습니다. 받는 쪽은
     * 이 날짜가 오늘이 아니면 다시 읽어야 합니다.
     */
    val readOn: LocalDate = LocalDate.now(),
    /** Health Connect에서 마지막으로 읽어 둔 오늘 걸음(삼성 헬스 등). 권한이 없으면 0. */
    val healthStepsToday: Int = 0,
    /** 최근 7일의 시간대별 걸음(0시~23시). 기기에만 보관합니다. */
    val hourlySteps: Map<LocalDate, List<Int>> = emptyMap(),
) {
    /** [date] 에 기록해 둔 걸음. 감시 서비스가 1분마다 적습니다. 없으면 0. */
    fun recordedSteps(date: LocalDate): Int = history.firstOrNull { it.date == date }?.steps ?: 0
}

/**
 * 진행 중인 세션은 종료 시각으로, 멈춘 세션은 남은 시간으로 저장합니다.
 * 앱이 죽어도 종료 시각만 있으면 남은 시간을 다시 계산할 수 있습니다.
 */
/**
 * "5분만 임시로 허용하기"의 상태.
 *
 * 하루 한도를 두지 않으면 잠금 화면이 뜰 때마다 눌러서 앱을 무력화할 수 있습니다.
 * 종료 시각과 사용 횟수를 DataStore에 두기 때문에 앱이나 서비스를 강제 종료해도
 * 허용이 풀리거나 횟수가 되돌아가지 않습니다.
 */
data class TemporaryAllowState(
    val allowedUntil: Long? = null,
    val usedToday: Int = 0,
    /** 광고를 끝까지 봐서 오늘 추가로 얻은 횟수. [TemporaryAllow.AD_BONUS_LIMIT] 까지. */
    val bonusEarnedToday: Int = 0,
) {
    fun isActive(now: Long = System.currentTimeMillis()): Boolean =
        allowedUntil != null && now < allowedUntil

    /** 오늘 더 쓸 수 있는 횟수 — 기본 한도에 광고로 얻은 보너스를 더한 값입니다. */
    val remainingToday: Int
        get() = (TemporaryAllow.DAILY_LIMIT + bonusEarnedToday - usedToday).coerceAtLeast(0)

    /** 광고로 더 받을 수 있는 횟수. 0이면 광고 버튼도 사라집니다. */
    val bonusRemaining: Int
        get() = (TemporaryAllow.AD_BONUS_LIMIT - bonusEarnedToday).coerceAtLeast(0)
}

object TemporaryAllow {
    const val DAILY_LIMIT = 3

    /**
     * 광고로 늘릴 수 있는 한도. 기본 3회 + 보너스 2회 = **하루 최대 5회**입니다.
     *
     * 상한이 없으면 광고를 계속 보면서 잠금을 무력화할 수 있고, 그러면 이 앱이
     * 하려던 일이 사라집니다. 광고 수익보다 앱의 목적이 먼저라서 여기서 끊습니다.
     */
    const val AD_BONUS_LIMIT = 2

    const val MINUTES = 5
}

/**
 * 집중 세션. **한 번 시작하면 끝날 때까지 멈추거나 되돌릴 수 없습니다** — 멈춤·
 * 처음부터 버튼이 있으면 잠금이 답답할 때 눌러 버리고, 그러면 집중 조건이 아무것도
 * 증명하지 못합니다.
 *
 * 없어지는 길은 둘뿐입니다. 시스템 설정에서 앱을 **강제 종료**하거나(다음에 앱을 열 때
 * [com.steplock.app.system.ForceStopCheck] 가 지웁니다) 앱을 **지우는** 것.
 */
data class PomodoroState(
    val endsAt: Long? = null,
    val sessionsToday: Int = 0,
) {
    val isRunning: Boolean get() = endsAt != null

    /** 세션을 시작한 시각. 세션 길이가 고정이라 끝나는 시각에서 거꾸로 셉니다. */
    val startedAt: Long? get() = endsAt?.let { it - Pomodoro.SESSION_MS }
}

object Pomodoro {
    const val SESSION_MINUTES = 25
    const val SESSION_MS = SESSION_MINUTES * 60_000L
}

/**
 * [endsAt] 에 끝난 세션을 지금 집계하면 오늘 몇 번째가 되는지. 셀 수 없으면 null —
 * 아직 안 끝났거나, **어제 끝난 세션**(폰이 꺼져 있었거나 백업에서 복원)이라 오늘 몫이 아닐 때.
 *
 * @param countedOn 지금까지 센 횟수가 어느 날의 것인지(ISO). 오늘이 아니면 1부터 셉니다.
 */
fun focusCountAfter(endsAt: Long, now: Long, zone: ZoneId, countedOn: String?, counted: Int): Int? {
    if (endsAt > now) return null
    val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
    if (Instant.ofEpochMilli(endsAt).atZone(zone).toLocalDate() != today) return null
    return if (countedOn == today.toString()) counted + 1 else 1
}

/** 오늘 집중 목표까지 남은 횟수. 집중 조건을 꺼 두었으면 목표가 없으니 null. */
fun focusSessionsLeft(settings: LockSettings, sessionsToday: Int): Int? =
    if (settings.pomodoroEnabled) (settings.pomodoroGoal - sessionsToday).coerceAtLeast(0) else null

/**
 * 잠금이 **걸려 있는지** — 잠글 앱을 하나 이상 골랐고 해제 조건도 하나 이상 켰을 때.
 *
 * 앱을 고르지 않았으면 막을 게 없으니 조건도 진행하지 않습니다. 전에는 앱이 하나도
 * 없는데도 홈이 "잠겨 있어요 · 3,000보 더"를 말하고 집중 타이머가 돌았습니다.
 */
fun LockSettings.isLocking(): Boolean =
    blockedAppIds.isNotEmpty() && (stepsEnabled || sleepEnabled || pomodoroEnabled)

/**
 * 잠금이 걸리는 순간 집중 세션을 저절로 시작해야 하는지.
 *
 * 집중 조건을 켜 두고 오늘 목표를 아직 못 채웠는데 세션이 돌고 있지 않을 때입니다.
 * "잠금이 걸리는 순간"은 부르는 쪽이 정합니다 — 앱을 잠그거나, 집중 조건을 켜거나,
 * 잠금 화면이 뜰 때.
 */
fun shouldAutoStartFocus(settings: LockSettings, pomodoro: PomodoroState): Boolean =
    settings.blockedAppIds.isNotEmpty() &&
        settings.pomodoroEnabled &&
        pomodoro.sessionsToday < settings.pomodoroGoal &&
        !pomodoro.isRunning

/** 켜 둔 조건만 계산합니다. 전부 만족 모드가 꺼져 있으면 하나만 채워도 해제됩니다. */
object UnlockEvaluator {
    fun isUnlocked(settings: LockSettings, stat: DailyStat): Boolean {
        val results = buildList {
            if (settings.stepsEnabled) add(stat.steps >= settings.stepGoal)
            if (settings.sleepEnabled) add(stat.sleepMinutes >= (settings.sleepGoalHours * 60).roundToInt())
            if (settings.pomodoroEnabled) add(stat.pomodoroSessions >= settings.pomodoroGoal)
        }
        if (results.isEmpty()) return true
        return if (settings.requireAllConditions) results.all { it } else results.any { it }
    }

    /**
     * **걸음만 더 채우면** 열리는지. "모두 채워야"에서 수면이나 집중이 함께 모자라면
     * 걸어도 열리지 않으므로 "걸으면 열려요"라고 말하면 안 됩니다.
     */
    fun opensByWalking(settings: LockSettings, stat: DailyStat): Boolean =
        settings.stepsEnabled &&
            !isUnlocked(settings, stat) &&
            isUnlocked(settings, stat.copy(steps = maxOf(stat.steps, settings.stepGoal)))
}

/** 저녁 산책을 권하는 시간대. 너무 이르면 잔소리, 너무 늦으면 걸을 수 없습니다. */
private val NUDGE_HOURS = 19..21

/**
 * 지금 저녁 산책을 권해도 되는지 — 저녁이고, 막는 앱이 있고, **걷기만 하면 열릴 때**.
 * 집중 세션 중에는 걸어도 열리지 않으니 끝난 뒤에 봅니다. 하루 한 번은 부르는 쪽이
 * [SettingsRepository.claimWalkNudge] 로 지킵니다.
 */
fun shouldNudgeWalk(settings: LockSettings, stat: DailyStat, focusing: Boolean, hour: Int): Boolean =
    hour in NUDGE_HOURS &&
        !focusing &&
        settings.blockedAppIds.isNotEmpty() &&
        UnlockEvaluator.opensByWalking(settings, stat)
