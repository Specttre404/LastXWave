package com.specttre404.lastxwave.network

import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Proxy
import java.net.ProxySelector
import java.net.SocketAddress
import java.net.URI
import java.net.URL
import java.util.Base64
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import okhttp3.Dns

enum class DohProvider(val id: String, val label: String, val endpointUrl: String) {
    SYSTEM("system", "OS Default", ""),
    CLOUDFLARE("cloudflare", "Cloudflare", "https://cloudflare-dns.com/dns-query"),
    QUAD9("quad9", "Quad9", "https://dns.quad9.net/dns-query"),
    MULLVAD("mullvad", "Mullvad", "https://dns.mullvad.net/dns-query"),
    CUSTOM("custom", "Custom DoH", "");

    companion object {
        fun fromId(raw: String?): DohProvider {
            val norm = raw?.trim()?.lowercase().orEmpty()
            return entries.firstOrNull { it.id == norm || it.label.lowercase() == norm } ?: SYSTEM
        }
    }
}

enum class ProxyType(val id: String, val label: String) {
    NONE("none", "Direct"),
    HTTP("http", "HTTP"),
    SOCKS5("socks5", "SOCKS5");

    companion object {
        fun fromId(raw: String?): ProxyType {
            val norm = raw?.trim()?.lowercase().orEmpty()
            return entries.firstOrNull { it.id == norm } ?: NONE
        }
    }
}

data class PrivacyNetworkConfig(
    val dohProvider: DohProvider = DohProvider.SYSTEM,
    val customDohUrl: String = "",
    val proxyType: ProxyType = ProxyType.NONE,
    val proxyHost: String = "",
    val proxyPort: Int = 0,
) {
    val activeDohEndpoint: String?
        get() = when (dohProvider) {
            DohProvider.SYSTEM -> null
            DohProvider.CUSTOM -> PrivacyDnsAndProxy.validateDohUrl(customDohUrl)
            else -> dohProvider.endpointUrl
        }
}

object PrivacyDnsAndProxy {

    const val MIN_TTL_SECONDS = 60L
    const val MAX_TTL_SECONDS = 600L
    const val DNS_TYPE_A = 1
    const val DNS_TYPE_AAAA = 28

    private val txIdCounter = AtomicInteger(1)
    private val _activeConfig = MutableStateFlow(PrivacyNetworkConfig())
    val activeConfig: StateFlow<PrivacyNetworkConfig> = _activeConfig.asStateFlow()

    @Volatile
    private var currentConfig = PrivacyNetworkConfig()

    private val dnsCache = ConcurrentHashMap<String, CachedDnsRecord>()

    private data class CachedDnsRecord(
        val addresses: List<InetAddress>,
        val expiresAtMs: Long,
    )

    fun updateConfig(config: PrivacyNetworkConfig) {
        currentConfig = config
        _activeConfig.value = config
        dnsCache.clear()
    }

    fun getCurrentConfig(): PrivacyNetworkConfig = currentConfig

