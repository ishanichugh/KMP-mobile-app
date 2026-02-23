package com.interview.kmpsteps

import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.time.TimeRangeFilter
import kotlinx.datetime.Instant
import kotlinx.datetime.toJavaInstant
import java.time.ZoneOffset

class AndroidHealthProvider(
    private val healthConnectClient: HealthConnectClient
) : HealthProvider {
    override val platform: Platform = Platform.ANDROID

    override suspend fun getSteps(startTime: Instant, endTime: Instant): List<HealthRecord> {
        return try {
            val response = healthConnectClient.readRecords(
                ReadRecordsRequest(
                    recordType = StepsRecord::class,
                    timeRangeFilter = TimeRangeFilter.between(
                        startTime.toJavaInstant(),
                        endTime.toJavaInstant()
                    )
                )
            )

            response.records.map { record ->
                HealthRecord(
                    platformId = record.metadata.id,
                    platform = Platform.ANDROID,
                    dataType = "steps",
                    value = record.count,
                    unit = "count",
                    startDate = record.startTime.atZone(ZoneOffset.UTC).toInstant().toString(),
                    endDate = record.endTime.atZone(ZoneOffset.UTC).toInstant().toString(),
                    sourceName = record.metadata.dataOrigin.packageName,
                    sourceId = record.metadata.dataOrigin.packageName
                )
            }
        } catch (e: Exception) {
            emptyList()
        }
    }
}
