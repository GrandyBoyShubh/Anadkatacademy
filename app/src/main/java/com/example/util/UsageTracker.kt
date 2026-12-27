package com.example.util

import com.example.data.FeatureRepository
import com.example.data.UserProfile
import java.util.concurrent.ConcurrentHashMap

/**
 * Lightweight, throttled usage logger to keep Firestore Spark write quotas low
 * while still powering the Admin Usage Monitoring Dashboard.
 */
object UsageTracker {
    private const val MIN_REPEAT_MS = 60_000L
    private val lastEventTimes = ConcurrentHashMap<String, Long>()

    suspend fun log(
        featureRepo: FeatureRepository,
        profile: UserProfile,
        featureKey: String,
        actionLabel: String
    ) {
        if (profile.uid.isBlank()) return
        val cacheKey = "${profile.uid}:$featureKey"
        val now = System.currentTimeMillis()
        val last = lastEventTimes[cacheKey] ?: 0L
        if (now - last < MIN_REPEAT_MS) return
        lastEventTimes[cacheKey] = now
        featureRepo.logUsageEvent(
            profile = profile,
            featureKey = featureKey,
            actionLabel = actionLabel
        )
    }
}
