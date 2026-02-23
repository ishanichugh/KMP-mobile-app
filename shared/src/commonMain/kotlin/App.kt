package com.interview.kmpsteps

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.datetime.Instant

class SyncRecordsViewModel(
    private val syncService: StepSyncService,
    private val metadataStore: SyncMetadataStore,
    private val scope: CoroutineScope = CoroutineScope(Dispatchers.Default)
) {
    private val _uiState = MutableStateFlow<SyncUiState>(SyncUiState.Idle)
    val uiState: StateFlow<SyncUiState> = _uiState.asStateFlow()

    private val _records = MutableStateFlow<List<HealthRecord>>(emptyList())
    val records: StateFlow<List<HealthRecord>> = _records.asStateFlow()

    private val _lastSyncTime = MutableStateFlow<String>("Never")
    val lastSyncTime: StateFlow<String> = _lastSyncTime.asStateFlow()

    init {
        updateLastSyncLabel()
    }

    private fun updateLastSyncLabel() {
        scope.launch {
            val lastTime = metadataStore.getLastSyncTime()
            _lastSyncTime.value = lastTime?.toString() ?: "Never"
        }
    }

    fun loadPendingRecords() {
        scope.launch {
            _uiState.value = SyncUiState.Loading
            try {
                val pending = syncService.getPendingRecords()
                _records.value = pending
                _uiState.value = SyncUiState.Idle
            } catch (e: Exception) {
                _uiState.value = SyncUiState.Error(e.message ?: "Unknown error")
            }
        }
    }

    fun runSync() {
        scope.launch {
            _uiState.value = SyncUiState.Loading
            val result = syncService.syncSteps()
            result.onSuccess { response ->
                _uiState.value = SyncUiState.Success("Synced ${response.synced} records")
                updateLastSyncLabel()
                loadPendingRecords() // Refresh the list
            }.onFailure { error ->
                _uiState.value = SyncUiState.Error(error.message ?: "Sync failed")
            }
        }
    }
}

sealed class SyncUiState {
    object Idle : SyncUiState()
    object Loading : SyncUiState()
    data class Success(val message: String) : SyncUiState()
    data class Error(val message: String) : SyncUiState()
}

class InMemorySyncMetadataStore : SyncMetadataStore {
    private var lastSync: Instant? = null
    override suspend fun getLastSyncTime(): Instant? = lastSync
    override suspend fun saveLastSyncTime(time: Instant) {
        lastSync = time
    }
}
