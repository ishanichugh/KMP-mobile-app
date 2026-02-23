package com.interview.kmpsteps

import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import kotlinx.serialization.json.Json

class HealthApiClient(
    private val httpClient: HttpClient,
    private val baseUrl: String,
    private val apiKey: String
) {
    suspend fun verifyToken(): Result<UserInfo> = runCatching {
        val response = httpClient.get("$baseUrl/api/mobile/verify") {
            header("x-api-key", apiKey)
        }
        if (response.status.isSuccess()) {
            response.body()
        } else {
            val errorBody = response.bodyAsText()
            throw Exception("Verify failed: ${response.status} - $errorBody")
        }
    }

    suspend fun syncData(request: SyncRequest): Result<SyncResponse> = runCatching {
        val response = httpClient.post("$baseUrl/api/mobile/health-data/sync") {
            header("x-api-key", apiKey)
            contentType(ContentType.Application.Json)
            setBody(request)
        }
        if (response.status.isSuccess()) {
            response.body()
        } else {
            val errorBody = response.bodyAsText()
            throw Exception("Sync failed: ${response.status} - $errorBody")
        }
    }

    private suspend fun HttpResponse.bodyAsText(): String {
        return try {
            this.body<ErrorResponse>().error
        } catch (e: Exception) {
            "Unknown error"
        }
    }

    companion object {
        fun createDefault(apiKey: String, baseUrl: String): HealthApiClient {
            return HealthApiClient(
                httpClient = HttpClient {
                    install(ContentNegotiation) {
                        json(Json {
                            ignoreUnknownKeys = true
                            prettyPrint = true
                            isLenient = true
                        })
                    }
                },
                baseUrl = baseUrl,
                apiKey = apiKey
            )
        }
    }
}
