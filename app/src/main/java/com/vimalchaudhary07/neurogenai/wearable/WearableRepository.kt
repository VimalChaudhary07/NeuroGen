package com.vimalchaudhary07.neurogenai.wearable

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.OxygenSaturationRecord
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Instant
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

@Singleton
class WearableRepository @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    // LazyThreadSafetyMode.NONE: WearableViewModel calls this from a single coroutine only.
    // The default SYNCHRONIZED mode was causing spurious monitor contention logged as
    // "Long monitor contention with owner arch_disk_io_0" — unnecessary overhead.
    private val client: HealthConnectClient? by lazy(LazyThreadSafetyMode.NONE) {
        try {
            if (HealthConnectClient.getSdkStatus(context) == HealthConnectClient.SDK_AVAILABLE) {
                HealthConnectClient.getOrCreate(context)
            } else {
                null
            }
        } catch (e: Exception) {
            null
        }
    }


    fun isAvailable(): Boolean =
        try {
            HealthConnectClient.getSdkStatus(context) == HealthConnectClient.SDK_AVAILABLE
        } catch (e: Exception) {
            false
        }

    suspend fun getLatestHeartRate(): Int? {
        val c = client ?: return null
        return try {
            val end = Instant.now()
            val start = end.minus(1, ChronoUnit.HOURS)
            val response = c.readRecords(
                ReadRecordsRequest(
                    recordType = HeartRateRecord::class,
                    timeRangeFilter = TimeRangeFilter.between(start, end),
                ),
            )
            response.records.lastOrNull()?.samples?.lastOrNull()?.beatsPerMinute?.toInt()
        } catch (e: Exception) {
            null
        }
    }

    suspend fun getTodaySteps(): Int {
        val c = client ?: return 0
        return try {
            val end = Instant.now()
            val start = end.truncatedTo(ChronoUnit.DAYS)
            val response = c.readRecords(
                ReadRecordsRequest(
                    recordType = StepsRecord::class,
                    timeRangeFilter = TimeRangeFilter.between(start, end),
                ),
            )
            response.records.sumOf { it.count }.toInt()
        } catch (e: Exception) {
            0
        }
    }

    suspend fun getLatestSpO2(): Float? {
        val c = client ?: return null
        return try {
            val end = Instant.now()
            val start = end.minus(6, ChronoUnit.HOURS)
            val response = c.readRecords(
                ReadRecordsRequest(
                    recordType = OxygenSaturationRecord::class,
                    timeRangeFilter = TimeRangeFilter.between(start, end),
                ),
            )
            response.records.lastOrNull()?.percentage?.value?.toFloat()
        } catch (e: Exception) {
            null
        }
    }

    suspend fun getLastNightSleepHours(): Float? {
        val c = client ?: return null
        return try {
            val end = Instant.now()
            val start = end.minus(1, ChronoUnit.DAYS)
            val response = c.readRecords(
                ReadRecordsRequest(
                    recordType = SleepSessionRecord::class,
                    timeRangeFilter = TimeRangeFilter.between(start, end),
                ),
            )
            val totalMs = response.records.sumOf {
                it.endTime.toEpochMilli() - it.startTime.toEpochMilli()
            }
            if (totalMs > 0) totalMs.toFloat() / 3_600_000f else null
        } catch (e: Exception) {
            null
        }
    }

    fun observeWearableData(): Flow<WearableSnapshot> = flow {
        val heartRate = getLatestHeartRate()
        val steps = getTodaySteps()
        val spO2 = getLatestSpO2()
        val sleep = getLastNightSleepHours()
        emit(
            WearableSnapshot(
                heartRateBpm = heartRate,
                stepCount = steps,
                spO2Percent = spO2,
                sleepHours = sleep,
                isConnected = heartRate != null || steps > 0,
            ),
        )
    }
}

data class WearableSnapshot(
    val heartRateBpm: Int? = null,
    val stepCount: Int = 0,
    val spO2Percent: Float? = null,
    val sleepHours: Float? = null,
    val stressScore: Int? = null,
    val isConnected: Boolean = false,
)
