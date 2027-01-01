package com.specttre404.lastxwave.data.download

enum class DownloadGateVerdict(val allowed: Boolean, val algoReason: String) {
    ALLOWED(true, "Clear to stash"),
    BLOCKED_SOVEREIGN_OFFLINE(false, "Sovereign Offline locked — outbound blocked"),
    BLOCKED_CELLULAR(false, "Paused — waiting for Wi-Fi"),
    BLOCKED_LOW_BATTERY(false, "Paused — battery below 15% unplugged"),
}

/**
 * Pure download queue gate, network quality split & reorder helpers.
 */
object DownloadQueuePolicy {

    const val LOW_BATTERY_THRESHOLD_PCT = 15

    fun canStartDownloadNow(
        wifiOnly: Boolean,
        isWifi: Boolean,
        pauseLowBattery: Boolean,
        batteryPct: Int,
        isCharging: Boolean,
        isSovereignOffline: Boolean,
    ): DownloadGateVerdict = when {
        isSovereignOffline -> DownloadGateVerdict.BLOCKED_SOVEREIGN_OFFLINE
        wifiOnly && !isWifi -> DownloadGateVerdict.BLOCKED_CELLULAR
        pauseLowBattery && !isCharging && batteryPct in 0 until LOW_BATTERY_THRESHOLD_PCT ->
            DownloadGateVerdict.BLOCKED_LOW_BATTERY
        else -> DownloadGateVerdict.ALLOWED
    }

    fun resolveActiveStreamQuality(
        isWifi: Boolean,
        wifiQuality: String,
        cellularQuality: String,
    ): String = if (isWifi) wifiQuality.ifBlank { "LOSSLESS_MAX" } else cellularQuality.ifBlank { "OPUS_128K" }

    fun qualityPresetToInt(preset: String): Int = when (preset.uppercase()) {
        "LOSSLESS_MAX" -> 27
        "LOSSLESS_24_96" -> 7
        "LOSSLESS_CD" -> 6
        "HIGH_320K" -> 5
        else -> -1 // OPUS_128K / data saver
    }

    fun moveQueueItem(
        queue: List<String>,
        fromIndex: Int,
        toIndex: Int,
    ): List<String> {
        if (queue.isEmpty() || fromIndex !in queue.indices || toIndex !in queue.indices || fromIndex == toIndex) {
            return queue
        }
        val next = queue.toMutableList()
        val item = next.removeAt(fromIndex)
        next.add(toIndex, item)
        return next
    }
}
