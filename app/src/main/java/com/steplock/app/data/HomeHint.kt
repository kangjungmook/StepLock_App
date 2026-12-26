package com.steplock.app.data

import androidx.annotation.StringRes
import com.steplock.app.R

/** 고장은 아니지만 해 두면 좋은 일. 홈 위쪽에 한 번에 하나만 보입니다. */
enum class HomeHint(@StringRes val titleRes: Int, @StringRes val descRes: Int) {
    HealthSteps(R.string.home_hint_health_title, R.string.home_hint_health_desc),
    Battery(R.string.home_hint_battery_title, R.string.home_hint_battery_desc),
    Notifications(R.string.home_hint_notifications_title, R.string.home_hint_notifications_desc),
}

/**
 * 지금 보여 줄 안내. 잃는 것이 큰 순서입니다 — 걸음이 안 세이는 것, 잠금이 멈추는 것,
 * 그다음이 알림입니다(잠금은 그대로 되고 소식만 못 받습니다).
 *
 * 배터리와 알림은 잠근 앱이 있을 때만 권합니다. 막을 게 없으면 서비스가 잠들어도, 풀렸다는
 * 알림이 없어도 잃는 게 없습니다.
 */
fun homeHint(
    suggestHealthSteps: Boolean,
    batteryUnrestricted: Boolean,
    notificationsOn: Boolean,
    hasBlockedApps: Boolean,
): HomeHint? = when {
    suggestHealthSteps -> HomeHint.HealthSteps
    !hasBlockedApps -> null
    !batteryUnrestricted -> HomeHint.Battery
    !notificationsOn -> HomeHint.Notifications
    else -> null
}
