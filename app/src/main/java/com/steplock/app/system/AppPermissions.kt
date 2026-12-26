package com.steplock.app.system

import android.Manifest
import android.app.AppOpsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.os.Process
import android.provider.Settings
import androidx.annotation.StringRes
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.steplock.app.R
import com.steplock.app.data.hasActivityRecognitionPermission

/**
 * 잠금 감시에 필요한 권한은 세 가지입니다.
 * 걸음 수는 런타임 권한, 사용 정보 접근과 화면 위 표시는 설정 화면으로 보내야 합니다.
 */
object AppPermissions {

    fun hasUsageAccess(context: Context): Boolean {
        val appOps = context.getSystemService(AppOpsManager::class.java) ?: return false
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName,
            )
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName,
            )
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun hasOverlay(context: Context): Boolean = Settings.canDrawOverlays(context)

    /**
     * 배터리 최적화에서 빠져 있는지("제한 없음"). 빠져 있지 않으면 갤럭시 등에서 오래 안
     * 연 앱을 "절전 상태"로 재워 감시 서비스가 멈추고, 그동안 잠금도 걸음 세기도 멈춥니다.
     *
     * 확인만 하고 직접 요청하지는 않습니다 — 바로 묻는 대화상자는 별도 권한이 필요하고
     * 플레이 정책상 쓰임새가 제한됩니다. 대신 앱 정보 화면으로 보내 고르게 합니다.
     */
    fun isIgnoringBatteryOptimizations(context: Context): Boolean {
        val power = context.getSystemService(PowerManager::class.java) ?: return true
        return power.isIgnoringBatteryOptimizations(context.packageName)
    }

    /**
     * 알림 권한. Android 13 미만에서는 권한 자체가 없어 항상 허용으로 봅니다.
     *
     * 이걸 받지 않으면 감시 서비스와 집중 타이머 알림이 **보이지 않습니다.**
     * 서비스는 그대로 돌지만, 사용자는 감시가 켜져 있는지 알 방법이 없습니다.
     */
    fun hasNotifications(context: Context): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

    /**
     * 알림이 실제로 보이는 상태인지. [hasNotifications] 는 권한만 보지만, Android 12 이하에서는
     * 권한이 없어도 폰 설정에서 앱 알림을 끌 수 있어서 홈 안내는 이쪽을 씁니다.
     */
    fun areNotificationsOn(context: Context): Boolean =
        NotificationManagerCompat.from(context).areNotificationsEnabled()

    /** 스텝락의 알림 설정. 여기서 스위치 하나로 켤 수 있습니다. */
    fun notificationSettings(context: Context): Intent =
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    /**
     * 대화상자 하나로 함께 물을 수 있는 런타임 권한들.
     * Android 13 미만에서는 알림 권한이 없으므로 걸음 수만 남습니다.
     */
    fun runtimePermissions(): Array<String> =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            arrayOf(Manifest.permission.ACTIVITY_RECOGNITION, Manifest.permission.POST_NOTIFICATIONS)
        } else {
            arrayOf(Manifest.permission.ACTIVITY_RECOGNITION)
        }

    /**
     * 사용 정보 접근 설정. 패키지를 함께 넘기면 많은 기기(안드로이드 10+)에서 앱 목록을
     * 건너뛰고 **스텝락 스위치 화면으로 바로** 갑니다. 받아 주는 화면이 없는 기기면
     * 예전처럼 목록 화면을 엽니다 — 거기서는 "스텝락"을 찾아 눌러야 합니다.
     */
    fun usageAccessSettings(context: Context): Intent {
        val direct = Intent(
            Settings.ACTION_USAGE_ACCESS_SETTINGS,
            Uri.fromParts("package", context.packageName, null),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val resolves = direct.resolveActivity(context.packageManager) != null
        return if (resolves) {
            direct
        } else {
            Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun overlaySettings(context: Context): Intent = Intent(
        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
        Uri.fromParts("package", context.packageName, null),
    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    /**
     * 런타임 권한을 한 번 거절당한 뒤에는 다시 물어도 대화상자가 뜨지 않으므로,
     * 앱 정보 화면으로 보내 직접 켜게 합니다.
     */
    fun appDetailsSettings(context: Context): Intent = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.fromParts("package", context.packageName, null),
    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
}

/** 홈에서 "권한이 꺼졌어요" 경고를 띄울 때 어느 것이 빠졌는지 가리킵니다. */
enum class PermissionStep(@StringRes val ctaRes: Int) {
    ActivityRecognition(R.string.permission_cta_activity),
    UsageAccess(R.string.permission_cta_usage),
    Overlay(R.string.permission_cta_overlay),
    Ready(R.string.permission_cta_start),
}

fun nextPermissionStep(context: Context): PermissionStep = when {
    !hasActivityRecognitionPermission(context) -> PermissionStep.ActivityRecognition
    !AppPermissions.hasOverlay(context) -> PermissionStep.Overlay
    !AppPermissions.hasUsageAccess(context) -> PermissionStep.UsageAccess
    else -> PermissionStep.Ready
}

/**
 * 온보딩에 **한 화면으로 나열하는** 권한 묶음.
 *
 * 걸음 수와 알림은 런타임 권한이라 대화상자 **하나로 함께** 물을 수 있어서 한 줄로
 * 묶었습니다. 사용 정보 접근과 다른 앱 위에 표시는 안드로이드가 각각 다른 설정
 * 화면에서만 허용을 받게 해서, 세 줄을 한 번에 끝내는 방법은 없습니다 — 대신 세
 * 줄을 한 화면에 보여 주고 남은 개수를 알려 줍니다.
 */
enum class PermissionGroup(
    @StringRes val titleRes: Int,
    @StringRes val descRes: Int,
) {
    Runtime(R.string.permission_runtime_title, R.string.permission_runtime_desc),
    // 화면 위 표시를 먼저 받습니다. 이걸 받은 앱은 설정 화면에서 스스로 돌아올 수
    // 있어서(PermissionReturn), 다음 줄(사용 정보 접근)을 켜는 순간 앱으로 돌아옵니다.
    Overlay(R.string.permission_overlay_title, R.string.permission_overlay_desc),
    UsageAccess(R.string.permission_usage_title, R.string.permission_usage_desc),
    ;

    /** 설정 화면으로 나가야 하는 권한은 버튼 문구를 달리합니다. */
    val opensSettings: Boolean get() = this != Runtime
}

fun PermissionGroup.isGranted(context: Context): Boolean = when (this) {
    PermissionGroup.Runtime ->
        hasActivityRecognitionPermission(context) && AppPermissions.hasNotifications(context)
    PermissionGroup.UsageAccess -> AppPermissions.hasUsageAccess(context)
    PermissionGroup.Overlay -> AppPermissions.hasOverlay(context)
}

fun permissionStates(context: Context): Map<PermissionGroup, Boolean> =
    PermissionGroup.entries.associateWith { it.isGranted(context) }
