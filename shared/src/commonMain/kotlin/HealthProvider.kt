package com.interview.kmpsteps

import kotlinx.datetime.Instant

interface HealthProvider {
    val platform: Platform
    suspend fun getSteps(startTime: Instant, endTime: Instant): List<HealthRecord>
}
