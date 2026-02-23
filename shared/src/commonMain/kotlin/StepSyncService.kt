package com.interview.kmpsteps

import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import kotlin.time.Duration.Companion.days

class StepSyncService(
    private val healthProvider: HealthProvider,
    private val apiClient: HealthApiClient,
    private val metadataStore: SyncMetadataStore,
    private val clock: Clock = Clock.System
) {
    suspend fun getPendingRecords(): List<HealthRecord> {
        val lastSyncTime = metadataStore.getLastSyncTime() ?: (clock.now() - 7.days)
        val now = clock.now()
        return healthProvider.getSteps(lastSyncTime, now)
    }

    suspend fun syncSteps(): Result<SyncResponse> = runCatching {
        val lastSyncTime = metadataStore.getLastSyncTime() ?: (clock.now() - 7.days)
        val now = clock.now()

        val records = healthProvider.getSteps(lastSyncTime, now)
        
        if (records.isEmpty()) {
            return SyncResponse(0, 0, 0)
        }

        val request = SyncRequest(
            platform = healthProvider.platform,
            records = records
        )

        val response = apiClient.syncData(request).getOrThrow()
        
        // Update the pointer to the latest record's end date or 'now'
        val latestRecordEnd = records.maxOfOrNull { Instant.parse(it.endDate) }
        val newSyncPoint = latestRecordEnd ?: now
        metadataStore.saveLastSyncTime(newSyncPoint)

        response
    }
}
