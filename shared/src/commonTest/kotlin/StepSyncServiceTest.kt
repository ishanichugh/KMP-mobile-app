package com.interview.kmpsteps

import io.ktor.client.*
import io.ktor.client.engine.mock.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.Instant
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class StepSyncServiceTest {

    private val json = Json { ignoreUnknownKeys = true }

    class MockHealthProvider(override val platform: Platform) : HealthProvider {
        var recordsToReturn = listOf<HealthRecord>()
        override suspend fun getSteps(startTime: Instant, endTime: Instant): List<HealthRecord> = recordsToReturn
    }

    class InMemoryMetadataStore : SyncMetadataStore {
        var lastSyncTime: Instant? = null
        override suspend fun getLastSyncTime(): Instant? = lastSyncTime
        override suspend fun saveLastSyncTime(time: Instant) {
            lastSyncTime = time
        }
    }

    @Test
    fun testSuccessfulSync() = runTest {
        val mockEngine = MockEngine { request ->
            respond(
                content = Json.encodeToString(SyncResponse(2, 0, 2)),
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "application/json")
            )
        }

        val httpClient = HttpClient(mockEngine) {
            install(ContentNegotiation) {
                json(json)
            }
        }

        val apiClient = HealthApiClient(httpClient, "https://test.com", "test-key")
        val provider = MockHealthProvider(Platform.ANDROID)
        val metadataStore = InMemoryMetadataStore()
        
        provider.recordsToReturn = listOf(
            HealthRecord("id1", Platform.ANDROID, "steps", 100, "count", "2024-01-01T10:00:00Z", "2024-01-01T11:00:00Z", "source", "sid"),
            HealthRecord("id2", Platform.ANDROID, "steps", 200, "count", "2024-01-01T11:00:00Z", "2024-01-01T12:00:00Z", "source", "sid")
        )

        val service = StepSyncService(provider, apiClient, metadataStore)
        val result = service.syncSteps()

        assertTrue(result.isSuccess)
        assertEquals(2, result.getOrNull()?.synced)
        assertEquals(Instant.parse("2024-01-01T12:00:00Z"), metadataStore.lastSyncTime)
    }

    @Test
    fun testEmptySync() = runTest {
        val apiClient = HealthApiClient(HttpClient(MockEngine { respond("") }), "https://test.com", "test-key")
        val provider = MockHealthProvider(Platform.ANDROID)
        val metadataStore = InMemoryMetadataStore()
        
        provider.recordsToReturn = emptyList()

        val service = StepSyncService(provider, apiClient, metadataStore)
        val result = service.syncSteps()

        assertTrue(result.isSuccess)
        assertEquals(0, result.getOrNull()?.synced)
        // Should not update metadata store if no records were found or if implementation decides so.
        // In my current StepSyncService, it doesn't update if records are empty.
    }
}
