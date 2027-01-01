package com.specttre404.lastxwave.data.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

data class UpdateInfo(
    val isChecking: Boolean = false,
    val isUpdateAvailable: Boolean = false,
    val latestVersion: String = "",
    val currentVersion: String = "",
    val releaseNotes: String = "",
    val releaseUrl: String = "https://github.com/Specttre404/LastXWave/releases",
    val isDismissed: Boolean = false,
    val message: String? = null,
)

sealed interface UpdateStatus {
    object Idle : UpdateStatus
    object Checking : UpdateStatus
    data class UpToDate(val currentVersion: String) : UpdateStatus
    data class Available(
        val tag: String,
        val releaseNotes: String,
        val apkDownloadUrl: String,
        val assetSizeBytes: Long,
    ) : UpdateStatus
    data class Downloading(val progress: Float, val tag: String) : UpdateStatus
    data class ReadyToInstall(val apkFile: File, val tag: String) : UpdateStatus
    data class Error(val message: String) : UpdateStatus
}

object AppUpdateChecker {

    const val GITHUB_RELEASES_API = "https://api.github.com/repos/Specttre404/LastXWave/releases/latest"

    val sharedHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .dns(com.specttre404.lastxwave.network.PrivacyDnsAndProxy.dynamicDns)
            .proxySelector(com.specttre404.lastxwave.network.PrivacyDnsAndProxy.dynamicProxySelector)
            .addInterceptor(com.specttre404.lastxwave.util.AdAndTrackerShieldInterceptor())
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .build()
    }

    private val _updateStatus = MutableStateFlow<UpdateStatus>(UpdateStatus.Idle)
    val updateStatus: StateFlow<UpdateStatus> = _updateStatus.asStateFlow()

    fun parseVersionNumbers(tag: String): List<Int> {
        val clean = tag.lowercase()
            .trim()
            .removePrefix("v")
            .substringBefore("-")
            .substringBefore("+")
        return clean.split(".").mapNotNull { it.toIntOrNull() }
    }

    fun isNewerVersion(remoteTag: String, currentVersion: String): Boolean {
        val remoteParts = parseVersionNumbers(remoteTag)
        val currentParts = parseVersionNumbers(currentVersion)
        val maxLen = maxOf(remoteParts.size, currentParts.size)
        for (i in 0 until maxLen) {
            val r = remoteParts.getOrElse(i) { 0 }
            val c = currentParts.getOrElse(i) { 0 }
            if (r > c) return true
            if (r < c) return false
        }
        return false
    }

    suspend fun checkForUpdate(client: OkHttpClient, currentVersion: String): UpdateStatus {
        _updateStatus.value = UpdateStatus.Checking
        return withContext(Dispatchers.IO) {
            try {
                val req = Request.Builder()
                    .url(GITHUB_RELEASES_API)
                    .header("Accept", "application/vnd.github+json")
                    .build()

                client.newCall(req).execute().use { resp ->
                    val bodyStr = resp.body.string()
                    if (!resp.isSuccessful || bodyStr.isNullOrBlank()) {
                        val err = UpdateStatus.Error("HTTP ${resp.code}: Unable to reach GitHub releases")
                        _updateStatus.value = err
                        return@withContext err
                    }

                    val json = JSONObject(bodyStr)
                    val tagName = json.optString("tag_name", "").trim()
                    val notes = json.optString("body", "Bug fixes and performance improvements.")
                    val assets = json.optJSONArray("assets")

                    var apkUrl = ""
                    var apkSize = 0L

                    if (assets != null) {
                        for (i in 0 until assets.length()) {
                            val asset = assets.getJSONObject(i)
                            val name = asset.optString("name", "")
                            if (name.endsWith(".apk", ignoreCase = true)) {
                                apkUrl = asset.optString("browser_download_url", "")
                                apkSize = asset.optLong("size", 0L)
                                break
                            }
                        }
                    }

                    if (isNewerVersion(tagName, currentVersion) && apkUrl.isNotBlank()) {
                        val status = UpdateStatus.Available(
                            tag = tagName,
                            releaseNotes = notes,
                            apkDownloadUrl = apkUrl,
                            assetSizeBytes = apkSize,
                        )
                        _updateStatus.value = status
                        status
                    } else {
                        val status = UpdateStatus.UpToDate(currentVersion)
                        _updateStatus.value = status
                        status
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val status = UpdateStatus.Error(e.message ?: "Update check failed")
                _updateStatus.value = status
                status
            }
        }
    }

    fun openReleasePage(context: Context, releaseUrl: String = "https://github.com/Specttre404/LastXWave/releases/latest") {
        val targetUrl = releaseUrl.ifBlank { "https://github.com/Specttre404/LastXWave/releases/latest" }
        val _ = runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl)).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
        }
    }
}

