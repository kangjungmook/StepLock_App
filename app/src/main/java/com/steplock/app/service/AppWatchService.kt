package com.steplock.app.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.content.ContextCompat
import com.steplock.app.MainActivity
import com.steplock.app.R
import com.steplock.app.data.AppUsageReader
import com.steplock.app.data.DailyStat
import com.steplock.app.data.DaySteps
import com.steplock.app.data.HealthStepsRepository
import com.steplock.app.data.combinedSteps
import com.steplock.app.data.SettingsRepository
import com.steplock.app.data.ShortFormState
import com.steplock.app.data.ShortFormTarget
import com.steplock.app.data.SleepRepository
import com.steplock.app.data.StepSensorState
import com.steplock.app.data.StepTracker
import com.steplock.app.data.stepSensorState
import com.steplock.app.data.UnlockEvaluator
import com.steplock.app.data.hasActivityRecognitionPermission
import com.steplock.app.data.shouldNudgeWalk
import com.steplock.app.system.ForceStopCheck
import com.steplock.app.system.ShortFormAccess
import com.steplock.app.ui.LockActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime

/**
 * 전경 앱을 1초 간격으로 확인해 차단 대상이 열리면 잠금 화면을 띄웁니다.
 * 앱 단위 감지는 사용 정보 접근 권한으로 해서 1초 정도 늦습니다. "쇼츠만" 막는 앱은
 * 접근성 서비스(ShortFormWatchService)가 알려 주는 화면 정보를 함께 봅니다.
 */
