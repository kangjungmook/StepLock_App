package com.steplock.app.data

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * Health Connect에서 **오늘 끝난** 수면 세션을 읽어 분으로 합칩니다
 * ([sleepMinutesEndingToday] — 겹치는 세션은 한 번만 셉니다).
 * 읽은 값은 DataStore에 캐시해 감시 서비스가 매초 조회하지 않게 합니다.
 */
class SleepRepository(
    private val context: Context,
    private val settingsRepository: SettingsRepository,
) {
    val readPermission: String = HealthPermission.getReadPermission(SleepSessionRecord::class)

    fun isAvailable(): Boolean =
        HealthConnectClient.getSdkStatus(context) == HealthConnectClient.SDK_AVAILABLE

    suspend fun hasPermission(): Boolean {
        if (!isAvailable()) return false
        return runCatching {
            HealthConnectClient.getOrCreate(context)
                .permissionController
                .getGrantedPermissions()
                .contains(readPermission)
        }.getOrDefault(false)
    }

    /** 성공하면 캐시를 갱신하고 읽은 분을 돌려줍니다. 권한이 없으면 null. */
    suspend fun refresh(): Int? {
        if (!hasPermission()) return null
        val today = LocalDate.now()
        val now = Instant.now()
        val dayStart = today.atStartOfDay(ZoneId.systemDefault()).toInstant()
        // 어젯밤에 시작해 오늘 끝난 수면까지 받으려면 오늘 0시보다 앞에서부터 읽습니다.
        val windowStart = dayStart.minus(LOOK_BACK)

        val minutes = runCatching {
            HealthConnectClient.getOrCreate(context)
                .readRecords(
                    ReadRecordsRequest(
                        recordType = SleepSessionRecord::class,
                        timeRangeFilter = TimeRangeFilter.between(windowStart, now),
                    ),
                )
                .records
                .map { SleepInterval(it.startTime, it.endTime) }
                .let { sleepMinutesEndingToday(it, dayStart = dayStart, now = now, lookBack = LOOK_BACK) }
        }.getOrNull() ?: return null

        settingsRepository.writeSleepMinutes(today, minutes)
        return minutes
    }

    private companion object {
        /** 오늘 끝난 세션의 시작을 거슬러 인정하는 한도. */
        val LOOK_BACK: Duration = Duration.ofHours(24)
    }
}
