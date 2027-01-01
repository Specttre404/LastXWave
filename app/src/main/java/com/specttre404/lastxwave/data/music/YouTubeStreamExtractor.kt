package com.specttre404.lastxwave.data.music

import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.RequestBody.Companion.toRequestBody
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.downloader.Downloader
import org.schabi.newpipe.extractor.downloader.Request
import org.schabi.newpipe.extractor.downloader.Response
import org.schabi.newpipe.extractor.services.youtube.YoutubeJavaScriptPlayerManager
import org.schabi.newpipe.extractor.stream.StreamInfo
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Resolves the signed/ciphered YouTube media URLs that raw InnerTube player
 * responses no longer reliably expose. Extraction happens locally; no proxy
 * or account is used.
 */
@Singleton
class YouTubeStreamExtractor @Inject constructor(
    http: OkHttpClient,
) {
    private val downloader = OkHttpNewPipeDownloader(http)

    @Volatile
    private var initialized = false

    private val failedProfilesUntil = java.util.concurrent.ConcurrentHashMap<String, Long>()
    private val innerTubeXRuntime: InnerTubeRuntimeStack? by lazy(LazyThreadSafetyMode.SYNCHRONIZED) { createInnerTubeXRuntime() }

    suspend fun resolveViaInnerTubeX(
        videoId: String,
        visitorData: String?,
        authScope: String,
        ytAuth: com.specttre404.lastxwave.data.ytmusic.YtMusicAuthManager,
    ): YouTubeAudioStream? = withContext(Dispatchers.IO) {
        try {
            val stack = innerTubeXRuntime ?: return@withContext null
            val connection = ytAuth.connection.value
            setInnerTubeProperty(stack.innerTube, "VisitorData", visitorData)
            setInnerTubeProperty(stack.innerTube, "Cookie", ytAuth.cookieHeaderValue())
            setInnerTubeProperty(stack.innerTube, "UseLoginForBrowse", connection.isConnected)

            val hints = newInnerTubeInstance("com.metrolist.innertubex.extraction.ContentHints")
            val withCapabilities = hints.javaClass.methods.firstOrNull {
                it.name == "withStreamCapabilities" && it.parameterCount == 3
            } ?: return@withContext null
            val constrainedHints = withCapabilities.invoke(hints, true, false, false)
            val audioQuality = innerTubeEnumValue("com.metrolist.innertubex.extraction.AudioQuality", "HIGH")
            val now = System.currentTimeMillis()
            failedProfilesUntil.entries.removeIf { it.value <= now }
            val excludedProfiles = failedProfilesUntil
                .filter { (key, expiry) -> key.startsWith("$videoId|$authScope|") && expiry > now }
                .mapTo(mutableSetOf()) { it.key.substringAfterLast('|') }
            val extractMethod = stack.extractor.javaClass.methods.firstOrNull {
                it.name == "extract" && it.parameterCount == 6
            } ?: return@withContext null
            val extracted = invokeInnerTubeSuspend(
                receiver = stack.extractor,
                method = extractMethod,
                arguments = arrayOf(
                    videoId,
                    constrainedHints,
                    excludedProfiles,
                    audioQuality,
                    java.util.UUID.randomUUID().toString().replace("-", ""),
                ),
            ) ?: return@withContext null
            extracted.toInnerTubeAudioStream(videoId, authScope)
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Throwable) {
            null
        }
    }

    fun reportInnerTubeXPlaybackFailure(videoId: String, authScope: String, clientProfile: String?) {
        val profile = clientProfile
            ?.removePrefix("INNERTUBEX:")
            ?.takeIf(String::isNotBlank)
            ?: return
        failedProfilesUntil["$videoId|$authScope|$profile"] =
            System.currentTimeMillis() + 60_000L
    }

    fun invalidateCache(@Suppress("UNUSED_PARAMETER") videoId: String) {
        com.specttre404.lastxwave.data.music.potoken.BotGuardTokenGenerator.invalidateCache()
    }

    suspend fun resolveAudioStream(videoId: String, preferM4a: Boolean = false): YouTubeAudioStream = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        initialize()
        val info = try {
            StreamInfo.getInfo(ServiceList.YouTube, "https://www.youtube.com/watch?v=$videoId")
        } catch (error: kotlinx.coroutines.CancellationException) {
            throw error
        } catch (error: Exception) {
            throw IOException("YouTube stream extraction failed for $videoId", error)
        }
        val stream = info.audioStreams.maxByOrNull { s ->
            val rate = maxOf(s.averageBitrate, s.bitrate)
            val isOpus = s.format?.mimeType?.contains("webm") == true || s.format?.mimeType?.contains("opus") == true
            val isAac = s.format?.mimeType?.contains("mp4") == true || s.format?.mimeType?.contains("m4a") == true
            when {
                preferM4a && isAac -> rate * 10
                !preferM4a && isOpus -> rate * 10
                isAac || isOpus -> rate * 5
                else -> rate
            }
        } ?: info.audioStreams.maxByOrNull { maxOf(it.averageBitrate, it.bitrate) }
        ?: throw IOException("YouTube returned no playable audio stream for $videoId")
        val reportedBitrate = maxOf(stream.averageBitrate, stream.bitrate)
        val result = YouTubeAudioStream(
            videoId = videoId,
            url = stream.content,
            itag = stream.itag.takeIf { it >= 0 },
            mimeType = stream.format?.mimeType,
            codec = stream.codec?.takeIf(String::isNotBlank),
            // NewPipe reports kbps while raw InnerTube formats report bps;
            // normalize both providers to bps for one truthful UI value.
            bitrate = if (reportedBitrate in 1..9_999) reportedBitrate * 1_000 else reportedBitrate,
            sampleRateHz = stream.itagItem?.sampleRate?.takeIf { it > 0 },
            durationMs = stream.itagItem?.approxDurationMs?.takeIf { it > 0 }
                ?: info.duration.takeIf { it > 0 }?.times(1_000L),
            contentLength = stream.itagItem?.contentLength?.takeIf { it > 0 },
            isAdaptive = true,
            clientProfile = NEWPIPE_CLIENT_PROFILE,
            authScope = ANONYMOUS_AUTH_SCOPE,
            requestHeaders = mapOf(
                "User-Agent" to YOUTUBE_WEB_USER_AGENT,
                "Origin" to YOUTUBE_ORIGIN,
                "Referer" to "$YOUTUBE_ORIGIN/watch?v=$videoId",
            ),
            expiresAtEpochMs = stream.content.toHttpUrlOrNull()
                ?.queryParameter("expire")
                ?.toLongOrNull()
                ?.times(1_000L)
                ?: now + UNKNOWN_EXPIRY_TTL_MS,
        )
        result
    }

    suspend fun getSignatureTimestamp(videoId: String): Int? = withContext(Dispatchers.IO) {
        initialize()
        try {
            YoutubeJavaScriptPlayerManager.getSignatureTimestamp(videoId)
        } catch (error: kotlinx.coroutines.CancellationException) {
            throw error
        } catch (_: Exception) {
            null
        }
    }

    fun decipherStreamUrl(videoId: String, signatureCipher: String): String? {
        initialize()
        val parameters = "https://cipher.invalid/?$signatureCipher".toHttpUrlOrNull() ?: return null
        var resolvedUrl = parameters.queryParameter("url") ?: return null
        val encryptedSignature = parameters.queryParameter("s")
        if (!encryptedSignature.isNullOrBlank()) {
            val signature = runCatching {
                YoutubeJavaScriptPlayerManager.deobfuscateSignature(videoId, encryptedSignature)
            }.getOrNull() ?: return null
            if (resolvedUrl.toHttpUrlOrNull() == null) return null
            resolvedUrl = appendQueryParameterPreservingUrl(
                url = resolvedUrl,
                name = parameters.queryParameter("sp") ?: "signature",
                value = signature,
            )
        }
        return runCatching {
            YoutubeJavaScriptPlayerManager.getUrlWithThrottlingParameterDeobfuscated(videoId, resolvedUrl)
        }.getOrDefault(resolvedUrl)
    }

    /** A rejected signed URL usually means NewPipe's cached player script is
     * stale. Clear that state locally so playback can recover without an app
     * force-stop. */
    fun invalidatePlayerState(videoId: String) {
        invalidateCache(videoId)
        runCatching { YoutubeJavaScriptPlayerManager.clearAllCaches() }
    }

    fun preWarm() {
        initialize()
    }

    private fun appendQueryParameterPreservingUrl(url: String, name: String, value: String): String {
        val fragmentIndex = url.indexOf('#').takeIf { it >= 0 } ?: url.length
        val base = url.substring(0, fragmentIndex)
        val fragment = url.substring(fragmentIndex)
        val separator = when {
            base.endsWith('?') || base.endsWith('&') -> ""
            '?' in base -> "&"
            else -> "?"
        }
        return "$base$separator${Uri.encode(name)}=${Uri.encode(value)}$fragment"
    }

    private fun initialize() {
        if (initialized) return
        synchronized(this) {
            if (initialized) return
            NewPipe.init(downloader)
            initialized = true
        }
    }

    private fun Any.toInnerTubeAudioStream(videoId: String, authScope: String): YouTubeAudioStream? {
        val url = readInnerTubeString(this, "getAudioUrl").orEmpty()
        if (url.isBlank() || url.startsWith("sabr:", ignoreCase = true)) return null
        val mime = readInnerTubeString(this, "getMimeType")?.substringBefore(';')?.trim().orEmpty()
        val isHls = mime.equals("application/x-mpegurl", true) || url.substringBefore('?').endsWith(".m3u8", true)
        if (!isHls && !mime.startsWith("audio/", true)) return null
        if (!isHls && mime.lowercase() !in setOf("audio/webm", "audio/mp4", "audio/m4a", "audio/ogg", "audio/mpeg")) return null
        if (!url.startsWith("https://", true)) return null

        val rawHeaders = (readInnerTubeValue(this, "getHeaders") as? Map<*, *>)
            ?.mapNotNull { (name, value) ->
                val key = name as? String
                val headerValue = value as? String
                if (key.isNullOrBlank() || headerValue.isNullOrBlank()) null else key to headerValue
            }
            ?.toMap()
            .orEmpty()
        val clientName = readInnerTubeString(this, "getClientName").orEmpty()
        val profileId = readInnerTubeString(this, "getProfileId").orEmpty()
        val headers = rawHeaders.toMutableMap()
        val expiresAt = Uri.parse(url).getQueryParameter("expire")?.toLongOrNull()?.times(1_000L)
        val durationMs = readInnerTubeValue(this, "getMediaMetadata")
            ?.let { readInnerTubeLong(it, "getDurationSeconds") }
            ?.times(1_000L)
        val profile = profileId.ifBlank { clientName.ifBlank { "INNERTUBEX" } }
        return YouTubeAudioStream(
            videoId = videoId,
            url = url,
            itag = readInnerTubeInt(this, "getItag"),
            mimeType = mime.ifBlank { null },
            codec = if (isHls) "hls" else readInnerTubeString(this, "getCodecs"),
            bitrate = readInnerTubeInt(this, "getBitrate") ?: 0,
            sampleRateHz = readInnerTubeInt(this, "getSampleRate"),
            durationMs = durationMs,
            contentLength = readInnerTubeLong(this, "getContentLengthBytes"),
            isAdaptive = isHls,
            clientProfile = "INNERTUBEX:$profile",
            authScope = authScope,
            requestHeaders = headers,
            expiresAtEpochMs = expiresAt ?: (System.currentTimeMillis() + 5 * 60 * 1_000L),
        )
    }

    private data class InnerTubeRuntimeStack(val innerTube: Any, val extractor: Any)

    private fun createInnerTubeXRuntime(): InnerTubeRuntimeStack? {
        return try {
            val httpClient = createKtorHttpClient()
            val repository = innerTubeCompanionCall(
                "com.metrolist.innertubex.cipher.PlayerConfigRepository",
                "disabled",
            )
            val configStore = constructInnerTubeWithDefaults(
                "com.metrolist.innertubex.cipher.RemotePlayerConfigStore",
                arrayOf(httpClient, repository),
                defaultMask = 4,
            )
            val innerTube = constructInnerTubeWithDefaults(
                "com.metrolist.innertubex.InnerTube",
                arrayOf(httpClient),
                defaultMask = 6,
            )
            val cipher = constructInnerTubeWithDefaults(
                "com.metrolist.innertubex.cipher.YouTubeCipherService",
                arrayOf(httpClient, configStore),
                defaultMask = 4,
            )
            val parser = constructInnerTubeWithDefaults(
                "com.metrolist.innertubex.extraction.YtConfigParserImpl",
                arrayOf(httpClient, innerTube, configStore),
                defaultMask = 8,
            )
            val extractor = constructInnerTubeWithDefaults(
                "com.metrolist.innertubex.extraction.InnerTubeExtractor",
                arrayOf(parser, cipher, innerTube),
                defaultMask = 120,
            )
            InnerTubeRuntimeStack(innerTube, extractor)
        } catch (_: Throwable) {
            null
        }
    }

    private fun createKtorHttpClient(): Any {
        val candidates = listOf("io.ktor.client.HttpClientJvmKt", "io.ktor.client.HttpClientKt")
        for (className in candidates) {
            val method = runCatching {
                Class.forName(className).methods.firstOrNull {
                    it.name == "HttpClient" && java.lang.reflect.Modifier.isStatic(it.modifiers) &&
                        (it.parameterCount == 0 ||
                            (it.parameterCount == 1 && kotlin.jvm.functions.Function1::class.java.isAssignableFrom(it.parameterTypes[0])))
                }
            }.getOrNull() ?: continue
            return if (method.parameterCount == 0) {
                method.invoke(null)
            } else {
                method.invoke(null, { _: Any? -> Unit })
            }
        }
        error("Ktor JVM HttpClient factory was not found")
    }

    private suspend fun invokeInnerTubeSuspend(
        receiver: Any,
        method: java.lang.reflect.Method,
        arguments: Array<Any?>,
    ): Any? = kotlinx.coroutines.suspendCancellableCoroutine { continuation ->
        val completion = object : kotlin.coroutines.Continuation<Any?> {
            override val context: kotlin.coroutines.CoroutineContext = continuation.context

            override fun resumeWith(result: Result<Any?>) {
                continuation.resumeWith(result)
            }
        }
        try {
            val result = method.invoke(receiver, *(arguments + completion))
            if (result !== kotlin.coroutines.intrinsics.COROUTINE_SUSPENDED && continuation.isActive) {
                continuation.resumeWith(Result.success(result))
            }
        } catch (error: java.lang.reflect.InvocationTargetException) {
            if (continuation.isActive) continuation.resumeWith(Result.failure(error.targetException))
        } catch (error: Throwable) {
            if (continuation.isActive) continuation.resumeWith(Result.failure(error))
        }
    }

    private fun innerTubeCompanionCall(className: String, methodName: String): Any {
        val companion = Class.forName("$className\$Companion")
            .getField("INSTANCE")
            .get(null)
        return companion.javaClass.getMethod(methodName).invoke(companion)
    }

    private fun constructInnerTubeWithDefaults(
        className: String,
        required: Array<Any?>,
        defaultMask: Int,
    ): Any {
        val type = Class.forName(className)
        val constructor = type.declaredConstructors.firstOrNull { candidate ->
            candidate.parameterCount >= required.size + 2 &&
                candidate.parameterTypes[candidate.parameterCount - 2] == Int::class.javaPrimitiveType &&
                candidate.parameterTypes.last().name == "kotlin.jvm.internal.DefaultConstructorMarker" &&
                required.withIndex().all { (index, value) ->
                    value == null || candidate.parameterTypes[index].isAssignableFrom(value.javaClass)
                }
        } ?: error("No compatible constructor for $className")
        constructor.isAccessible = true
        val originalParameterCount = constructor.parameterCount - 2
        val arguments = arrayOfNulls<Any?>(constructor.parameterCount)
        required.copyInto(arguments)
        arguments[originalParameterCount] = defaultMask
        return constructor.newInstance(*arguments)
    }

    private fun setInnerTubeProperty(instance: Any, suffix: String, value: Any?) {
        instance.javaClass.methods.firstOrNull {
            it.name == "set$suffix" && it.parameterCount == 1
        }?.invoke(instance, value)
    }

    private fun newInnerTubeInstance(className: String): Any =
        Class.forName(className).getDeclaredConstructor().newInstance()

    private fun innerTubeEnumValue(className: String, name: String): Any =
        (Class.forName(className).enumConstants as Array<*>).first { (it as Enum<*>).name == name }!!

    private fun readInnerTubeValue(instance: Any, getter: String): Any? =
        instance.javaClass.methods.firstOrNull { it.name == getter && it.parameterCount == 0 }?.invoke(instance)

    private fun readInnerTubeString(instance: Any, getter: String): String? = readInnerTubeValue(instance, getter) as? String

    private fun readInnerTubeInt(instance: Any, getter: String): Int? = (readInnerTubeValue(instance, getter) as? Number)?.toInt()

    private fun readInnerTubeLong(instance: Any, getter: String): Long? = (readInnerTubeValue(instance, getter) as? Number)?.toLong()

    companion object {
        private const val UNKNOWN_EXPIRY_TTL_MS = 5 * 60 * 1000L
        private const val NEWPIPE_CLIENT_PROFILE = "NEWPIPE"
        private const val ANONYMOUS_AUTH_SCOPE = "anonymous"
        val WATERFALL_CLIENT_PROFILES = listOf("visionOS", "TVHTML5", "ANDROID_VR", "WEB_REMIX")
    }
}