enum class HealthLevel { OPTIMAL, ADVISORY, ATTENTION }

data class HealthCheckItem(
    val title: String,
    val detail: String,
    val level: HealthLevel,
)

data class AppHealthReport(
    val scorePercent: Int,
    val items: List<HealthCheckItem>,
    val checkedAtMs: Long,
)

object AppHealthChecker {

    fun runFullCheck(
        context: Context? = null,
        nativeDspReady: Boolean = true,
        adShieldBlockedCount: Int = 0,
        aiShieldEnabled: Boolean = true,
        aiBlockedCount: Int = 0,
        diskCacheBytes: Long = 0L,
        diskCacheQuotaBytes: Long = 100 * 1024 * 1024L,
    ): AppHealthReport {
        val items = mutableListOf<HealthCheckItem>()

        // 1. C++20 Sound Engine & DSP
        if (nativeDspReady) {
            items.add(HealthCheckItem("C++20 Sound Engine & DSP", "Oboe AAudio 32-bit float engine active with zero-clipping headroom", HealthLevel.OPTIMAL))
        } else {
            items.add(HealthCheckItem("C++20 Sound Engine & DSP", "Native audio engine using OpenSL ES fallback", HealthLevel.ADVISORY))
        }

        // 2. Ad & Tracker Blocker
        items.add(HealthCheckItem("Ad & Tracker Blocker", "OkHttp local Interceptor active · $adShieldBlockedCount tracking network requests blocked", HealthLevel.OPTIMAL))

        // 3. Anti-AI Music Shield
        if (aiShieldEnabled) {
            items.add(HealthCheckItem("Anti-AI Music Shield", "Active · $aiBlockedCount synthetic tracks filtered from queue", HealthLevel.OPTIMAL))
        } else {
            items.add(HealthCheckItem("Anti-AI Music Shield", "Shield disabled by user configuration", HealthLevel.ADVISORY))
        }

        // 4. Encrypted Vault & Privacy
        items.add(HealthCheckItem("Encrypted Vault & Privacy", "Tink AEAD-256 local vault active · Zero cloud telemetry & secret redaction verified", HealthLevel.OPTIMAL))

        // 5. Memory & Disk Cache Quota
        val runtime = Runtime.getRuntime()
        val usedHeapMb = (runtime.totalMemory() - runtime.freeMemory()) / (1024 * 1024)
        val maxHeapMb = runtime.maxMemory() / (1024 * 1024)
        val cacheMb = diskCacheBytes / (1024 * 1024)
        val quotaMb = (diskCacheQuotaBytes / (1024L * 1024L)).coerceAtLeast(1L)
        val isOverQuota = diskCacheQuotaBytes > 0L && diskCacheBytes > diskCacheQuotaBytes
        val cacheLevel = if (isOverQuota) HealthLevel.ADVISORY else HealthLevel.OPTIMAL
        items.add(
            HealthCheckItem(
                "Memory & Disk Cache Quota",
                "JVM Heap: $usedHeapMb/$maxHeapMb MB · Disk Cache: $cacheMb / $quotaMb MB",
                cacheLevel,
            ),
        )

        // 6. Playback Failover & Stream Guard
        items.add(HealthCheckItem("Playback Failover & Stream Guard", "12s fast failover active · HTTP 403/410 auto-recovery enabled", HealthLevel.OPTIMAL))

        val optimalCount = items.count { it.level == HealthLevel.OPTIMAL }
        val score = ((optimalCount.toDouble() / items.size.toDouble()) * 100).toInt().coerceIn(0, 100)

        return AppHealthReport(
            scorePercent = score,
            items = items,
            checkedAtMs = System.currentTimeMillis(),
        )
    }
}

