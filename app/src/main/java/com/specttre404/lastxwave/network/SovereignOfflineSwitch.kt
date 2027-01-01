package com.specttre404.lastxwave.network

import java.io.IOException
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import okhttp3.Interceptor
import okhttp3.Response

class SovereignOfflineBlockedException(host: String) :
    IOException("Sovereign Offline locked — blocked outbound request to $host")

/**
 * True Sovereign Offline Kill-Switch.
 * Hydrated on boot and checked synchronously by [SovereignOfflineInterceptor]
 * before ANY outbound OkHttp / Ktor / Coil / InnerTube / LRCLIB / CoverArt request.
 */
object SovereignOfflineSwitch {

    private val enabledFlag = AtomicBoolean(false)
    private val _isEnabled = MutableStateFlow(false)
    val isEnabled: StateFlow<Boolean> = _isEnabled.asStateFlow()

    fun isOfflineLocked(): Boolean = enabledFlag.get()

    fun setOfflineLocked(locked: Boolean) {
        enabledFlag.set(locked)
        _isEnabled.value = locked
    }
}

object SovereignOfflineInterceptor : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        if (SovereignOfflineSwitch.isOfflineLocked()) {
            throw SovereignOfflineBlockedException(chain.request().url.host)
        }
        return chain.proceed(chain.request())
    }
}
