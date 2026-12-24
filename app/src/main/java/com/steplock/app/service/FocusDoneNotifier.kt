package com.steplock.app.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import com.steplock.app.MainActivity
import com.steplock.app.R
import com.steplock.app.data.LockSettings
import com.steplock.app.data.focusSessionsLeft

/**
 * "집중 한 번 끝!" 알림. 세션을 **집계한 쪽**이 부릅니다
 * ([com.steplock.app.data.SettingsRepository.completePomodoroSession]).
 *
 * 남은 시간을 보여 주는 타이머 알림과 채널이 다릅니다. 그쪽은 25분 내내 떠 있어 조용해야
 * 하고, 이쪽은 폰을 내려놓은 사람에게 끝났다고 알려야 해서 소리가 납니다. 전에는 같은
 * 채널이라 소리 없이 떠서, 끝난 줄 모르고 계속 기다리게 했습니다.
 */
object FocusDoneNotifier {

    private const val CHANNEL_ID = "steplock_focus_done"
    private const val NOTIFICATION_ID = 32

    fun notify(context: Context, settings: LockSettings, sessionsToday: Int) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.focus_done_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT,
            ),
        )
        val left = focusSessionsLeft(settings, sessionsToday)
        val text = when {
            left == null -> context.getString(R.string.pomodoro_notification_done_text)
            left > 0 -> context.getString(R.string.pomodoro_notification_done_left, left)
            else -> context.getString(R.string.pomodoro_notification_done_goal)
        }
        // 누르면 홈이 아니라 타이머로 — 다음 세션을 바로 시작할 수 있는 곳입니다.
        val openFocus = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID,
            MainActivity.openFocusIntent(context),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        manager.notify(
            NOTIFICATION_ID,
            Notification.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_steplock)
                .setSubText(context.getString(R.string.mascot_name))
                .setContentTitle(context.getString(R.string.pomodoro_notification_done_title))
                .setContentText(text)
                .setStyle(Notification.BigTextStyle().bigText(text))
                .setContentIntent(openFocus)
                .setAutoCancel(true)
                .build(),
        )
    }
}
