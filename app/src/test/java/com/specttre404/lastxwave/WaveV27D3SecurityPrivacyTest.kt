package com.specttre404.lastxwave

import com.specttre404.lastxwave.data.filter.AiFilterVerdict
import com.specttre404.lastxwave.data.filter.AiMusicShield
import com.specttre404.lastxwave.data.sponsorblock.SkipSegment
import com.specttre404.lastxwave.data.sponsorblock.SponsorBlockCategory
import com.specttre404.lastxwave.network.PrivacyDnsAndProxy
import com.specttre404.lastxwave.network.ProxyType
import com.specttre404.lastxwave.security.GhostSessionPolicy
import com.specttre404.lastxwave.security.VaultBiometricLock
import com.specttre404.lastxwave.security.VaultLockScope
import com.specttre404.lastxwave.util.PrivacyAndAdShield
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.InetAddress
import java.net.Proxy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WaveV27D3SecurityPrivacyTest {

    private fun projectFile(relativePath: String): File {
        val candidates = listOf(File(relativePath), File("app/$relativePath"))
        return candidates.firstOrNull { it.exists() } ?: File(relativePath)
    }

    @Test
    fun testVaultBiometricLockShouldRequireUnlockRules() {
        val now = 120_000L
        assertFalse(
            VaultBiometricLock.shouldRequireUnlock(
                enabledScopes = emptySet(),
                target = VaultLockScope.APP_LAUNCH,
                isSessionUnlocked = false,
                nowMs = now,
                lastUnlockedMs = 0L,
            ),
        )
        assertTrue(
            VaultBiometricLock.shouldRequireUnlock(
                enabledScopes = setOf(VaultLockScope.APP_LAUNCH),
                target = VaultLockScope.APP_LAUNCH,
                isSessionUnlocked = false,
                nowMs = now,
                lastUnlockedMs = 0L,
            ),
        )
        assertFalse(
            VaultBiometricLock.shouldRequireUnlock(
                enabledScopes = setOf(VaultLockScope.API_KEYS),
                target = VaultLockScope.API_KEYS,
                isSessionUnlocked = true,
                nowMs = now,
                lastUnlockedMs = now - 30_000L,
                relockGraceMs = 60_000L,
            ),
        )
        assertTrue(
            VaultBiometricLock.shouldRequireUnlock(
                enabledScopes = setOf(VaultLockScope.API_KEYS),
                target = VaultLockScope.API_KEYS,
                isSessionUnlocked = true,
                nowMs = now,
                lastUnlockedMs = now - 61_000L,
                relockGraceMs = 60_000L,
            ),
        )
    }

    @Test
    fun testGhostSessionPolicyGatesActivityRecording() {
        assertFalse(GhostSessionPolicy.shouldRecordActivity(isIncognito = true))
        assertTrue(GhostSessionPolicy.shouldRecordActivity(isIncognito = false))
    }

    @Test
    fun testPrivacyDnsAndProxyValidationAndWireFormatRoundTrip() {
        assertEquals(
            "https://cloudflare-dns.com/dns-query",
            PrivacyDnsAndProxy.validateDohUrl("  https://cloudflare-dns.com/dns-query  "),
        )
        assertNull(PrivacyDnsAndProxy.validateDohUrl("http://cloudflare-dns.com/dns-query"))
        assertNull(PrivacyDnsAndProxy.validateDohUrl("https://user:pass@dns.example.com/dns-query"))
        assertNull(PrivacyDnsAndProxy.validateDohUrl("   "))

        assertTrue(PrivacyDnsAndProxy.validateProxyConfig(ProxyType.SOCKS5, "127.0.0.1", 1080))
        assertFalse(PrivacyDnsAndProxy.validateProxyConfig(ProxyType.SOCKS5, "127.0.0.1", 0))
        assertFalse(PrivacyDnsAndProxy.validateProxyConfig(ProxyType.HTTP, "127.0.0.1", 70_000))
        assertFalse(PrivacyDnsAndProxy.validateProxyConfig(ProxyType.HTTP, "   ", 8080))

        assertNull(PrivacyDnsAndProxy.buildProxyOrNull(ProxyType.NONE, "127.0.0.1", 8080))
        assertEquals(Proxy.Type.HTTP, PrivacyDnsAndProxy.buildProxyOrNull(ProxyType.HTTP, "127.0.0.1", 8080)?.type())
        assertEquals(Proxy.Type.SOCKS, PrivacyDnsAndProxy.buildProxyOrNull(ProxyType.SOCKS5, "127.0.0.1", 1080)?.type())

        // RFC 1035 / 8484 wire-format query builder + synthetic A-record response parser
        val query = PrivacyDnsAndProxy.buildDnsWireQuery("music.example.com", PrivacyDnsAndProxy.DNS_TYPE_A, txId = 0x1234)
        assertEquals(0x12, query[0].toInt() and 0xFF)
        assertEquals(0x34, query[1].toInt() and 0xFF)
        assertEquals(1, query[5].toInt() and 0xFF) // QDCOUNT = 1

        // Build synthetic DNS response echoing query + compressed pointer answer 93.184.216.34 TTL=300s
        val resp = ByteArrayOutputStream().apply {
            write(query.copyOf())
        }.toByteArray()
        resp[2] = 0x81.toByte() // QR=1, RD=1
        resp[3] = 0x80.toByte() // RA=1, RCODE=0
        resp[7] = 0x01.toByte() // ANCOUNT=1
        val fullPacket = ByteArrayOutputStream().apply {
            write(resp)
            write(byteArrayOf(0xC0.toByte(), 0x0C)) // name pointer to offset 12
            write(byteArrayOf(0x00, 0x01)) // TYPE A
            write(byteArrayOf(0x00, 0x01)) // CLASS IN
            write(byteArrayOf(0x00, 0x00, 0x01, 0x2C)) // TTL 300s
            write(byteArrayOf(0x00, 0x04)) // RDLENGTH 4
            write(byteArrayOf(93.toByte(), 184.toByte(), 216.toByte(), 34.toByte()))
        }.toByteArray()

        val (addrs, ttl) = PrivacyDnsAndProxy.parseDnsWireResponseAddresses(fullPacket)
        assertEquals(listOf(InetAddress.getByName("93.184.216.34")), addrs)
        assertEquals(300L, ttl)
        assertNotNull(PrivacyDnsAndProxy.dynamicDns)
        assertNotNull(PrivacyDnsAndProxy.dynamicProxySelector)
    }

    @Test
    fun testSponsorBlockCategoriesAndTimeSavedFormatting() {
        assertEquals("00:00", SponsorBlockCategory.formatTimeSaved(0L))
        assertEquals("02:05", SponsorBlockCategory.formatTimeSaved(125_000L))
        assertEquals("1h 02m 05s", SponsorBlockCategory.formatTimeSaved(3_725_000L))

        val segments = listOf(
            SkipSegment("sponsor", 0L, 15_000L),
            SkipSegment("interaction", 20_000L, 30_000L),
            SkipSegment("music_offtopic", 40_000L, 55_000L),
        )
        val filtered = SponsorBlockCategory.filterEnabledSegments(segments, SponsorBlockCategory.DEFAULT_ENABLED_IDS)
        assertEquals(listOf("sponsor", "music_offtopic"), filtered.map { it.category })
    }

    @Test
    fun testPrivacyAndAdShieldBlockedDomainRingBufferAndRedaction() {
        PrivacyAndAdShield.clearBlockedDomainLog()
        repeat(65) { i ->
            PrivacyAndAdShield.recordBlockedUrl(
                "https://ads.doubleclick.net/api/stats/ads/$i?api_key=SECRET_TOKEN_XYZ&utm_source=snoop",
                timestampMs = 1_000L + i,
            )
        }
        val log = PrivacyAndAdShield.blockedDomainLog.value
        assertEquals(50, log.size)
        assertEquals("/api/stats/ads/64", log.first().sanitizedPath)
        assertFalse(log.first().sanitizedPath.contains("SECRET_TOKEN_XYZ"))
        assertFalse(log.first().sanitizedPath.contains("utm_source"))
        assertFalse(log.first().sanitizedPath.contains("?"))

        PrivacyAndAdShield.clearBlockedDomainLog()
        assertTrue(PrivacyAndAdShield.blockedDomainLog.value.isEmpty())
    }

    @Test
    fun testAiMusicShieldQuarantineRingBufferAndUnghostWhitelist() {
        AiMusicShield.clearQuarantine()
        repeat(60) { i ->
            AiMusicShield.recordQuarantinedTrack(
                artistName = "Slop Bot $i",
                trackTitle = "Synthetic Track $i",
                matchedRule = AiFilterVerdict.BLOCKED_CONFIRMED_AI_ARTIST.name,
                timestampMs = 2_000L + i,
            )
        }
        val vault = AiMusicShield.quarantinedTracks.value
        assertEquals(50, vault.size)
        assertEquals("Slop Bot 59", vault.first().artistName)

        AiMusicShield.removeQuarantinedByArtist("Slop Bot 59")
        assertFalse(AiMusicShield.quarantinedTracks.value.any { it.artistName == "Slop Bot 59" })

        val allowedAfterWhitelist = AiMusicShield.evaluateRules(
            enabled = true,
            title = "Synthetic Track 59",
            artist = "Slop Bot 59",
            communityArtists = setOf("slop bot 59"),
            communityChannels = emptySet(),
            userBlocked = emptySet(),
            whitelisted = setOf("slop bot 59"),
        )
        assertEquals(AiFilterVerdict.ALLOWED, allowedAfterWhitelist)
        AiMusicShield.clearQuarantine()
    }

    @Test
    fun testZeroForbiddenTokensAndManifestPermission() {
        val manifest = projectFile("src/main/AndroidManifest.xml").readText()
        assertTrue(manifest.contains("android.permission.USE_BIOMETRIC"))

        val newFiles = listOf(
            "src/main/java/com/specttre404/lastxwave/security/VaultBiometricLock.kt",
            "src/main/java/com/specttre404/lastxwave/security/GhostSessionPolicy.kt",
            "src/main/java/com/specttre404/lastxwave/network/PrivacyDnsAndProxy.kt",
            "src/main/java/com/specttre404/lastxwave/data/sponsorblock/SponsorBlockCategories.kt",
        )
        val hdrRegex = Regex("""\bHDR\b""")
        newFiles.forEach { rel ->
            val text = projectFile(rel).readText()
            assertFalse("Forbidden AIGC token in $rel", text.contains("AIGC", ignoreCase = true))
            assertFalse("Forbidden Generative AI token in $rel", text.contains("Generative AI", ignoreCase = true))
            assertFalse("Standalone HDR token in $rel", hdrRegex.containsMatchIn(text))
            assertFalse("Standard English toggle leaked in $rel", text.contains("useAlgoSpeak"))
        }
    }
}
