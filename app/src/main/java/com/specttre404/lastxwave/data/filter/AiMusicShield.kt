package com.specttre404.lastxwave.data.filter

import android.content.Context
import com.specttre404.lastxwave.data.local.SettingsPreferences
import dagger.Lazy
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import javax.inject.Inject
import javax.inject.Singleton

enum class AiFilterVerdict {
    ALLOWED,
    BLOCKED_CONFIRMED_AI_ARTIST,
    BLOCKED_AI_CHANNEL_ID,
    BLOCKED_USER_RULE,
    BLOCKED_AI_METADATA_HEURISTIC,
}

data class AiShieldVerdict(
    val isFlagged: Boolean,
    val reason: String? = null,
    val matchedRule: String? = null,
)

data class QuarantinedTrackEntry(
    val artistName: String,
    val trackTitle: String,
    val matchedRule: String,
    val timestampMs: Long,
)

@Singleton
class AiMusicShield @Inject constructor(
    @ApplicationContext private val context: Context,
    private val okHttpClient: Lazy<OkHttpClient>,
    private val settingsPreferences: SettingsPreferences,
    private val applicationScope: CoroutineScope,
) {
    private val _isEnabled = MutableStateFlow(true)
    val isEnabled: StateFlow<Boolean> = _isEnabled.asStateFlow()

    private val _filterSearchResults = MutableStateFlow(true)
    val filterSearchResults: StateFlow<Boolean> = _filterSearchResults.asStateFlow()

    private val _knownAiArtistCount = MutableStateFlow(0)
    val knownAiArtistCount: StateFlow<Int> = _knownAiArtistCount.asStateFlow()

    private val _knownAiChannelCount = MutableStateFlow(0)
    val knownAiChannelCount: StateFlow<Int> = _knownAiChannelCount.asStateFlow()

    private val sessionBlockedCounter = AtomicInteger(0)
    private val _sessionBlockedCount = MutableStateFlow(0)
    val sessionBlockedCount: StateFlow<Int> = _sessionBlockedCount.asStateFlow()

    private val _lastSyncEpochMs = MutableStateFlow(0L)
    val lastSyncEpochMs: StateFlow<Long> = _lastSyncEpochMs.asStateFlow()

    private val communityAiArtists = ConcurrentHashMap.newKeySet<String>()
    private val communityAiChannels = ConcurrentHashMap.newKeySet<String>()
    private val userBlockedArtists = ConcurrentHashMap.newKeySet<String>()
    private val whitelistedArtists = ConcurrentHashMap.newKeySet<String>()

    private val artistsFile by lazy { File(context.filesDir, "ai_shield_artists.txt") }
    private val channelsFile by lazy { File(context.filesDir, "ai_shield_channels.txt") }
    private val lastSyncFile by lazy { File(context.filesDir, "ai_shield_last_sync.txt") }

    init {
        loadEmbeddedSeeds()
        applicationScope.launch(Dispatchers.IO) {
            loadLocalCaches()
        }
        applicationScope.launch(Dispatchers.IO) {
            settingsPreferences.settings.collect { misc ->
                _isEnabled.value = misc.aiMusicShieldEnabled
                _filterSearchResults.value = misc.aiShieldStrictSearch

                userBlockedArtists.clear()
                misc.aiBlockedArtists.forEach { raw ->
                    val norm = normalizeName(raw)
                    if (norm.isNotBlank()) userBlockedArtists.add(norm)
                    if (raw.startsWith("UC") && raw.length >= 20) userBlockedArtists.add(raw.trim())
                }

                whitelistedArtists.clear()
                misc.aiWhitelistedArtists.forEach { raw ->
                    val norm = normalizeName(raw)
                    if (norm.isNotBlank()) whitelistedArtists.add(norm)
                }
            }
        }
        applicationScope.launch(Dispatchers.IO) {
            com.specttre404.lastxwave.util.runCatchingCancellable { syncCommunityBlocklists(force = false) }
        }
    }

    private fun loadEmbeddedSeeds() {
        val seeds = listOf(
            "the velvet sundown", "ghostwriter", "ghostwriter977", "boomy ai", "boomy", "suno ai", "suno", "udio ai", "udio",
            "riffusion", "mubert", "aiva", "soundraw", "loudly ai", "beatoven", "musicgen", "ai music", "ai covers", "ai vocals",
            "ai generated", "breaking rust", "aventhis", "neural beats", "synthetic soundscapes", "ai metalhead",
            "blandino ai", "ai lo-fi", "virtual vocalist", "ai idol",
        )
        for (seed in seeds) {
            communityAiArtists.add(normalizeName(seed))
        }
        _knownAiArtistCount.value = communityAiArtists.size
    }

    private fun loadLocalCaches() {
        val _ = runCatching {
            if (artistsFile.exists()) {
                artistsFile.readLines().forEach { line ->
                    val norm = normalizeName(line)
                    if (norm.isNotBlank()) communityAiArtists.add(norm)
                }
            }
            if (channelsFile.exists()) {
                channelsFile.readLines().forEach { line ->
                    val trimmed = line.trim()
                    if (trimmed.startsWith("UC") && trimmed.length >= 20) communityAiChannels.add(trimmed)
                }
            }
            if (lastSyncFile.exists()) {
                _lastSyncEpochMs.value = lastSyncFile.readText().trim().toLongOrNull() ?: 0L
            }
            _knownAiArtistCount.value = communityAiArtists.size
            _knownAiChannelCount.value = communityAiChannels.size
        }
    }

    suspend fun syncCommunityBlocklists(force: Boolean = false): Result<Int> = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        if (!force && (now - _lastSyncEpochMs.value < 12 * 60 * 60 * 1000L)) {
            return@withContext Result.success(communityAiArtists.size)
        }

        try {
            val fetchedArtists = ConcurrentHashMap.newKeySet<String>()
            val fetchedChannels = ConcurrentHashMap.newKeySet<String>()

            // Feed 1: CennoxX/spotify-ai-blocker (SpotifyAiArtists.csv)
            val _ = runCatching {
                val req = Request.Builder()
                    .url("https://raw.githubusercontent.com/CennoxX/spotify-ai-blocker/refs/heads/main/SpotifyAiArtists.csv")
                    .header("User-Agent", "LastXWave/Android")
                    .build()
                okHttpClient.get().newCall(req).execute().use { res ->
                    if (res.isSuccessful) {
                        val csvText = res.body.string()
                        val parsed = parseCennoxCsv(csvText)
                        fetchedArtists.addAll(parsed)
                    }
                }
            }

            // Feed 2: flow-tube CDN manifest + snapshot
            val _ = runCatching {
                val manifestReq = Request.Builder()
                    .url("https://ailist.flow-tube.org/v1/aislist/manifest.json")
                    .header("User-Agent", "LastXWave/Android")
                    .build()
                val snapshotUrl = okHttpClient.get().newCall(manifestReq).execute().use { res ->
                    if (res.isSuccessful) {
                        parseFlowTubeManifestSnapshotUrl(res.body.string())
                    } else null
                }

                if (!snapshotUrl.isNullOrBlank()) {
                    val targetUrl = resolveFlowTubeSnapshotUrl(snapshotUrl)
                    val snapshotReq = Request.Builder()
                        .url(targetUrl)
                        .header("User-Agent", "LastXWave/Android")
                        .build()
                    okHttpClient.get().newCall(snapshotReq).execute().use { res ->
                        if (res.isSuccessful) {
                            val snapshotJson = res.body.string()
                            val (parsedArtists, parsedChannels) = parseFlowTubeSnapshot(snapshotJson)
                            fetchedArtists.addAll(parsedArtists)
                            fetchedChannels.addAll(parsedChannels)
                        }
                    }
                }
            }

            if (fetchedArtists.isNotEmpty() || fetchedChannels.isNotEmpty()) {
                communityAiArtists.addAll(fetchedArtists)
                communityAiChannels.addAll(fetchedChannels)

                val tempArtists = File(context.filesDir, "ai_shield_artists.tmp")
                tempArtists.writeText(communityAiArtists.joinToString("\n"))
                tempArtists.renameTo(artistsFile)

                val tempChannels = File(context.filesDir, "ai_shield_channels.tmp")
                tempChannels.writeText(communityAiChannels.joinToString("\n"))
                tempChannels.renameTo(channelsFile)

                _lastSyncEpochMs.value = now
                val _ = runCatching { lastSyncFile.writeText(now.toString()) }
                _knownAiArtistCount.value = communityAiArtists.size
                _knownAiChannelCount.value = communityAiChannels.size
            }

            Result.success(communityAiArtists.size)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun evaluate(
        title: String?,
        artist: String?,
        album: String? = null,
        channelId: String? = null,
        description: String? = null,
    ): AiFilterVerdict {
        val verdict = evaluateRules(
            enabled = _isEnabled.value,
            title = title,
            artist = artist,
            album = album,
            channelId = channelId,
            description = description,
            communityArtists = communityAiArtists,
            communityChannels = communityAiChannels,
            userBlocked = userBlockedArtists,
            whitelisted = whitelistedArtists,
        )
        if (verdict != AiFilterVerdict.ALLOWED) {
            _sessionBlockedCount.value = sessionBlockedCounter.incrementAndGet()
            _globalBlockedSlopCount.value = globalBlockedSlopCounter.incrementAndGet()
            recordQuarantinedTrack(
                artistName = artist.orEmpty().ifBlank { "Unknown Artist" },
                trackTitle = title.orEmpty().ifBlank { "Unknown Track" },
                matchedRule = verdict.name,
            )
        }
        return verdict
    }

    fun isAiTrack(title: String?, artist: String?, album: String? = null, channelId: String? = null, description: String? = null): Boolean {
        return evaluate(title, artist, album, channelId, description) != AiFilterVerdict.ALLOWED
    }

    fun evaluateTrack(
        title: String,
        artist: String,
        album: String? = null,
        durationMs: Long? = null,
    ): AiShieldVerdict {
        if (!_isEnabled.value) return AiShieldVerdict(isFlagged = false)

        val cleanArtist = artist.trim()
        val cleanTitle = title.trim()
        val cleanAlbum = album?.trim().orEmpty()

        if (cleanArtist.isNotBlank() && whitelistedArtists.contains(cleanArtist.lowercase())) {
            return AiShieldVerdict(isFlagged = false)
        }

        if (isAiTrack(cleanTitle, cleanArtist, cleanAlbum)) {
            return AiShieldVerdict(
                isFlagged = true,
                reason = "Synthetic/AI Track or Artist detected ($cleanArtist)",
                matchedRule = "BLOCKED_AI_SHIELD",
            )
        }

        return AiShieldVerdict(isFlagged = false)
    }

    fun importCustomBlocklistText(rawText: String): Int {
        if (rawText.isBlank()) return 0
        var added = 0
        val lines = rawText.lines()
        for (line in lines) {
            val trimmed = line.trim()
            if (trimmed.isBlank() || trimmed.startsWith("#") || trimmed.startsWith("//")) continue
            val clean = trimmed.removePrefix("-").removePrefix("*").trim()
            if (clean.isNotBlank() && !userBlockedArtists.contains(clean.lowercase())) {
                userBlockedArtists.add(clean.lowercase())
                applicationScope.launch(Dispatchers.IO) {
                    val _ = runCatching { settingsPreferences.addBlockedAiArtist(clean) }
                }
                added++
            }
        }
        if (added > 0) {
            _knownAiArtistCount.value = communityAiArtists.size + userBlockedArtists.size
        }
        return added
    }

    fun isAiArtist(artist: String?, channelId: String? = null): Boolean {
        if (!_isEnabled.value) return false
        val verdict = evaluateRules(
            enabled = true,
            title = null,
            artist = artist,
            album = null,
            channelId = channelId,
            description = null,
            communityArtists = communityAiArtists,
            communityChannels = communityAiChannels,
            userBlocked = userBlockedArtists,
            whitelisted = whitelistedArtists,
        )
        return verdict != AiFilterVerdict.ALLOWED
    }

    suspend fun blockArtistAsAi(artistName: String) = withContext(Dispatchers.IO) {
        val norm = normalizeName(artistName)
        if (norm.isNotBlank()) {
            userBlockedArtists.add(norm)
            if (artistName.startsWith("UC") && artistName.length >= 20) {
                userBlockedArtists.add(artistName.trim())
            }
            settingsPreferences.addBlockedAiArtist(artistName)
        }
    }

    suspend fun unblockAiArtist(artistName: String) = withContext(Dispatchers.IO) {
        val norm = normalizeName(artistName)
        if (norm.isNotBlank()) {
            userBlockedArtists.remove(norm)
            userBlockedArtists.remove(artistName.trim())
            settingsPreferences.removeBlockedAiArtist(artistName)
        }
    }

    suspend fun whitelistHumanArtist(artistName: String) = withContext(Dispatchers.IO) {
        val norm = normalizeName(artistName)
        if (norm.isNotBlank()) {
            whitelistedArtists.add(norm)
            settingsPreferences.addWhitelistedHumanArtist(artistName)
        }
    }

    suspend fun removeWhitelistedHumanArtist(artistName: String) = withContext(Dispatchers.IO) {
        val norm = normalizeName(artistName)
        if (norm.isNotBlank()) {
            whitelistedArtists.remove(norm)
            settingsPreferences.removeWhitelistedHumanArtist(artistName)
        }
    }

    suspend fun unghostAndWhitelistArtist(artistName: String) = withContext(Dispatchers.IO) {
        val norm = normalizeName(artistName)
        if (norm.isBlank()) return@withContext
        whitelistedArtists.add(norm)
        userBlockedArtists.remove(norm)
        removeQuarantinedByArtist(artistName)
        val _ = runCatching { settingsPreferences.removeBlockedAiArtist(artistName) }
        runCatching { settingsPreferences.addWhitelistedHumanArtist(artistName) }
    }

    val quarantinedTracks: StateFlow<List<QuarantinedTrackEntry>> get() = Companion.quarantinedTracks

    val blockedSlopCount: StateFlow<Int> get() = Companion.blockedSlopCount

    companion object {
        const val MAX_QUARANTINE_LOG = 50
        private val quarantineLock = Any()
        private val _quarantinedTracks = MutableStateFlow<List<QuarantinedTrackEntry>>(emptyList())
        val quarantinedTracks: StateFlow<List<QuarantinedTrackEntry>> = _quarantinedTracks.asStateFlow()

        fun recordQuarantinedTrack(
            artistName: String,
            trackTitle: String,
            matchedRule: String,
            timestampMs: Long = System.currentTimeMillis(),
        ) {
            val cleanArtist = artistName.trim().ifBlank { "Unknown Artist" }
            val cleanTitle = trackTitle.trim().ifBlank { "Unknown Track" }
            val dedupeKey = "${normalizeName(cleanArtist)}|${normalizeName(cleanTitle)}"
            val entry = QuarantinedTrackEntry(
                artistName = cleanArtist,
                trackTitle = cleanTitle,
                matchedRule = matchedRule.ifBlank { "BLOCKED_AI_RULE" },
                timestampMs = timestampMs,
            )
            synchronized(quarantineLock) {
                val filtered = _quarantinedTracks.value.filterNot {
                    "${normalizeName(it.artistName)}|${normalizeName(it.trackTitle)}" == dedupeKey
                }
                val next = buildList(MAX_QUARANTINE_LOG) {
                    add(entry)
                    val takeCount = (MAX_QUARANTINE_LOG - 1).coerceAtMost(filtered.size)
                    for (i in 0 until takeCount) add(filtered[i])
                }
                _quarantinedTracks.value = next
            }
        }

        fun removeQuarantinedByArtist(artistName: String) {
            val targetNorm = normalizeName(artistName)
            if (targetNorm.isBlank()) return
            synchronized(quarantineLock) {
                _quarantinedTracks.value = _quarantinedTracks.value.filterNot {
                    normalizeName(it.artistName) == targetNorm ||
                        extractArtistTokens(it.artistName).any { tok -> tok == targetNorm }
                }
            }
        }

        fun clearQuarantine() {
            synchronized(quarantineLock) {
                _quarantinedTracks.value = emptyList()
            }
        }

        private val globalBlockedSlopCounter = AtomicInteger(0)
        private val _globalBlockedSlopCount = MutableStateFlow(0)
        val blockedSlopCount: StateFlow<Int> = _globalBlockedSlopCount.asStateFlow()

        private val AI_METADATA_REGEX = Regex(
            """\b(ai[\s\-]?cover|ai[\s\-]?generated|generated\s+(by|with)\s+ai|made\s+with\s+(ai|suno|udio)|created\s+with\s+ai|suno(\s+ai)?|udio(\s+ai)?|riffusion|musicgen|boomy|mubert|aiva|stable\s+audio|ai[\s\-]?vocals?|ai[\s\-]?voice|ai[\s\-]?music|ai[\s\-]?remix|ai[\s\-]?version|ai[\s\-]?slop|altered\s+or\s+synthetic\s+content|synthetic\s+audio|100%\s+ai)\b""",
            RegexOption.IGNORE_CASE,
        )

        fun normalizeName(raw: String): String {
            return raw.lowercase(Locale.ROOT)
                .replace(Regex("[^\\p{L}\\p{M}\\p{N}\\s]"), "")
                .replace(Regex("\\s+"), " ")
                .trim()
        }

        fun extractArtistTokens(raw: String): List<String> {
            if (raw.isBlank()) return emptyList()
            val fullNormalized = normalizeName(raw)
            val splitSegments = raw.split(Regex("\\s*(?:feat\\.?|ft\\.?|&|•|;|\\bx\\b)\\s*", RegexOption.IGNORE_CASE))
                .map { normalizeName(it) }
                .filter { it.isNotBlank() }
            return (listOf(fullNormalized) + splitSegments).distinct().filter { it.isNotBlank() }
        }

        fun evaluateRules(
            enabled: Boolean,
            title: String?,
            artist: String?,
            album: String? = null,
            channelId: String? = null,
            description: String? = null,
            communityArtists: Set<String>,
            communityChannels: Set<String>,
            userBlocked: Set<String>,
            whitelisted: Set<String>,
        ): AiFilterVerdict {
            if (!enabled) return AiFilterVerdict.ALLOWED

            val rawArtist = artist.orEmpty()
            val normArtist = normalizeName(rawArtist)

            // Whitelist Check (Overrides all block layers)
            if (normArtist.isNotBlank() && (whitelisted.contains(normArtist) || extractArtistTokens(rawArtist).any { whitelisted.contains(it) })) {
                return AiFilterVerdict.ALLOWED
            }

            // Channel ID Check
            if (!channelId.isNullOrBlank() && (communityChannels.contains(channelId) || userBlocked.contains(channelId))) {
                return AiFilterVerdict.BLOCKED_AI_CHANNEL_ID
            }

            // Layer 2: User Blocklist
            if (normArtist.isNotBlank()) {
                val tokens = extractArtistTokens(rawArtist)
                if (userBlocked.contains(normArtist) || tokens.any { userBlocked.contains(it) }) {
                    return AiFilterVerdict.BLOCKED_USER_RULE
                }
            }

            // Layer 1: Community AI Database
            if (normArtist.isNotBlank()) {
                val tokens = extractArtistTokens(rawArtist)
                if (communityArtists.contains(normArtist) || tokens.any { communityArtists.contains(it) }) {
                    return AiFilterVerdict.BLOCKED_CONFIRMED_AI_ARTIST
                }
            }

            // Layer 3: Metadata & Disclosure Heuristics
            if (matchesAiHeuristic(title, artist, album, description)) {
                return AiFilterVerdict.BLOCKED_AI_METADATA_HEURISTIC
            }

            return AiFilterVerdict.ALLOWED
        }

        fun parseCennoxCsv(csvText: String): Set<String> {
            val result = mutableSetOf<String>()
            val lines = csvText.lines()
            for (line in lines) {
                val trimmed = line.trim()
                if (trimmed.isEmpty() || trimmed.startsWith("artist", ignoreCase = true) || trimmed.startsWith("name", ignoreCase = true)) continue
                val artistName = if (trimmed.startsWith("\"")) {
                    trimmed.substringAfter("\"").substringBefore("\"")
                } else {
                    trimmed.substringBefore(",")
                }
                val norm = normalizeName(artistName)
                if (norm.isNotBlank()) {
                    result.add(norm)
                }
            }
            return result
        }

        fun parseFlowTubeManifestSnapshotUrl(manifestJson: String): String? {
            if (manifestJson.isBlank()) return null
            return runCatching {
                val root = Json.parseToJsonElement(manifestJson).jsonObject
                root["snapshotUrl"]?.jsonPrimitive?.content
                    ?: root["snapshot_url"]?.jsonPrimitive?.content
                    ?: root["url"]?.jsonPrimitive?.content
                    ?: root["snapshot"]?.jsonPrimitive?.content
                    ?: root["file"]?.jsonPrimitive?.content
                    ?: root["path"]?.jsonPrimitive?.content
            }.getOrNull()
        }

        fun resolveFlowTubeSnapshotUrl(snapshotUrl: String): String {
            val trimmed = snapshotUrl.trim()
            if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
                return trimmed
            }
            if (trimmed.startsWith("/")) {
                return "https://ailist.flow-tube.org$trimmed"
            }
            return "https://ailist.flow-tube.org/v1/aislist/$trimmed"
        }

        fun parseFlowTubeSnapshot(snapshotJson: String): Pair<Set<String>, Set<String>> {
            if (snapshotJson.isBlank()) return Pair(emptySet(), emptySet())
            val artists = mutableSetOf<String>()
            val channels = mutableSetOf<String>()

            val _ = runCatching {
                val root = Json.parseToJsonElement(snapshotJson)
                if (root is kotlinx.serialization.json.JsonObject) {
                    root["ids"]?.jsonArray?.forEach {
                        val str = it.jsonPrimitive.content.trim()
                        if (str.startsWith("UC") && str.length >= 20) channels.add(str)
                    }
                    root["channels"]?.jsonArray?.forEach {
                        val str = it.jsonPrimitive.content.trim()
                        if (str.startsWith("UC") && str.length >= 20) channels.add(str)
                    }
                    root["handles"]?.jsonArray?.forEach {
                        val norm = normalizeName(it.jsonPrimitive.content.removePrefix("@"))
                        if (norm.isNotBlank()) artists.add(norm)
                    }
                    root["names"]?.jsonArray?.forEach {
                        val norm = normalizeName(it.jsonPrimitive.content)
                        if (norm.isNotBlank()) artists.add(norm)
                    }
                    root["artists"]?.jsonArray?.forEach {
                        val norm = normalizeName(it.jsonPrimitive.content)
                        if (norm.isNotBlank()) artists.add(norm)
                    }
                }
            }

            extractChannelIds(snapshotJson).forEach { channels.add(it) }
            return Pair(artists, channels)
        }

        fun extractChannelIds(rawText: String): Set<String> {
            val result = mutableSetOf<String>()
            val regex = Regex("""UC[a-zA-Z0-9_-]{22}""")
            regex.findAll(rawText).forEach { match ->
                result.add(match.value)
            }
            return result
        }

        fun matchesAiHeuristic(title: String?, artist: String?, album: String?, description: String?): Boolean {
            val combined = "${title.orEmpty()} ${artist.orEmpty()} ${album.orEmpty()} ${description.orEmpty()}"
            if (combined.isBlank()) return false
            return AI_METADATA_REGEX.containsMatchIn(combined)
        }
    }
}