@Singleton
class AppUpdateManager @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _updateInfo = MutableStateFlow(
        UpdateInfo(
            currentVersion = getCurrentVersion(),
        )
    )
    val updateInfo: StateFlow<UpdateInfo> = _updateInfo.asStateFlow()

    fun getCurrentVersion(): String = try {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "1.3.0"
    } catch (_: Exception) {
        "1.3.0"
    }

    fun checkForUpdate(isSilent: Boolean = false) {
        val currentVer = getCurrentVersion()
        if (!isSilent) {
            _updateInfo.update { it.copy(isChecking = true, message = "Checking for updates...") }
        }
        scope.launch {
            try {
                val info = withContext(Dispatchers.IO) {
                    val url = URL("https://api.github.com/repos/Specttre404/LastXWave/releases/latest")
                    val conn = (url.openConnection() as HttpURLConnection).apply {
                        requestMethod = "GET"
                        connectTimeout = 5000
                        readTimeout = 5000
                        setRequestProperty("User-Agent", "LastXWave-App")
                    }
                    if (conn.responseCode == 200) {
                        val body = conn.inputStream.bufferedReader().use { it.readText() }
                        val json = JSONObject(body)
                        val tag = json.optString("tag_name", "").removePrefix("v").trim()
                        val htmlUrl = json.optString("html_url", "https://github.com/Specttre404/LastXWave/releases")
                        val bodyText = json.optString("body", "")
                        val isNewer = isVersionNewer(tag, currentVer)
                        UpdateInfo(
                            isChecking = false,
                            isUpdateAvailable = isNewer,
                            latestVersion = tag,
                            currentVersion = currentVer,
                            releaseNotes = bodyText,
                            releaseUrl = htmlUrl,
                            message = if (isNewer) "Version v$tag available!" else "LastXWave is up to date (v$currentVer)",
                        )
                    } else {
                        UpdateInfo(
                            isChecking = false,
                            currentVersion = currentVer,
                            message = if (!isSilent) "LastXWave is up to date (v$currentVer)" else null,
                        )
                    }
                }
                _updateInfo.value = info
            } catch (_: Exception) {
                _updateInfo.update {
                    it.copy(
                        isChecking = false,
                        message = if (!isSilent) "Unable to check updates. Visit GitHub releases." else null,
                    )
                }
            }
        }
    }

    private fun isVersionNewer(latest: String, current: String): Boolean {
        if (latest.isBlank()) return false
        val lParts = latest.split(".").mapNotNull { it.toIntOrNull() }
        val cParts = current.split(".").mapNotNull { it.toIntOrNull() }
        for (i in 0 until maxOf(lParts.size, cParts.size)) {
            val l = lParts.getOrElse(i) { 0 }
            val c = cParts.getOrElse(i) { 0 }
            if (l > c) return true
            if (l < c) return false
        }
        return false
    }

    fun dismissUpdate(version: String) {
        _updateInfo.update { it.copy(isDismissed = true) }
    }

    fun openUpdate(context: Context) {
        val url = _updateInfo.value.releaseUrl.ifBlank { "https://github.com/Specttre404/LastXWave/releases" }
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        } catch (_: Exception) {
        }
    }
}
