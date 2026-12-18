package com.steplock.app.data

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.time.TimeRangeFilter
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * Health Connect에 모인 **오늘 걸음**(삼성 헬스 · 구글 핏 · 워치 등이 보낸 것).
 *
 * 폰의 걸음 센서가 없거나, 있어도 제조사 절전 때문에 값을 내주지 않는 기기가 있습니다
 * (갤럭시에서 "걸어도 0보" 제보). 그런 기기도 삼성 헬스는 걸음을 세고 있는 경우가 많아,
 * 센서 값과 함께 이 값을 읽어 **더 큰 쪽**을 씁니다([combinedSteps]).
 *
 * 합계는 Health Connect의 집계(aggregate)로 읽습니다 — 폰과 워치가 같은 걸음을 각각
 * 기록해도 겹친 구간을 한 번만 셉니다. 읽은 값은 DataStore에 캐시합니다.
 */
class HealthStepsRepository(
    private val context: Context,
    private val settingsRepository: SettingsRepository,
) {
    val readPermission: String = HealthPermission.getReadPermission(StepsRecord::class)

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

    /** 성공하면 캐시를 갱신하고 읽은 걸음을 돌려줍니다. 권한이 없거나 실패하면 null. */
    suspend fun refresh(): Int? {
        if (!hasPermission()) return null
        val today = LocalDate.now()
        val dayStart = today.atStartOfDay(ZoneId.systemDefault()).toInstant()
        val steps = runCatching {
            HealthConnectClient.getOrCreate(context)
                .aggregate(
                    AggregateRequest(
                        metrics = setOf(StepsRecord.COUNT_TOTAL),
                        timeRangeFilter = TimeRangeFilter.between(dayStart, Instant.now()),
                    ),
                )[StepsRecord.COUNT_TOTAL]
                ?.coerceIn(0L, Int.MAX_VALUE.toLong())
                ?.toInt() ?: 0
        }.getOrNull() ?: return null
        settingsRepository.writeHealthSteps(today, steps)
        return steps
    }
}
