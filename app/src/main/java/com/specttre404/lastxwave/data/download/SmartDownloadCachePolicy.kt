package com.specttre404.lastxwave.data.download

data class CachedTrackEntry(
    val trackKey: String,
    val sizeBytes: Long,
    val lastAccessedMs: Long,
    val playCount: Int = 0,
    val isPinned: Boolean = false,
)

enum class SmartCacheVerdict(val allowed: Boolean, val reason: String) {
    ALLOWED(true, "Wi-Fi ready for background cache"),
    BLOCKED_METERED(false, "Paused — cellular/metered connection"),
    BLOCKED_NO_WIFI(false, "Paused — waiting for Wi-Fi"),
    BLOCKED_OFFLINE(false, "Offline mode active"),
}

/**
 * Pure deterministic Wi-Fi Smart Downloads policy:
 * - Hard user ceiling: 2 GB .. 32 GB
 * - Deterministic LRU eviction (never evicts pinned tracks)
 * - Strict metered/cellular pause by default
 */
object SmartDownloadCachePolicy {
    const val MIN_CEILING_GB = 2
    const val MAX_CEILING_GB = 32
    private const val BYTES_PER_GB = 1024L * 1024L * 1024L

    fun clampCeilingGb(gb: Int): Int = gb.coerceIn(MIN_CEILING_GB, MAX_CEILING_GB)

    fun ceilingBytes(gb: Int): Long = clampCeilingGb(gb) * BYTES_PER_GB

    fun canPrefetchNow(
        isWifi: Boolean,
        isMetered: Boolean,
        allowMetered: Boolean = false,
        isOfflineMode: Boolean = false,
    ): SmartCacheVerdict = when {
        isOfflineMode -> SmartCacheVerdict.BLOCKED_OFFLINE
        isMetered && !allowMetered -> SmartCacheVerdict.BLOCKED_METERED
        !isWifi && !allowMetered -> SmartCacheVerdict.BLOCKED_NO_WIFI
        else -> SmartCacheVerdict.ALLOWED
    }

    /**
     * Returns ordered list of unpinned track keys to evict (oldest lastAccessedMs first)
     * so cache usage fits within [maxBytes] after inserting [incomingBytes].
     */
    fun planLruEvictions(
        entries: List<CachedTrackEntry>,
        maxBytes: Long,
        incomingBytes: Long = 0L,
    ): List<String> {
        val safeMax = maxBytes.coerceAtLeast(0L)
        var used = entries.sumOf { it.sizeBytes.coerceAtLeast(0L) } + incomingBytes.coerceAtLeast(0L)
        if (used <= safeMax) return emptyList()

        val victims = mutableListOf<String>()
        val candidates = entries
            .filter { !it.isPinned }
            .sortedWith(compareBy<CachedTrackEntry> { it.lastAccessedMs }.thenBy { it.playCount })
        for (c in candidates) {
            if (used <= safeMax) break
            victims += c.trackKey
            used -= c.sizeBytes.coerceAtLeast(0L)
        }
        return victims
    }
}
