package com.interview.kmpsteps

import kotlinx.serialization.Serializable

@Serializable
enum class Platform {
    IOS, ANDROID
}

@Serializable
data class HealthRecord(
    val platformId: String,
    val platform: Platform,
    val dataType: String = "steps",
    val value: Long,
    val unit: String = "count",
    val startDate: String, // ISO 8601
    val endDate: String,   // ISO 8601
    val sourceName: String,
    val sourceId: String
)

@Serializable
data class SyncRequest(
    val platform: Platform,
    val records: List<HealthRecord>,
    val deletedIds: List<String> = emptyList()
)

@Serializable
data class SyncResponse(
    val synced: Int,
    val deleted: Int,
    val totalReceived: Int
)

@Serializable
data class UserInfo(
    val userId: String,
    val email: String,
    val name: String
)

@Serializable
data class ErrorResponse(
    val error: String
)
