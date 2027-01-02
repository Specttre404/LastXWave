package com.specttre404.lastxwave

import android.app.Application
import android.app.ActivityManager
import android.content.Context
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.disk.DiskCache
import coil3.memory.MemoryCache
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import coil3.memoryCacheMaxSizePercentWhileInBackground
import coil3.request.allowHardware
import coil3.request.bitmapConfig
import coil3.request.crossfade
import okio.Path.Companion.toOkioPath
import com.specttre404.lastxwave.data.repository.ThemeRepository
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class LastWaveApplication : Application(), SingletonImageLoader.Factory {

    @Inject lateinit var themeRepository: dagger.Lazy<ThemeRepository>
    @Inject lateinit var applicationScope: CoroutineScope
    @Inject lateinit var okHttpClient: dagger.Lazy<okhttp3.OkHttpClient>
    @Inject lateinit var streamExtractor: dagger.Lazy<com.specttre404.lastxwave.data.music.YouTubeStreamExtractor>
    @Inject lateinit var ytMusicSyncManager: dagger.Lazy<com.specttre404.lastxwave.data.ytmusic.YtMusicSyncManager>
    @Inject lateinit var ytMusicHistorySyncManager: dagger.Lazy<com.specttre404.lastxwave.data.ytmusic.YtMusicHistorySyncManager>
    @Inject lateinit var likedSongsManager: dagger.Lazy<com.specttre404.lastxwave.data.playlist.LikedSongsManager>
    @Inject lateinit var trackDownloadManager: dagger.Lazy<com.specttre404.lastxwave.data.download.TrackDownloadManager>
    @Inject lateinit var appLocaleManager: dagger.Lazy<com.specttre404.lastxwave.util.AppLocaleManager>
    @Inject lateinit var settingsPreferences: dagger.Lazy<com.specttre404.lastxwave.data.local.SettingsPreferences>
    @Inject lateinit var backupRepository: dagger.Lazy<com.specttre404.lastxwave.data.backup.BackupRepository>

    override fun attachBaseContext(base: Context) {
        // Pin the selected locale before any component (providers, services,
        // widgets) can load resources with the wrong configuration.
        super.attachBaseContext(com.specttre404.lastxwave.util.AppLocaleManager.wrap(base))
        // Content providers (including AndroidX startup/profile components)
        // are created before Application.onCreate(). Install diagnostics here
        // so failures in that earlier device-dependent phase are not lost.
        CrashGuard.install(this)
    }

    override fun onCreate() {
        super.onCreate()
        val _ = runCatching { com.specttre404.lastxwave.util.LocalCrashDiagnostics.install(this) }
        val _ = runCatching { com.specttre404.lastxwave.util.AppShortcutsManager.publishDynamicShortcuts(this) }
        // Sync per-app locale (Settings -> Language) before any UI is drawn.
        // AppCompat restores the last requested locale itself; the collector
        // inside keeps it in sync with DataStore afterwards.
        val _ = runCatching { appLocaleManager.get().start() }
        val _ = runCatching { com.specttre404.lastxwave.playback.PlaybackDiagnostics.install(this) }
        applicationScope.launch(Dispatchers.IO) {
            val _ = runCatching { com.specttre404.lastxwave.data.music.potoken.BotGuardTokenGenerator.initialize(this@LastWaveApplication) }
            delay(2_500.milliseconds)
            // A process kill can bypass TrackDownloadManager's finally block
            // and strand a full lossless track in cache. Remove only old temp
            // files so cleanup cannot race a newly started download.
            val _ = runCatching {
                val orphanCutoff = System.currentTimeMillis() - ORPHAN_TEMP_MAX_AGE_MS
                cacheDir.listFiles { file ->
                    file.isFile &&
                        file.name.startsWith("dl_raw_") &&
                        file.lastModified() < orphanCutoff
                }?.forEach { file -> val _ = runCatching { file.delete() } }
            }
            // NewPipe is optional fallback infrastructure. A broken extractor
            // install must not escape an application-scope coroutine.
            val _ = runCatching { streamExtractor.get().preWarm() }
            val _ = runCatching { likedSongsManager.get().start() }
                .onFailure { android.util.Log.e("LastWaveStartup", "Liked Songs startup disabled", it) }
        }
        // Never create BotGuard's headless WebView during app launch. Some
        // Android 11 OEM devices have a missing/updating WebView provider,
        // which can terminate the process. Playback initializes it on demand.
        // YouTube Music playlist sync heartbeat (no-ops until an account is
        // connected AND sync is enabled in Settings).
        applicationScope.launch {
            delay(OPTIONAL_STARTUP_DELAY_MS)
            runCatching { ytMusicSyncManager.get().start() }
                .onFailure { android.util.Log.e("LastWaveStartup", "YT sync startup disabled", it) }
        }
        // YouTube Music playback-history sync (no-ops until an account is
        // connected AND history sync is enabled in Settings — on by default).
        // Observes playback state only; it can never affect audio delivery.
        applicationScope.launch {
            delay(OPTIONAL_STARTUP_DELAY_MS)
            runCatching { ytMusicHistorySyncManager.get().start() }
                .onFailure { android.util.Log.e("LastWaveStartup", "YT history sync startup disabled", it) }
        }
        applicationScope.launch(Dispatchers.IO) {
            val _ = runCatching {
                val prefs = settingsPreferences.get()
                prefs.settings.collect { misc ->
                    com.specttre404.lastxwave.security.GhostSessionPolicy.setActive(misc.isIncognitoMode)
                    com.specttre404.lastxwave.network.SovereignOfflineSwitch.setOfflineLocked(misc.sovereignOfflineMode)
                    com.specttre404.lastxwave.network.PrivacyDnsAndProxy.updateConfig(
                        com.specttre404.lastxwave.network.PrivacyNetworkConfig(
                            dohProvider = com.specttre404.lastxwave.network.DohProvider.fromId(misc.dohProviderName),
                            customDohUrl = misc.customDohUrl,
                            proxyType = com.specttre404.lastxwave.network.ProxyType.fromId(misc.proxyType),
                            proxyHost = misc.proxyHost,
                            proxyPort = misc.proxyPort,
                        ),
                    )
                }
            }
        }
        // Reconcile public download directory & MediaStore with local database
        // asynchronously on startup so offline playback works immediately.
        applicationScope.launch(Dispatchers.IO) {
            delay(OPTIONAL_STARTUP_DELAY_MS)
            runCatching { trackDownloadManager.get().syncDownloadsFromStorage() }
                .onFailure { android.util.Log.e("LastWaveStartup", "Download sync startup failed", it) }
            val _ = runCatching {
                val prefs = settingsPreferences.get()
                val misc = prefs.settings.firstOrNull() ?: return@runCatching
                getSharedPreferences("lw_cache_boot", Context.MODE_PRIVATE)
                    .edit().putInt("artwork_quota_mb", misc.artworkCacheQuotaMb).apply()
                val now = System.currentTimeMillis()
                if (misc.autoBackupEnabled &&
                    com.specttre404.lastxwave.data.local.AutoBackupScheduler.isBackupDue(now, misc.lastAutoBackupEpochMs)
                ) {
                    val ver = runCatching { packageManager.getPackageInfo(packageName, 0).versionName }.getOrNull() ?: "2.7"
                    val json = backupRepository.get().buildBackup(ver)
                    if (json.isNotBlank()) {
                        val saved = com.specttre404.lastxwave.data.local.AutoBackupScheduler.writeLocalAutoBackup(
                            context = this@LastWaveApplication,
                            payloadJson = json,
                            maxKeep = misc.autoBackupRetentionCount,
                            nowMs = now,
                        )
                        if (saved != null) prefs.setLastAutoBackupEpochMs(now)
                    }
                }
            }
        }
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        val _ = runCatching {
            val snapshot = androidx.core.os.MemorySnapshot.capture()
            android.util.Log.d("LastWaveMemory", "Trim level=$level snapshot=$snapshot")
        }
        if (level >= android.content.ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN) {
            val _ = runCatching { SingletonImageLoader.get(this as Context).memoryCache?.clear() }
        }
    }

    /**
     * App-wide Coil configuration (purely a performance concern — request
     * semantics are unchanged):
     *  - respectCacheHeaders(false): Last.fm / iTunes artwork URLs are
     *    immutable, but their CDNs send conservative cache headers; honoring
     *    them meant already-seen artwork could be re-fetched over the
     *    network on later scroll-bys. Ignoring the headers makes the disk
     *    cache authoritative, so each artwork downloads at most once.
     *  - Bounded, explicit memory/disk caches so scroll-bys of previously
     *    seen rows are pure in-memory hits.
     *  - Hardware acceleration enabled for fast GPU texture uploading.
     */
    private fun isEmulatedGpu(): Boolean {
        return runCatching {
            java.io.File("/vendor/lib64/egl/libEGL_emulation.so").exists() ||
            java.io.File("/system/lib64/egl/libEGL_emulation.so").exists() ||
            android.os.Build.FINGERPRINT.contains("generic", ignoreCase = true) ||
            android.os.Build.HARDWARE.contains("ranchu", ignoreCase = true)
        }.getOrDefault(false)
    }

    private fun isHttpEngineSupported(): Boolean {
        return (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.UPSIDE_DOWN_CAKE) ||
            (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S && android.os.ext.SdkExtensions.getExtensionVersion(android.os.Build.VERSION_CODES.S) >= 7)
    }

    override fun newImageLoader(context: Context): ImageLoader {
        val lowRamDevice = runCatching {
            (getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager)?.isLowRamDevice == true
        }.getOrDefault(false)
        val fallbackImageClient by lazy {
            try {
                okHttpClient.get().newBuilder()
                    .addInterceptor { chain ->
                        val req = chain.request()
                        val overrideUrl = com.specttre404.lastxwave.di.NetworkModule.stripEphemeralCacheParams(req.url)
                        val updated = if (overrideUrl != req.url) {
                            req.newBuilder().cacheUrlOverride(overrideUrl).build()
                        } else {
                            req
                        }
                        chain.proceed(updated)
                    }
                    .dispatcher(okhttp3.Dispatcher().apply {
                        maxRequests = if (lowRamDevice) 16 else 48
                        maxRequestsPerHost = if (lowRamDevice) 4 else 8
                    })
                    .connectionPool(okhttp3.ConnectionPool(if (lowRamDevice) 8 else 16, 5, java.util.concurrent.TimeUnit.MINUTES))
                    .connectTimeout(8, java.util.concurrent.TimeUnit.SECONDS)
                    .readTimeout(10, java.util.concurrent.TimeUnit.SECONDS)
                    .build()
            } catch (error: Exception) {
                android.util.Log.e("LastWaveStartup", "Shared artwork client unavailable; using isolated client", error)
                okhttp3.OkHttpClient.Builder().build()
            } catch (error: LinkageError) {
                android.util.Log.e("LastWaveStartup", "Shared artwork client unsupported; using isolated client", error)
                okhttp3.OkHttpClient.Builder().build()
            }
        }

        val builder = ImageLoader.Builder(context)
            .components {
                add(coil3.intercept.Interceptor { chain ->
                    val dataStr = when (val data = chain.request.data) {
                        is String -> data
                        is coil3.Uri -> data.toString()
                        else -> null
                    }
                    if (dataStr != null && (dataStr.startsWith("http://", ignoreCase = true) || dataStr.startsWith("https://", ignoreCase = true))) {
                        if (com.specttre404.lastxwave.util.PrivacyAndAdShield.isBlockedAdOrTrackerUrl(dataStr)) {
                            com.specttre404.lastxwave.util.PrivacyAndAdShield.incrementBlockedCount()
                            return@Interceptor coil3.request.ErrorResult(
                                image = null,
                                request = chain.request,
                                throwable = java.io.IOException("Blocked by PrivacyAndAdShield"),
                            )
                        }
                    }
                    chain.proceed()
                })
                val netCfg = com.specttre404.lastxwave.network.PrivacyDnsAndProxy.getCurrentConfig()
                val customRoutingActive = netCfg.dohProvider != com.specttre404.lastxwave.network.DohProvider.SYSTEM ||
                    netCfg.proxyType != com.specttre404.lastxwave.network.ProxyType.NONE
                if (!customRoutingActive && isHttpEngineSupported()) {
                    runCatching {
                        val httpEngine = android.net.http.HttpEngine.Builder(context)
                            .setEnableHttp2(true)
                            .setEnableQuic(true)
                            .build()
                        add(coil3.network.httpengine.HttpEngineNetworkFetcherFactory(httpEngine = httpEngine))
                    }.onFailure {
                        add(OkHttpNetworkFetcherFactory(callFactory = { fallbackImageClient }))
                    }
                } else {
                    add(OkHttpNetworkFetcherFactory(callFactory = { fallbackImageClient }))
                }
            }
            .memoryCache {
                MemoryCache.Builder()
                    .maxSizePercent(context, if (lowRamDevice) 0.08 else 0.18)
                    .build()
            }
            .diskCache {
                val bootQuotaMb = runCatching {
                    getSharedPreferences("lw_cache_boot", Context.MODE_PRIVATE).getInt("artwork_quota_mb", 64)
                }.getOrDefault(64).coerceIn(16, 256)
                val maxDiskBytes = if (lowRamDevice) minOf(LOW_RAM_IMAGE_DISK_CACHE_BYTES, bootQuotaMb * 1024L * 1024L) else (bootQuotaMb * 1024L * 1024L)
                DiskCache.Builder()
                    .directory(noBackupFilesDir.resolve("image_cache").toOkioPath())
                    .maxSizeBytes(maxDiskBytes)
                    .build()
            }
            .allowHardware(!isEmulatedGpu())
            .crossfade(150)
            .memoryCacheMaxSizePercentWhileInBackground(0.25)

        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q && !lowRamDevice) {
            builder.bitmapConfig(android.graphics.Bitmap.Config.RGBA_F16)
        }

        return builder.build()
    }

    private companion object {
        const val IMAGE_DISK_CACHE_BYTES = 32L * 1024 * 1024
        const val LOW_RAM_IMAGE_DISK_CACHE_BYTES = 16L * 1024 * 1024
        const val ORPHAN_TEMP_MAX_AGE_MS = 6L * 60 * 60 * 1000
        const val OPTIONAL_STARTUP_DELAY_MS = 2_500L
    }
}
