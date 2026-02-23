package com.interview.kmpsteps

import kotlinx.datetime.Instant

interface SyncMetadataStore {
    suspend fun getLastSyncTime(): Instant?
    suspend fun saveLastSyncTime(time: Instant)
}
