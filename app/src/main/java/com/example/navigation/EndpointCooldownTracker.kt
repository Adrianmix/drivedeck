package com.example.navigation

import java.util.concurrent.ConcurrentHashMap

/**
 * Tracks temporarily failing tile or routing endpoints so DriveDeck skips unreachable mirrors
 * immediately instead of waiting out full connect/read timeouts on every request.
 */
class EndpointCooldownTracker(
    private val defaultCooldownMs: Long = DEFAULT_COOLDOWN_MS,
    private val nowProvider: () -> Long = System::currentTimeMillis,
) {
    private val cooldownUntilMs = ConcurrentHashMap<String, Long>()

    fun recordFailure(endpointKey: String, cooldownMs: Long = defaultCooldownMs) {
        if (endpointKey.isBlank()) return
        cooldownUntilMs[endpointKey] = nowProvider() + cooldownMs.coerceAtLeast(1_000L)
    }

    fun recordSuccess(endpointKey: String) {
        cooldownUntilMs.remove(endpointKey)
    }

    fun isCoolingDown(endpointKey: String): Boolean {
        val until = cooldownUntilMs[endpointKey] ?: return false
        return if (nowProvider() < until) {
            true
        } else {
            cooldownUntilMs.remove(endpointKey)
            false
        }
    }

    /**
     * Returns endpoints ordered with healthy mirrors first. If every mirror is currently in
     * cooldown, falls back to the full list so requests never deadlock.
     */
    fun <T> prioritize(endpoints: List<T>, keyOf: (T) -> String): List<T> {
        if (endpoints.size <= 1) return endpoints
        val healthy = endpoints.filterNot { isCoolingDown(keyOf(it)) }
        return if (healthy.isNotEmpty()) healthy else endpoints
    }

    fun clear() {
        cooldownUntilMs.clear()
    }

    companion object {
        const val DEFAULT_COOLDOWN_MS = 2 * 60 * 1_000L
        const val RATE_LIMIT_COOLDOWN_MS = 60 * 1_000L
    }
}
