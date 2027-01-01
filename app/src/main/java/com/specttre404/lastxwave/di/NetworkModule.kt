package com.specttre404.lastxwave.di

import android.content.Context
import com.specttre404.lastxwave.BuildConfig
import com.specttre404.lastxwave.data.network.KtorLastFmApiService
import com.specttre404.lastxwave.data.network.LastFmApiService
import com.specttre404.lastxwave.data.network.LastFmRateGuard
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.defaultRequest
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit
import okhttp3.Cache
import okhttp3.ConnectionPool
import okhttp3.ConnectionSpec
import okhttp3.Dispatcher
import okhttp3.OkHttpClient
import okhttp3.Response
import okhttp3.TlsVersion
import okhttp3.logging.HttpLoggingInterceptor
import android.os.Build
import javax.inject.Singleton
import javax.net.ssl.SSLSocket

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    private const val HTTP_CACHE_SIZE = 8L * 1024 * 1024
    internal const val BROWSER_USER_AGENT =
        "Mozilla/5.0 (Linux; Android 16; Pixel 9) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/143.0.0.0 Mobile Safari/537.36"

    internal fun parseRetryAfterBackoffMs(retryAfterHeader: String?): Long {
        return (retryAfterHeader?.toLongOrNull()?.times(1000L) ?: 1000L).coerceIn(250L, 5000L)
    }

    private val EPHEMERAL_CACHE_QUERY_PARAMS = setOf("sqp", "rs", "expire", "sig")

    internal fun stripEphemeralCacheParams(url: okhttp3.HttpUrl): okhttp3.HttpUrl {
        val host = url.host.lowercase()
        val isEphemeralArtworkCdn = host.endsWith("ytimg.com") ||
            host.endsWith("googleusercontent.com") ||
            host.endsWith("ggpht.com")
        if (!isEphemeralArtworkCdn || url.querySize == 0) return url
        val builder = url.newBuilder()
        var removedAny = false
        for (name in url.queryParameterNames) {
            if (name.lowercase() in EPHEMERAL_CACHE_QUERY_PARAMS) {
                builder.removeAllQueryParameters(name)
                removedAny = true
            }
        }
        return if (removedAny) builder.build() else url
    }

    /**
     * Enforces TLS 1.3-first ConnectionSpec and enables Android 17+ (API 37+)
     * platform SSLSocket session tickets & ECH (Encrypted Client Hello) hook
     * while degrading cleanly on Android 15–16 (API 35–36).
     */
    internal fun configureTls13AndEch(builder: OkHttpClient.Builder): OkHttpClient.Builder {
        val modernTlsSpec = ConnectionSpec.Builder(ConnectionSpec.MODERN_TLS)
            .tlsVersions(TlsVersion.TLS_1_3, TlsVersion.TLS_1_2)
            .build()
        builder.connectionSpecs(listOf(modernTlsSpec))
        if (Build.VERSION.SDK_INT >= 37) {
            val baseFactory = javax.net.ssl.SSLSocketFactory.getDefault() as? javax.net.ssl.SSLSocketFactory
            val tmf = javax.net.ssl.TrustManagerFactory.getInstance(
                javax.net.ssl.TrustManagerFactory.getDefaultAlgorithm(),
            ).apply { init(null as java.security.KeyStore?) }
            val x509Tm = tmf.trustManagers.firstOrNull { it is javax.net.ssl.X509TrustManager } as? javax.net.ssl.X509TrustManager
            if (baseFactory != null && x509Tm != null) {
                val echFactory = object : javax.net.ssl.SSLSocketFactory() {
                    override fun getDefaultCipherSuites(): Array<String> = baseFactory.defaultCipherSuites
                    override fun getSupportedCipherSuites(): Array<String> = baseFactory.supportedCipherSuites
                    private fun harden(socket: java.net.Socket): java.net.Socket {
                        if (socket is SSLSocket) {
                            val _ = runCatching {
                                android.net.ssl.SSLSockets.setUseSessionTickets(socket, true)
                            }
                            socket.enabledProtocols = socket.supportedProtocols.filter { it == "TLSv1.3" || it == "TLSv1.2" }.toTypedArray()
                        }
                        return socket
                    }
                    override fun createSocket(s: java.net.Socket?, host: String?, port: Int, autoClose: Boolean) =
                        harden(baseFactory.createSocket(s, host, port, autoClose))
                    override fun createSocket(host: String?, port: Int) = harden(baseFactory.createSocket(host, port))
                    override fun createSocket(host: String?, port: Int, localHost: java.net.InetAddress?, localPort: Int) =
                        harden(baseFactory.createSocket(host, port, localHost, localPort))
                    override fun createSocket(host: java.net.InetAddress?, port: Int) = harden(baseFactory.createSocket(host, port))
                    override fun createSocket(address: java.net.InetAddress?, port: Int, localAddress: java.net.InetAddress?, localPort: Int) =
                        harden(baseFactory.createSocket(address, port, localAddress, localPort))
                }
                builder.sslSocketFactory(echFactory, x509Tm)
            }
        }
        return builder
    }

    @Provides
    @Singleton
    fun provideOkHttpClient(
        @ApplicationContext context: Context,
        rateGuard: LastFmRateGuard,
    ): OkHttpClient {
        val logging = HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) {
                HttpLoggingInterceptor.Level.BASIC
            } else {
                HttpLoggingInterceptor.Level.NONE
            }
            redactQueryParams("key", "token", "auth", "sig", "si", "pp")
        }

        val dispatcher = Dispatcher().apply {
            maxRequests = 24
            maxRequestsPerHost = 8
        }

        val cacheDir = File(context.cacheDir, "lfm_http_cache")
        val cache = Cache(cacheDir, HTTP_CACHE_SIZE)

        return configureTls13AndEch(
            OkHttpClient.Builder()
            .addInterceptor(com.specttre404.lastxwave.network.SovereignOfflineInterceptor)
            .dns(com.specttre404.lastxwave.network.PrivacyDnsAndProxy.dynamicDns)
            .proxySelector(com.specttre404.lastxwave.network.PrivacyDnsAndProxy.dynamicProxySelector)
            .addInterceptor(com.specttre404.lastxwave.util.AdAndTrackerShieldInterceptor()),
        )
            .dispatcher(dispatcher)
            .cache(cache)
            .connectionPool(ConnectionPool(10, 5, TimeUnit.MINUTES))
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .addInterceptor { chain ->
                val original = chain.request()
                val isLastFm = original.url.host.endsWith("audioscrobbler.com", ignoreCase = true)
                val request = if (original.header("User-Agent") != null) {
                    original
                } else {
                    original.newBuilder()
                        .header("User-Agent", BROWSER_USER_AGENT)
                        .header("Accept", "application/json, text/plain, */*")
                        .header("Accept-Language", "en-US,en;q=0.9")
                        .build()
                }

                if (!isLastFm) {
                    chain.proceed(request)
                } else {
                    val response = chain.proceed(request)
                    if (response.code == 429 || response.code == 503) {
                        val retryAfterHeader = response.header("Retry-After")
                        val backoffMs = parseRetryAfterBackoffMs(retryAfterHeader)
                        response.closeQuietly()
                        rateGuard.onRequestLimited()

                        val sliceMs = 100L
                        var elapsed = 0L
                        while (elapsed < backoffMs) {
                            if (chain.call().isCanceled()) {
                                throw IOException("Canceled")
                            }
                            try {
                                Thread.sleep(sliceMs.coerceAtMost(backoffMs - elapsed))
                            } catch (e: InterruptedException) {
                                Thread.currentThread().interrupt()
                                throw IOException("Interrupted", e)
                            }
                            elapsed += sliceMs
                        }
                        if (chain.call().isCanceled()) {
                            throw IOException("Canceled")
                        }
                        chain.proceed(request)
                    } else {
                        if (response.isSuccessful) rateGuard.onRequestSucceeded()
                        response
                    }
                }
            }
            .addInterceptor(logging)
            .build()
    }

    private fun Response.closeQuietly() {
        val _ = runCatching { close() }
    }

    @Provides
    @Singleton
    fun provideKtorHttpClient(
        okHttpClient: OkHttpClient,
    ): HttpClient {
        return HttpClient(OkHttp) {
            engine {
                preconfigured = okHttpClient
            }
            defaultRequest {
                url(LastFmApiService.BASE_URL)
            }
        }
    }

    @Provides
    @Singleton
    fun provideLastFmApiService(client: HttpClient): LastFmApiService =
        KtorLastFmApiService(client)
}
