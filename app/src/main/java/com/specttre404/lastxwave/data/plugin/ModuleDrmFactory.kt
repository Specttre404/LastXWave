package com.specttre404.lastxwave.data.plugin

import android.util.Base64
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.HttpDataSource
import androidx.media3.exoplayer.drm.DefaultDrmSessionManager
import androidx.media3.exoplayer.drm.DrmSessionManager
import androidx.media3.exoplayer.drm.ExoMediaDrm
import androidx.media3.exoplayer.drm.FrameworkMediaDrm
import androidx.media3.exoplayer.drm.MediaDrmCallback
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.UUID
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Builds the Widevine session manager for a module-resolved stream.
 *
 * Decryptor authority stays inside the module: when the descriptor declares
 * `envelope: "module"`, the CDM challenge/response envelope is built and
 * parsed by module ops — the host only POSTs bytes and hands results to the
 * CDM. Anything else (or a missing module) falls back to a raw POST.
 */
@OptIn(UnstableApi::class)
@Singleton
class ModuleDrmFactory @Inject constructor(
    private val okHttp: OkHttpClient,
    private val manager: ModuleManager,
    private val runner: ModuleRunner,
) {
    private val drmScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun sessionManagerFor(descriptor: SegmentedStreamDescriptor): DrmSessionManager {
        val drm = descriptor.drm ?: return DrmSessionManager.DRM_UNSUPPORTED
        return managerFor(descriptor)
    }

    /** Concrete manager (also used for offline license acquisition). */
    fun managerFor(descriptor: SegmentedStreamDescriptor): DefaultDrmSessionManager {
        val handle = runCatching {
            runSuspendingOnDrmThread { manager.findHandleById(descriptor.provider) }
        }.getOrNull()
        val callback = ModuleEnvelopeCallback(okHttp, runner, descriptor, handle)
        return DefaultDrmSessionManager.Builder()
            .setUuidAndExoMediaDrmProvider(C.WIDEVINE_UUID, FrameworkMediaDrm.DEFAULT_PROVIDER)
            .build(callback)
    }

    private fun <T> runSuspendingOnDrmThread(block: suspend () -> T): T {
        val future = CompletableFuture<T>()
        val job = drmScope.launch {
            try {
                future.complete(block())
            } catch (e: Throwable) {
                future.completeExceptionally(e)
            }
        }
        return try {
            future.get(30, TimeUnit.SECONDS)
        } catch (e: java.util.concurrent.ExecutionException) {
            val cause = e.cause ?: e
            if (cause is CancellationException) throw cause
            throw cause
        } finally {
            if (!future.isDone) job.cancel()
        }
    }

    @UnstableApi
    private inner class ModuleEnvelopeCallback(
        private val okHttp: OkHttpClient,
        private val runner: ModuleRunner,
        private val descriptor: SegmentedStreamDescriptor,
        private val handle: ProviderHandle?,
    ) : MediaDrmCallback {

        override fun executeProvisionRequest(
            uuid: UUID,
            request: ExoMediaDrm.ProvisionRequest,
        ): MediaDrmCallback.Response = MediaDrmCallback.Response(
            postBytes(
                url = request.defaultUrl,
                headers = descriptor.headers,
                body = request.data,
            )
        )

        override fun executeKeyRequest(uuid: UUID, request: ExoMediaDrm.KeyRequest): MediaDrmCallback.Response {
            val drm = descriptor.drm ?: error("No DRM descriptor")
            val url = request.licenseServerUrl?.takeIf { it.isNotBlank() } ?: drm.licenseUrl
            require(url.isNotBlank()) { "DRM licenseUrl missing" }
            val h = handle
            val responseBytes = if (h != null && drm.envelope == "module") {
                // Module authority: build envelope -> POST -> parse (blocking
                // CDM thread; engine lock lives on IO threads, no deadlock).
                val challengeB64 = Base64.encodeToString(request.data, Base64.NO_WRAP)
                val built = JSONObject(runSuspendingOnDrmThread {
                    runner.buildLicenseRequest(h, challengeB64, url, descriptor.headers)
                })
                val respBytes = postBytes(
                    url = built.optString("url", url).ifBlank { url },
                    headers = jsonToMap(built.optJSONObject("headers")) + descriptor.headers,
                    body = Base64.decode(built.getString("bodyB64"), Base64.DEFAULT),
                )
                val parsed = JSONObject(runSuspendingOnDrmThread {
                    runner.parseLicenseResponse(h, Base64.encodeToString(respBytes, Base64.NO_WRAP))
                })
                Base64.decode(parsed.getString("licenseB64"), Base64.DEFAULT)
            } else {
                postBytes(url, descriptor.headers, request.data)
            }
            return MediaDrmCallback.Response(responseBytes)
        }

        private fun postBytes(url: String, headers: Map<String, String>, body: ByteArray): ByteArray {
            val req = Request.Builder()
                .url(url)
                .post(body.toRequestBody("application/octet-stream".toMediaTypeOrNull()))
                .apply { headers.forEach { (k, v) -> addHeader(k, v) } }
                .build()
            okHttp.newCall(req).execute().use { res ->
                if (!res.isSuccessful) {
                    throw HttpDataSource.InvalidResponseCodeException(
                        res.code,
                        res.message,
                        null,
                        res.headers.toMultimap(),
                        androidx.media3.datasource.DataSpec(android.net.Uri.parse(url)),
                        res.body?.bytes() ?: ByteArray(0),
                    )
                }
                return res.body?.bytes() ?: ByteArray(0)
            }
        }

        private fun jsonToMap(o: JSONObject?): Map<String, String> {
            if (o == null) return emptyMap()
            return o.keys().asSequence().associateWith { o.optString(it) }
        }
    }
}
