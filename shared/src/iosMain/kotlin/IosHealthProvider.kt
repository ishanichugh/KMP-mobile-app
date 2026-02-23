package com.interview.kmpsteps

import kotlinx.datetime.Instant

// In a real implementation, this would use HealthKit via Kotlin/Native interop
class IosHealthProvider : HealthProvider {
    override val platform: Platform = Platform.IOS

    override suspend fun getSteps(startTime: Instant, endTime: Instant): List<HealthRecord> {
        // Stub for iOS HealthKit implementation
        return emptyList()
    }
}