class AppWatchService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var shownForAppId: String? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        startWatchNotification()
        scope.launch { watchForegroundApp() }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_STICKY

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private suspend fun watchForegroundApp() {
        val usageStats = getSystemService(UsageStatsManager::class.java) ?: return
        val repository = SettingsRepository(this)
        // 강제 종료 뒤 재부팅으로 여기가 먼저 뜰 수도 있어서, 앱을 열 때와 똑같이 봅니다.
        ForceStopCheck.discardFocusIfForceStopped(this)
        // 재부팅이나 시스템 정리로 타이머 알림만 사라진 경우 되살립니다.
        if (repository.preferences.first().pomodoro.isRunning) startFocusService()
        val sleepRepository = SleepRepository(this, repository)
        val healthStepsRepository = HealthStepsRepository(this, repository)
        val preferences = repository.preferences.stateIn(scope)
        val steps = StepTracker(this, repository).dailySteps()
            .stateIn(scope, SharingStarted.Eagerly, DaySteps(LocalDate.now(), 0))
        var lastSleepRefreshAt = 0L
        var lastHealthStepsRefreshAt = 0L
        var lastRecordAt = 0L
        // 이 서비스가 **잠긴 상태를 본 적이 있는지**. 서비스가 막 떠서 처음 본 게
        // 이미 열린 상태면 알리지 않습니다 — 재시작할 때마다 "열렸어요"가 뜨면 안 됩니다.
        var sawLocked = false
        var sawLockedOn: LocalDate? = null
        // 오늘 이미 권했는지 매초 저장소에 묻지 않으려는 기억. 진짜 기록은 저장소에 있습니다.
        var nudgedOn: LocalDate? = null
        val startedAt = System.currentTimeMillis()
        val usageReader = AppUsageReader(this)
        val foregroundTracker = ForegroundTracker(usageStats)
        // 잠금이 걸려 있던 시간. 1초마다 쌓아 두었다가 기록할 때 한꺼번에 씁니다.
        var lastTickAt = System.currentTimeMillis()
        var lastTickDate = LocalDate.now()
        var pendingLockedMs = 0L
        // 접근성 서비스가 켜져 있는지. 설정값을 매초 읽을 필요는 없어 몇 초마다 봅니다.
        var shortFormAccessOn = false
        var shortFormCheckedAt = 0L

        while (currentCoroutineContext().isActive) {
            val today = LocalDate.now()
            // 자정을 넘긴 직후에는 흐름이 어제 기준의 "오늘" 값을 들고 있습니다.
            // 그대로 쓰면 어제 집중 세션·수면으로 오늘 잠금이 풀립니다.
            val current = repository.freshForToday(preferences.value, today)
            val now = System.currentTimeMillis()

            // 수면은 Health Connect를 매초 읽을 수 없어 캐시를 주기적으로만 갱신합니다.
            if (current.settings.sleepEnabled && now - lastSleepRefreshAt > SLEEP_REFRESH_MS) {
                lastSleepRefreshAt = now
                sleepRepository.refresh()
            }

            // 삼성 헬스 등이 Health Connect에 남긴 걸음. 센서 값이 0인 기기에서도 걸음이
            // 늘도록 함께 읽습니다(권한을 준 경우에만 읽힘). 역시 주기적으로만 갱신합니다.
            if (current.settings.stepsEnabled && now - lastHealthStepsRefreshAt > HEALTH_STEPS_REFRESH_MS) {
                lastHealthStepsRefreshAt = now
                healthStepsRepository.refresh()
            }

            val stat = DailyStat(
                deviceUuid = current.settings.deviceUuid,
                accountId = current.settings.accountId,
                date = today,
                // 걸음도 같습니다 — 자정 직후 아직 다시 계산되지 않은 값은 어제 것이라
                // 버립니다. 전에는 이 값이 오늘 기록에 남아(같은 날은 큰 값을 남기므로)
                // 하루 종일 어제 걸음으로 잠금이 풀려 있었습니다.
                steps = combinedSteps(
                    sensorSteps = steps.value.takeIf { it.date == today }?.steps ?: 0,
                    healthSteps = current.healthStepsToday,
                    // 막 떠서 센서 값이 오기 전에는 0입니다. 기록해 둔 걸음에서 이어 갑니다.
                    recordedToday = current.recordedSteps(today),
                ),
                sleepMinutes = current.sleepMinutesToday,
                pomodoroSessions = current.pomodoro.sessionsToday,
            )

            // 끝난 집중 세션을 여기서도 집계합니다. 타이머 알림 서비스가 떠 있지 않으면
            // (재부팅 뒤, 시스템이 정리한 뒤) 아무도 세션을 끝내지 않아서 **집중 잠금이
            // 영영 풀리지 않았습니다.** 보통은 알림 서비스가 먼저 끝내도록 몇 초
            // 늦게 보고, 여기서 집계했으면 완료 알림도 여기서 보냅니다.
            val focusEndsAt = current.pomodoro.endsAt
            if (focusEndsAt != null && now - focusEndsAt > FOCUS_COMPLETE_GRACE_MS) {
                repository.completePomodoroSession()?.let {
                    FocusDoneNotifier.notify(this, current.settings, sessionsToday = it)
                }
            }

            // 하루 기록을 여기서도 남깁니다.
            //
            // 전에는 화면이 열릴 때만 남겼습니다. 그래서 **하루 종일 앱을 한 번도
            // 열지 않으면 그날 걸음이 기록되지 않고**, 자정에 걸음 기준점이 새로
            // 잡히면서 영구히 사라졌습니다 — 통계에 0보로 남고 연속 달성도 끊겼습니다.
            // 자정을 정확히 집어낼 방법이 없으니 주기적으로 덮어씁니다. 값이 그대로면
            // recordDay 가 쓰지 않습니다.
            // 지금 잠금이 걸려 있는지 — 아래 잠금 화면을 띄우는 규칙과 같습니다.
            val lockingNow = current.settings.blockedAppIds.isNotEmpty() &&
                (
                    current.pomodoro.isRunning ||
                        (!current.temporaryAllow.isActive() && !UnlockEvaluator.isUnlocked(current.settings, stat))
                    )
            if (stat.date != lastTickDate) {
                // 자정을 넘었습니다. 어제 몫을 어제로 적고 새로 셉니다.
                repository.addLockedSeconds(lastTickDate, pendingLockedMs / 1000)
                pendingLockedMs = 0L
                lastTickDate = stat.date
            } else if (lockingNow) {
                // 도즈 등으로 루프가 오래 멈췄다 깨어나도 그사이 잠금은 걸려 있었습니다.
                // 다만 기기가 꺼져 있던 시간까지 세지 않도록 한 번에 더하는 양을 묶어 둡니다.
                pendingLockedMs += (now - lastTickAt).coerceIn(0L, MAX_LOCK_TICK_MS)
            }
            lastTickAt = now

            if (now - lastRecordAt > RECORD_INTERVAL_MS) {
                lastRecordAt = now
                val flushedSeconds = pendingLockedMs / 1000
                repository.addLockedSeconds(stat.date, flushedSeconds)
                pendingLockedMs -= flushedSeconds * 1000
                // 잠근 앱을 오늘 얼마나 썼는지 — 안드로이드 사용 기록에서 1분마다 읽습니다.
                val usage = usageReader.todayUsage(current.settings.blockedAppIds)
                repository.writeUsageToday(stat.date, usage)
                repository.recordDay(
                    stat.copy(
                        blockedUsageMinutes = (usage.values.sum() / 60_000L).toInt(),
                        lockedMinutes = ((current.lockedSecondsToday + flushedSeconds) / 60L).toInt(),
                    ),
                )
            }

            // 잠김 → 열림으로 바뀐 순간 한 번 알립니다. 걸음 목표를 채웠는지 알려고
            // 앱을 열어 볼 필요가 없게 합니다. 날짜가 바뀌면 다시 셉니다.
            // 집중 중에는 조건을 채웠어도 잠겨 있으니 "열렸어요"라고 하지 않습니다.
            // 세션이 끝나 실제로 열리는 순간 알립니다.
            val hasBlockedApps = current.settings.blockedAppIds.isNotEmpty()
            val unlockedNow = hasBlockedApps &&
                !current.pomodoro.isRunning &&
                UnlockEvaluator.isUnlocked(current.settings, stat)
            if (sawLockedOn != stat.date) {
                sawLocked = false
                sawLockedOn = stat.date
            }
            when {
                // 잠근 앱이 없으면 잠긴 것도 열린 것도 아닙니다. 전에는 이때를 "잠김"으로
                // 세어서, 조건을 이미 채운 날 앱을 처음 잠그면 곧바로 "해냈어요! 오늘은
                // 열어 둘게요"가 떴습니다 — 잠긴 적이 없는데 열렸다고 알린 셈입니다.
                !hasBlockedApps -> sawLocked = false
                !unlockedNow -> sawLocked = true
                sawLocked -> {
                    sawLocked = false
                    notifyUnlocked()
                }
            }

            // 저녁 산책 응원 — 하루 한 번, 저녁에 걸음만 모자라 잠겨 있을 때([shouldNudgeWalk]).
            // 잠긴 걸 알게 되는 건 보통 앱을 열었을 때라 이미 늦습니다. 아직 걸을
            // 시간이 남았을 때 한 번 알려 줍니다. 걸음 권한이 없으면 0보가 진짜인지
            // 알 수 없어 보내지 않습니다.
            if (nudgedOn != stat.date &&
                // 서비스가 막 떠서 센서가 첫 값을 주기 전에는 남은 걸음이 틀릴 수 있습니다.
                now - startedAt > NUDGE_WARMUP_MS &&
                shouldNudgeWalk(
                    settings = current.settings,
                    stat = stat,
                    focusing = current.pomodoro.isRunning,
                    hour = LocalTime.now().hour,
                ) &&
                // 걸음을 셀 수 없는 기기에서는 0보가 진짜가 아니라 권하지 않습니다.
                // 삼성 헬스 걸음이 들어오고 있으면 센서가 없어도 숫자는 진짜입니다.
                (
                    (hasActivityRecognitionPermission(this) && stepSensorState(this) == StepSensorState.Ok) ||
                        current.healthStepsToday > 0
                    )
            ) {
                nudgedOn = stat.date
                if (repository.claimWalkNudge(stat.date)) {
                    notifyEveningWalk(current.settings.stepGoal - stat.steps)
                }
            }

            // 고른 앱의 패키지 이름을 그대로 비교합니다. 예전에는 코드에 박아 둔
            // 네 개 중에서만 찾았기 때문에, 틱톡 라이트처럼 패키지가 다른 앱은
            // 골라도 걸리지 않았습니다.
            val foreground = foregroundTracker.poll(now)
            val foregroundBlocked = foreground?.packageName
                ?.takeIf { it in current.settings.blockedAppIds }

            // "쇼츠만" 막는 앱은 짧은 영상 화면일 때만 막습니다. 접근성 서비스가 꺼져
            // 있으면 그 화면을 알아볼 수 없으니 **앱 전체를 막습니다** — 꺼 두는 것으로
            // 잠금을 피할 수 없어야 합니다.
            if (now - shortFormCheckedAt > SHORT_FORM_ACCESS_CHECK_MS) {
                shortFormCheckedAt = now
                shortFormAccessOn = ShortFormAccess.isEnabled(this)
            }
            val shortFormOnly = foregroundBlocked != null &&
                foregroundBlocked in current.settings.shortFormOnly &&
                ShortFormTarget.of(foregroundBlocked) != null &&
                shortFormAccessOn
            val blockedPackage = when {
                foregroundBlocked == null -> null
                !shortFormOnly -> foregroundBlocked
                // 그 앱이 앞에 나온 뒤에 확인한 값만 믿습니다(ShortFormState 설명 참고).
                ShortFormState.isVisible(
                    foregroundBlocked,
                    since = foreground?.resumedAt ?: Long.MAX_VALUE,
                ) -> foregroundBlocked
                else -> null
            }

            // 집중 세션이 도는 동안에는 조건을 이미 채웠어도 잠급니다. 그러지 않으면
            // 타이머를 켜 둔 채 쇼츠를 봐도 "집중 1회"가 쌓여서, 집중 조건이 아무것도
            // 증명하지 못합니다. 같은 이유로 **5분 임시 허용도 집중 중에는 듣지 않습니다.**
            val focusing = current.pomodoro.isRunning
            if (blockedPackage == null) {
                shownForAppId = null
            } else if (!focusing && current.temporaryAllow.isActive()) {
                // 허용 중에는 표시 기록을 비워 둡니다.
                //
                // 전에는 이 기록이 그대로 남아서, **5분이 지나도 그 앱에 머물러
                // 있는 동안에는 잠금이 다시 뜨지 않았습니다** — 한 번 허용하면
                // 앱을 떠나지 않는 한 무제한으로 쓸 수 있었습니다.
                shownForAppId = null
            } else if (shownForAppId != blockedPackage) {
                if (focusing || !UnlockEvaluator.isUnlocked(current.settings, stat)) {
                    shownForAppId = blockedPackage
                    // 잠금이 걸리는 순간입니다. 집중 조건이 남아 있으면 세션을 저절로
                    // 시작합니다 — 잠금 화면에서 타이머를 찾아 누르게 하지 않습니다.
                    if (!focusing && repository.autoStartFocusIfNeeded()) startFocusService()
                    startActivity(LockActivity.intent(this, blockedPackage, shortForm = shortFormOnly))
                    repository.recordBlockedOpen(blockedPackage)
                }
            }
            delay(POLL_INTERVAL_MS)
        }
    }

    /**
     * 타이머 알림 서비스를 띄웁니다. 안드로이드 12+ 는 백그라운드에서 포그라운드
     * 서비스를 못 띄우게 할 수 있는데, 그래도 세션은 저장돼 있어 잠금과 집계는
     * 이 서비스가 합니다. 곧 뜨는 잠금 화면이 한 번 더 띄웁니다(LockActivity).
     */
    private fun startFocusService() {
        runCatching { PomodoroService.start(this) }
    }

    private fun notifyUnlocked() {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        manager.createNotificationChannel(
            NotificationChannel(
                UNLOCK_CHANNEL_ID,
                getString(R.string.unlock_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT,
            ),
        )
        val openApp = PendingIntent.getActivity(
            this,
            1,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE,
        )
        manager.notify(
            UNLOCK_NOTIFICATION_ID,
            Notification.Builder(this, UNLOCK_CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_steplock)
                .setSubText(getString(R.string.mascot_name))
                .setContentTitle(getString(R.string.unlock_notification_title))
                .setContentText(getString(R.string.unlock_notification_text))
                .setContentIntent(openApp)
                .setAutoCancel(true)
                .build(),
        )
    }

    private fun notifyEveningWalk(remainingSteps: Int) {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        manager.createNotificationChannel(
            NotificationChannel(
                NUDGE_CHANNEL_ID,
                getString(R.string.nudge_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT,
            ),
        )
        val text = getString(R.string.nudge_notification_text)
        manager.notify(
            NUDGE_NOTIFICATION_ID,
            Notification.Builder(this, NUDGE_CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_steplock)
                .setSubText(getString(R.string.mascot_name))
                .setContentTitle(
                    getString(R.string.nudge_notification_title, "%,d".format(remainingSteps)),
                )
                .setContentText(text)
                .setStyle(Notification.BigTextStyle().bigText(text))
                .setContentIntent(
                    PendingIntent.getActivity(
                        this,
                        2,
                        Intent(this, MainActivity::class.java),
                        PendingIntent.FLAG_IMMUTABLE,
                    ),
                )
                .setAutoCancel(true)
                .build(),
        )
    }

    private fun startWatchNotification() {
        val manager = getSystemService(NotificationManager::class.java)
        manager?.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                getString(R.string.watch_channel_name),
                NotificationManager.IMPORTANCE_LOW,
            ),
        )

        val openApp = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_steplock)
            .setSubText(getString(R.string.mascot_name))
            .setContentTitle(getString(R.string.watch_notification_title))
            .setContentText(getString(R.string.watch_notification_text))
            .setContentIntent(openApp)
            .setOngoing(true)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    companion object {
        private const val CHANNEL_ID = "steplock_watch"
        private const val NOTIFICATION_ID = 21
        private const val UNLOCK_CHANNEL_ID = "steplock_unlocked"
        private const val UNLOCK_NOTIFICATION_ID = 22
        private const val NUDGE_CHANNEL_ID = "steplock_nudge"
        private const val NUDGE_NOTIFICATION_ID = 23

        /** 서비스가 뜬 뒤 걸음 센서의 첫 값을 기다리는 시간. */
        private const val NUDGE_WARMUP_MS = 30_000L
        private const val POLL_INTERVAL_MS = 1_000L
        private const val SLEEP_REFRESH_MS = 10 * 60_000L

        /** 삼성 헬스는 걸음을 몇 분 간격으로 Health Connect에 넘겨서, 그보다 자주 읽어도 같은 값입니다. */
        private const val HEALTH_STEPS_REFRESH_MS = 2 * 60_000L
        private const val SHORT_FORM_ACCESS_CHECK_MS = 5_000L

        /** 끝난 세션을 타이머 알림 서비스가 먼저 집계하도록 기다리는 시간. */
        private const val FOCUS_COMPLETE_GRACE_MS = 5_000L

        /** 잠긴 시간을 한 번에 더하는 최대치. 루프가 이보다 오래 멈췄으면 기기가 꺼져 있던 것으로 봅니다. */
        private const val MAX_LOCK_TICK_MS = 5 * 60_000L

        /**
         * 하루 기록을 덮어쓰는 간격. 자정 직전 기록이 최대 이만큼 낡을 수 있어서,
         * 마지막 1분 걸음은 그날 몫으로 남지 않을 수 있습니다 — 한 시간에 60번
         * 쓰지 않으면서 잃는 양을 가장 줄이는 지점으로 1분을 골랐습니다.
         */
        private const val RECORD_INTERVAL_MS = 60_000L

        fun start(context: Context) {
            ContextCompat.startForegroundService(
                context,
                Intent(context, AppWatchService::class.java),
            )
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, AppWatchService::class.java))
        }
    }
}

