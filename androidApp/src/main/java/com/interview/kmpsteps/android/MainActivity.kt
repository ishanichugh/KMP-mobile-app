package com.interview.kmpsteps.android

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.health.connect.client.HealthConnectClient
import com.interview.kmpsteps.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Setup Dependencies
        val apiKey = "mb_test_interview_key_123"
        val baseUrl = "https://unameliorable-katheleen-dandyish.ngrok-free.dev"
        
        val healthClient = try { HealthConnectClient.getOrCreate(this) } catch (e: Exception) { null }
        val healthProvider = healthClient?.let { AndroidHealthProvider(it) } ?: object : HealthProvider {
            override val platform = Platform.ANDROID
            override suspend fun getSteps(startTime: kotlinx.datetime.Instant, endTime: kotlinx.datetime.Instant) = emptyList<HealthRecord>()
        }

        val apiClient = HealthApiClient.createDefault(apiKey, baseUrl)
        val metadataStore = InMemorySyncMetadataStore() 
        
        val syncService = StepSyncService(healthProvider, apiClient, metadataStore)
        val viewModel = SyncRecordsViewModel(syncService, metadataStore)

        setContent {
            MaterialTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    SyncScreen(viewModel)
                }
            }
        }
    }
}

@Composable
fun SyncScreen(viewModel: SyncRecordsViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    val records by viewModel.records.collectAsState()
    val lastSync by viewModel.lastSyncTime.collectAsState()

    Column(modifier = Modifier.padding(16.dp)) {
        Text(
            text = "KMP Step Sync",
            style = MaterialTheme.typography.headlineMedium
        )
        
        Text(text = "Last Sync: $lastSync", style = MaterialTheme.typography.bodySmall)
        
        Spacer(modifier = Modifier.height(16.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            Button(onClick = { viewModel.loadPendingRecords() }) {
                Text("Show Records")
            }
            Button(onClick = { viewModel.runSync() }) {
                Text("Run Sync")
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        when (val state = uiState) {
            is SyncUiState.Loading -> CircularProgressIndicator()
            is SyncUiState.Success -> Text("Status: ${state.message}", color = MaterialTheme.colorScheme.primary)
            is SyncUiState.Error -> Text("Error: ${state.message}", color = MaterialTheme.colorScheme.error)
            else -> Text("Status: Idle")
        }

        Spacer(modifier = Modifier.height(16.dp))
        
        Text("Pending Records:", style = MaterialTheme.typography.titleMedium)
        
        LazyColumn {
            items(records) { record ->
                Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Column(modifier = Modifier.padding(8.dp)) {
                        Text("Steps: ${record.value}")
                        Text("Time: ${record.startDate} - ${record.endDate}", style = MaterialTheme.typography.bodySmall)
                        Text("Source: ${record.sourceName}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}