    /**
     * Validates custom DoH endpoint URL:
     * requires https://, valid non-blank host, rejects http:// and embedded userInfo credentials.
     */
    fun validateDohUrl(raw: String?): String? {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isBlank()) return null
        val uri = runCatching { URI.create(trimmed) }.getOrNull() ?: return null
        if (!uri.scheme.equals("https", ignoreCase = true)) return null
        if (!uri.rawUserInfo.isNullOrBlank()) return null
        val host = uri.host?.trim().orEmpty()
        if (host.isBlank() || host.contains(' ')) return null
        return trimmed
    }

    fun validateProxyConfig(type: ProxyType, host: String?, port: Int): Boolean {
        if (type == ProxyType.NONE) return true
        val cleanHost = host?.trim().orEmpty()
        if (cleanHost.isBlank() || cleanHost.contains("://") || cleanHost.contains(' ')) return false
        return port in 1..65535
    }

    fun buildProxyOrNull(type: ProxyType, host: String?, port: Int): Proxy? {
        if (type == ProxyType.NONE) return null
        if (!validateProxyConfig(type, host, port)) return null
        val cleanHost = host!!.trim()
        val javaType = when (type) {
            ProxyType.HTTP -> Proxy.Type.HTTP
            ProxyType.SOCKS5 -> Proxy.Type.SOCKS
            ProxyType.NONE -> return null
        }
        return Proxy(javaType, InetSocketAddress.createUnresolved(cleanHost, port))
    }

    /**
     * Builds an RFC 1035 / RFC 8484 binary DNS query packet (zero external dependencies).
     */
    fun buildDnsWireQuery(hostname: String, qtype: Int = DNS_TYPE_A, txId: Int = txIdCounter.getAndIncrement() and 0xFFFF): ByteArray {
        val out = ByteArrayOutputStream(64)
        // Header: ID, Flags (RD=1), QDCOUNT=1, ANCOUNT=0, NSCOUNT=0, ARCOUNT=0
        out.write((txId ushr 8) and 0xFF)
        out.write(txId and 0xFF)
        out.write(0x01)
        out.write(0x00)
        out.write(0x00)
        out.write(0x01)
        repeat(6) { out.write(0x00) }

        val labels = hostname.trim().trimEnd('.').split('.').filter { it.isNotEmpty() }
        for (label in labels) {
            val bytes = label.toByteArray(Charsets.US_ASCII)
            out.write(bytes.size.coerceAtMost(63))
            out.write(bytes, 0, bytes.size.coerceAtMost(63))
        }
        out.write(0x00) // root terminator
        out.write((qtype ushr 8) and 0xFF)
        out.write(qtype and 0xFF)
        out.write(0x00)
        out.write(0x01) // QCLASS = IN
        return out.toByteArray()
    }

    /**
     * Parses A (IPv4) and AAAA (IPv6) answer records from an RFC 1035 / RFC 8484 wire-format DNS response.
     * Returns pair of (resolved InetAddresses, clamped TTL seconds).
     */
    fun parseDnsWireResponseAddresses(packet: ByteArray): Pair<List<InetAddress>, Long> {
        if (packet.size < 12) return emptyList<InetAddress>() to MIN_TTL_SECONDS
        val qdCount = readU16(packet, 4)
        val anCount = readU16(packet, 6)
        val rcode = packet[3].toInt() and 0x0F
        if (rcode != 0 || anCount == 0) return emptyList<InetAddress>() to MIN_TTL_SECONDS

        var offset = 12
        repeat(qdCount) {
            offset = skipDnsName(packet, offset)
            if (offset < 0 || offset + 4 > packet.size) return emptyList<InetAddress>() to MIN_TTL_SECONDS
            offset += 4 // QTYPE + QCLASS
        }

        val addresses = mutableListOf<InetAddress>()
        var minTtl = MAX_TTL_SECONDS
        repeat(anCount) {
            offset = skipDnsName(packet, offset)
            if (offset < 0 || offset + 10 > packet.size) return addresses to minTtl.coerceIn(MIN_TTL_SECONDS, MAX_TTL_SECONDS)
            val type = readU16(packet, offset)
            val ttl = readU32(packet, offset + 4)
            val rdLength = readU16(packet, offset + 8)
            offset += 10
            if (offset + rdLength > packet.size) return addresses to minTtl.coerceIn(MIN_TTL_SECONDS, MAX_TTL_SECONDS)
            if ((type == DNS_TYPE_A && rdLength == 4) || (type == DNS_TYPE_AAAA && rdLength == 16)) {
                val raw = packet.copyOfRange(offset, offset + rdLength)
                runCatching { InetAddress.getByAddress(raw) }.getOrNull()?.let { addr ->
                    addresses.add(addr)
                    if (ttl > 0L) minTtl = minOf(minTtl, ttl)
                }
            }
            offset += rdLength
        }
        return addresses to minTtl.coerceIn(MIN_TTL_SECONDS, MAX_TTL_SECONDS)
    }

    private fun readU16(buf: ByteArray, pos: Int): Int =
        ((buf[pos].toInt() and 0xFF) shl 8) or (buf[pos + 1].toInt() and 0xFF)

    private fun readU32(buf: ByteArray, pos: Int): Long =
        ((buf[pos].toLong() and 0xFF) shl 24) or
            ((buf[pos + 1].toLong() and 0xFF) shl 16) or
            ((buf[pos + 2].toLong() and 0xFF) shl 8) or
            (buf[pos + 3].toLong() and 0xFF)

    private fun skipDnsName(buf: ByteArray, start: Int): Int {
        var pos = start
        var steps = 0
        while (pos < buf.size && steps < 128) {
            steps++
            val len = buf[pos].toInt() and 0xFF
            if (len == 0) return pos + 1
            if ((len and 0xC0) == 0xC0) {
                return if (pos + 2 <= buf.size) pos + 2 else -1
            }
            pos += 1 + len
        }
        return -1
    }

    /**
     * Minimal RFC 8484 JSON parser fallback for servers returning `application/dns-json`.
     */
    internal fun parseDnsJsonAddresses(jsonText: String): Pair<List<InetAddress>, Long> {
        val addresses = mutableListOf<InetAddress>()
        var minTtl = MAX_TTL_SECONDS
        val entryRegex = Regex("""\{[^{}]*"type"\s*:\s*(1|28)[^{}]*"data"\s*:\s*"([^"]+)"[^{}]*\}""")
        val ttlRegex = Regex(""""TTL"\s*:\s*(\d+)""")
        entryRegex.findAll(jsonText).forEach { match ->
            val data = match.groupValues[2]
            val parsedTtl = ttlRegex.find(match.value)?.groupValues?.getOrNull(1)?.toLongOrNull()
            if (parsedTtl != null && parsedTtl > 0L) minTtl = minOf(minTtl, parsedTtl)
            if (data.all { it.isDigit() || it == '.' || it == ':' || it in 'a'..'f' || it in 'A'..'F' }) {
                runCatching { InetAddress.getByName(data) }.getOrNull()?.let(addresses::add)
            }
        }
        return addresses to minTtl.coerceIn(MIN_TTL_SECONDS, MAX_TTL_SECONDS)
    }

    internal fun resolveViaDoh(endpointUrl: String, hostname: String): List<InetAddress> {
        val now = System.currentTimeMillis()
        val cacheKey = "$endpointUrl|$hostname"
        dnsCache[cacheKey]?.takeIf { now < it.expiresAtMs }?.let { return it.addresses }

        // Prevent recursive bootstrap loops on the DoH server's own hostname
        val endpointHost = runCatching { URI.create(endpointUrl).host }.getOrNull()
        if (endpointHost != null && hostname.equals(endpointHost, ignoreCase = true)) {
            return Dns.SYSTEM.lookup(hostname)
        }

        // First try standard RFC 8484 binary DNS wire format (supported by Cloudflare, Quad9, Mullvad)
        val wireQuery = buildDnsWireQuery(hostname, DNS_TYPE_A)
        val encoded = Base64.getUrlEncoder().withoutPadding().encodeToString(wireQuery)
        val separator = if (endpointUrl.contains('?')) "&" else "?"
        val wireUrl = "$endpointUrl${separator}dns=$encoded"

        val resolvedPair = runCatching {
            val conn = (URL(wireUrl).openConnection(Proxy.NO_PROXY) as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 3_000
                readTimeout = 3_000
                setRequestProperty("Accept", "application/dns-message")
            }
            try {
                if (conn.responseCode == 200) {
                    val body = conn.inputStream.use { it.readBytes() }
                    val ct = conn.contentType.orEmpty()
                    if (ct.contains("json", ignoreCase = true)) {
                        parseDnsJsonAddresses(body.toString(Charsets.UTF_8))
                    } else {
                        parseDnsWireResponseAddresses(body)
                    }
                } else {
                    emptyList<InetAddress>() to MIN_TTL_SECONDS
                }
            } finally {
                conn.disconnect()
            }
        }.getOrNull() ?: (emptyList<InetAddress>() to MIN_TTL_SECONDS)

        val finalPair = if (resolvedPair.first.isNotEmpty()) {
            resolvedPair
        } else {
            // Fallback to application/dns-json for JSON-only resolvers
            runCatching {
                val jsonUrl = "$endpointUrl${separator}name=$hostname&type=A"
                val conn = (URL(jsonUrl).openConnection(Proxy.NO_PROXY) as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 3_000
                    readTimeout = 3_000
                    setRequestProperty("Accept", "application/dns-json")
                }
                try {
                    if (conn.responseCode == 200) {
                        val text = conn.inputStream.bufferedReader().use { it.readText() }
                        parseDnsJsonAddresses(text)
                    } else {
                        emptyList<InetAddress>() to MIN_TTL_SECONDS
                    }
                } finally {
                    conn.disconnect()
                }
            }.getOrDefault(emptyList<InetAddress>() to MIN_TTL_SECONDS)
        }

        if (finalPair.first.isNotEmpty()) {
            val ttlMs = finalPair.second.coerceIn(MIN_TTL_SECONDS, MAX_TTL_SECONDS) * 1_000L
            dnsCache[cacheKey] = CachedDnsRecord(finalPair.first, now + ttlMs)
            return finalPair.first
        }

        return Dns.SYSTEM.lookup(hostname)
    }

    /**
     * Live dynamic okhttp3.Dns wrapper reading [currentConfig] on every lookup.
     */
    val dynamicDns: Dns = object : Dns {
        override fun lookup(hostname: String): List<InetAddress> {
            val endpoint = currentConfig.activeDohEndpoint ?: return Dns.SYSTEM.lookup(hostname)
            return runCatching { resolveViaDoh(endpoint, hostname) }
                .getOrElse { Dns.SYSTEM.lookup(hostname) }
        }
    }

    /**
     * Live dynamic java.net.ProxySelector wrapper reading [currentConfig] without restarting OkHttp.
     */
    val dynamicProxySelector: ProxySelector = object : ProxySelector() {
        override fun select(uri: URI?): List<Proxy> {
            val cfg = currentConfig
            val proxy = buildProxyOrNull(cfg.proxyType, cfg.proxyHost, cfg.proxyPort)
            return if (proxy != null) listOf(proxy) else listOf(Proxy.NO_PROXY)
        }

        override fun connectFailed(uri: URI?, sa: SocketAddress?, ioe: IOException?) = Unit
    }
}