/** 앞에 나온 앱과 그 시각. 짧은 영상 판단이 그 시각 이후의 값만 믿는 데 씁니다. */
private data class ForegroundApp(val packageName: String, val resumedAt: Long)

/**
 * 지금 앞에 있는 앱을 **기억해 두며** 따라갑니다.
 *
 * 전에는 매번 최근 10초의 사용 기록만 봐서, 앱을 연 지 10초가 지나면 "앞에 있는 앱
 * 없음"이 됐습니다. 앱 전체를 막을 때는 여는 순간에 잠금이 떠서 문제가 드러나지
 * 않았지만, 쇼츠만 막으려면 **유튜브를 연 지 한참 뒤 쇼츠로 들어가는 순간**을 잡아야
 * 합니다. 쇼츠는 같은 앱 안의 화면이라 사용 기록에 새 기록이 남지 않을 수 있어서,
 * 마지막으로 앞에 나온 앱을 다른 앱이 나올 때까지 들고 있습니다.
 */
private class ForegroundTracker(private val usageStats: UsageStatsManager) {
    private var current: ForegroundApp? = null
    private var lastEventAt = 0L

    fun poll(now: Long): ForegroundApp? {
        val events = usageStats.queryEvents(now - EVENT_WINDOW_MS, now)
        val event = UsageEvents.Event()
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            if (event.eventType != UsageEvents.Event.ACTIVITY_RESUMED) continue
            // 창이 겹쳐서 이미 본 기록은 건너뜁니다.
            if (event.timeStamp <= lastEventAt) continue
            lastEventAt = event.timeStamp
            // 같은 앱 안에서 화면만 바뀐 경우에는 처음 앞에 나온 시각을 유지합니다.
            if (current?.packageName != event.packageName) {
                current = ForegroundApp(event.packageName, event.timeStamp)
            }
        }
        return current
    }

    private companion object {
        const val EVENT_WINDOW_MS = 10_000L
    }
}