internal const val YOUTUBE_ORIGIN = "https://www.youtube.com"

private class OkHttpNewPipeDownloader(
    private val http: OkHttpClient,
) : Downloader() {
    override fun execute(request: Request): Response {
        val headers = request.headers()
        val requestBuilder = okhttp3.Request.Builder()
            .url(request.url())
            .method(request.httpMethod(), request.dataToSend()?.toRequestBody())

        headers.forEach { (name, values) ->
            values.forEach { value -> requestBuilder.addHeader(name, value) }
        }
        if (headers.keys.none { it.equals("User-Agent", ignoreCase = true) }) {
            requestBuilder.header("User-Agent", YOUTUBE_WEB_USER_AGENT)
        }
        if (headers.keys.none { it.equals("Accept-Language", ignoreCase = true) }) {
            requestBuilder.header("Accept-Language", "en-US,en;q=0.9")
        }
        val origin = if (request.url().contains("music.youtube.com", ignoreCase = true)) {
            "https://music.youtube.com"
        } else {
            YOUTUBE_ORIGIN
        }
        if (headers.keys.none { it.equals("Origin", ignoreCase = true) }) {
            requestBuilder.header("Origin", origin)
        }
        if (headers.keys.none { it.equals("Referer", ignoreCase = true) }) {
            requestBuilder.header("Referer", "$origin/")
        }

        return http.newCall(requestBuilder.build()).execute().use { response ->
            Response(
                response.code,
                response.message,
                response.headers.names().associateWith(response.headers::values),
                response.body?.string().orEmpty(),
                response.request.url.toString(),
            )
        }
    }
}

internal const val YOUTUBE_WEB_USER_AGENT =
    "Mozilla/5.0 (Windows NT 10.0; Win64; x64; rv:140.0) Gecko/20100101 Firefox/140.0"
