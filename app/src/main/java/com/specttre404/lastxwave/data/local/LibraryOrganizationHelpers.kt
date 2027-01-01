package com.specttre404.lastxwave.data.local

/**
 * Pure collection helpers for Pinned Crates (capped at 4) and Home Feed shelf reordering.
 */
object LibraryOrganizationHelpers {

    const val MAX_PINNED_CRATES = 4

    fun togglePinnedCrate(
        current: List<String>,
        crateId: String,
        maxPinned: Int = MAX_PINNED_CRATES,
    ): List<String> {
        val cleanId = crateId.trim()
        if (cleanId.isEmpty()) return current
        val deduped = current.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        return if (cleanId in deduped) {
            deduped.filterNot { it == cleanId }
        } else {
            val safeCap = maxPinned.coerceAtLeast(1)
            if (deduped.size >= safeCap) {
                deduped.drop(deduped.size - safeCap + 1) + cleanId
            } else {
                deduped + cleanId
            }
        }
    }

    fun reorderSections(
        order: List<String>,
        fromIndex: Int,
        toIndex: Int,
    ): List<String> {
        if (order.isEmpty()) return order
        if (fromIndex !in order.indices || toIndex !in order.indices || fromIndex == toIndex) {
            return order
        }
        val mutable = order.toMutableList()
        val moved = mutable.removeAt(fromIndex)
        mutable.add(toIndex, moved)
        return mutable
    }

    fun encodeOrderList(items: List<String>): String =
        items.map { it.trim() }.filter { it.isNotEmpty() }.distinct().joinToString(",")

    fun decodeOrderList(raw: String?): List<String> =
        if (raw.isNullOrBlank()) emptyList()
        else raw.split(',').map { it.trim() }.filter { it.isNotEmpty() }.distinct()

    /**
     * Resolves a guaranteed non-empty, complete Feed shelf order.
     * Drops stale/unknown IDs, deduplicates, and appends any missing defaults so
     * a corrupt or partial `homeSectionOrder` can NEVER blank out the Start Page Feed.
     */
    fun resolveEffectiveFeedSectionOrder(
        savedOrder: List<String>,
        defaultOrder: List<String>,
    ): List<String> {
        if (defaultOrder.isEmpty()) return emptyList()
        val allowed = defaultOrder.toSet()
        val validSaved = savedOrder
            .map { it.trim() }
            .filter { it.isNotEmpty() && it in allowed }
            .distinct()
        if (validSaved.isEmpty()) return defaultOrder.distinct()
        val missing = defaultOrder.filterNot { it in validSaved }
        return validSaved + missing
    }
}
