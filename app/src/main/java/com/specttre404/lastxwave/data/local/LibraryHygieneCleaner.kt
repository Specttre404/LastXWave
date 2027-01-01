package com.specttre404.lastxwave.data.local

data class HygieneCrateEntry(
    val crateId: String,
    val entryKey: String,
    val title: String,
    val artist: String,
    val videoId: String? = null,
)

data class HygieneLocalFileCheck(
    val trackKey: String,
    val pathOrUri: String,
    val exists: Boolean,
)

data class HygieneDirFile(
    val path: String,
    val name: String,
    val sizeBytes: Long,
)

data class HygieneAuditReport(
    val duplicateEntries: List<HygieneCrateEntry>,
    val deadLocalLinks: List<HygieneLocalFileCheck>,
    val orphanedTempFiles: List<HygieneDirFile>,
) {
    val totalIssueCount: Int
        get() = duplicateEntries.size + deadLocalLinks.size + orphanedTempFiles.size

    val reclaimableBytes: Long
        get() = orphanedTempFiles.sumOf { it.sizeBytes.coerceAtLeast(0L) }
}

/**
 * Pure vault hygiene auditor detecting duplicate crate entries, broken local file paths,
 * and orphaned `.part`/`.tmp`/zero-byte download leftovers.
 */
object LibraryHygieneCleaner {

    fun scanLibraryHygiene(
        crateEntries: List<HygieneCrateEntry>,
        localFileChecks: List<HygieneLocalFileCheck>,
        downloadDirFiles: List<HygieneDirFile>,
    ): HygieneAuditReport {
        val seen = HashSet<String>()
        val duplicates = mutableListOf<HygieneCrateEntry>()
        crateEntries.forEach { entry ->
            val vid = entry.videoId?.trim()
            val dedupeKey = if (!vid.isNullOrEmpty()) {
                "${entry.crateId}|id:$vid"
            } else {
                "${entry.crateId}|t:${entry.artist.trim().lowercase()}|${entry.title.trim().lowercase()}"
            }
            if (!seen.add(dedupeKey)) {
                duplicates.add(entry)
            }
        }

        val deadLinks = localFileChecks.filter { !it.exists }

        val orphans = downloadDirFiles.filter { f ->
            val lower = f.name.lowercase()
            lower.endsWith(".part") || lower.endsWith(".tmp") || f.sizeBytes <= 0L
        }

        return HygieneAuditReport(
            duplicateEntries = duplicates,
            deadLocalLinks = deadLinks,
            orphanedTempFiles = orphans,
        )
    }
}
