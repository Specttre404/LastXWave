package com.specttre404.lastxwave.data.music.providers

import android.content.Context
import com.specttre404.lastxwave.data.local.SettingsPreferences
import dagger.Lazy
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.InetAddress
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
data class RadioParadiseChannel(
    val id: Int,
    val name: String,
    val streamUrl: String,
    val apiChanId: Int,
)

@Serializable
data class RadioBrowserStation(
    val stationuuid: String,
    val name: String,
    val url: String,
    val url_resolved: String? = null,
    val homepage: String? = null,
    val favicon: String? = null,
    val tags: String? = null,
    val country: String? = null,
    val bitrate: Int = 0,
    val codec: String? = null,
)

@Serializable
data class RadioParadiseNowPlaying(
    val title: String? = null,
    val artist: String? = null,
    val album: String? = null,
    val cover: String? = null,
)

data class RadioStreamResolution(
    val url: String,
    val isSteppedDown: Boolean,
    val warningMessage: String? = null,
)

@Singleton
class LosslessRadioProvider @Inject constructor(
    @ApplicationContext private val context: Context,
    private val okHttpClient: Lazy<OkHttpClient>,
    private val settingsPreferences: SettingsPreferences,
) {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    val radioParadiseChannels = listOf(
        RadioParadiseChannel(0, "Radio Paradise · Main Mix (FLAC)", "https://stream.radioparadise.com/flacm", 0),
        RadioParadiseChannel(1, "Radio Paradise · Mellow Mix (FLAC)", "https://stream.radioparadise.com/mellow-flacm", 1),
        RadioParadiseChannel(2, "Radio Paradise · Rock Mix (FLAC)", "https://stream.radioparadise.com/rock-flacm", 2),
        RadioParadiseChannel(3, "Radio Paradise · Global Mix (FLAC)", "https://stream.radioparadise.com/global-flacm", 3),
    )

    suspend fun fetchRadioParadiseNowPlaying(chanId: Int): RadioParadiseNowPlaying? = withContext(Dispatchers.IO) {
        try {
            val url = "https://api.radioparadise.com/api/now_playing?chan=$chanId"
            val request = Request.Builder().url(url).header("User-Agent", "LastXWave/Android").build()
            okHttpClient.get().newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext null
                val bodyStr = response.body.string()
                json.decodeFromString<RadioParadiseNowPlaying>(bodyStr)
            }
        } catch (e: Exception) {
            null
        }
    }

    suspend fun resolveRadioBrowserServer(): String = withContext(Dispatchers.IO) {
        try {
            val addresses = InetAddress.getAllByName("all.api.radio-browser.info")
            if (addresses.isNotEmpty()) {
                val chosen = addresses.random()
                return@withContext "https://${chosen.hostName}"
            }
        } catch (_: Exception) {}
        "https://de1.api.radio-browser.info"
    }

    suspend fun searchLosslessRadioStations(limit: Int = 40): List<RadioBrowserStation> = withContext(Dispatchers.IO) {
        try {
            val server = resolveRadioBrowserServer()
            val url = "$server/json/stations/search?codec=FLAC&hidebroken=true&order=bitrate&reverse=true&limit=$limit"
            val request = Request.Builder().url(url).header("User-Agent", "LastXWave/Android").build()

            okHttpClient.get().newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext emptyList()
                val bodyStr = response.body.string()
                val stations = json.decodeFromString<List<RadioBrowserStation>>(bodyStr)
                // Filter strictly to https:// stream URLs (honoring usesCleartextTraffic="false")
                stations.filter { station ->
                    val resolved = (station.url_resolved ?: station.url).lowercase(Locale.ROOT)
                    resolved.startsWith("https://")
                }
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun resolveQualitySafeUrl(
        stationUrl: String,
        isMeteredCellular: Boolean,
    ): RadioStreamResolution = withContext(Dispatchers.IO) {
        val misc = settingsPreferences.settings.first()
        if (isMeteredCellular && misc.autoDataSaverEnabled) {
            val steppedUrl = when {
                stationUrl.contains("stream.radioparadise.com/flacm") -> "https://stream.radioparadise.com/aac-320"
                stationUrl.contains("stream.radioparadise.com/mellow-flacm") -> "https://stream.radioparadise.com/mellow-320"
                stationUrl.contains("stream.radioparadise.com/rock-flacm") -> "https://stream.radioparadise.com/rock-320"
                stationUrl.contains("stream.radioparadise.com/global-flacm") -> "https://stream.radioparadise.com/global-320"
                else -> stationUrl
            }
            val isStepped = steppedUrl != stationUrl
            val warning = if (isStepped) "Stepped down to 320k AAC on cellular data saver" else "Cellular data saver active"
            RadioStreamResolution(steppedUrl, isStepped, warning)
        } else {
            RadioStreamResolution(stationUrl, isSteppedDown = false)
        }
    }
}
