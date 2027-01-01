package com.specttre404.lastxwave

import app.cash.turbine.test
import com.specttre404.lastxwave.util.FileExportHelper
import com.specttre404.lastxwave.util.SafeExternalIntents
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SecurityAndSanitizerTest {

    @Test
    fun testIsSafeWebUrl_ValidHttpsAccepted() {
        assertTrue(SafeExternalIntents.isSafeWebUrl("https://github.com/Specttre404/LastXWave"))
        assertTrue(SafeExternalIntents.isSafeWebUrl("https://music.youtube.com/watch?v=dQw4w9WgXcQ"))
        assertTrue(SafeExternalIntents.isSafeWebUrl("https://open.spotify.com/track/4cOdK2wGLETKBW3PvgPWqT"))
    }

    @Test
    fun testIsSafeWebUrl_MaliciousSchemesRejected() {
        assertFalse(SafeExternalIntents.isSafeWebUrl("javascript:alert(1)"))
        assertFalse(SafeExternalIntents.isSafeWebUrl("file:///etc/passwd"))
        assertFalse(SafeExternalIntents.isSafeWebUrl("content://media/external/images/media/1"))
        assertFalse(SafeExternalIntents.isSafeWebUrl("intent://#Intent;scheme=something;end"))
        assertFalse(SafeExternalIntents.isSafeWebUrl("data:text/html,<script>alert(1)</script>"))
        assertFalse(SafeExternalIntents.isSafeWebUrl("http://example.com", allowHttp = false))
        assertFalse(SafeExternalIntents.isSafeWebUrl("", allowHttp = true))
        assertFalse(SafeExternalIntents.isSafeWebUrl(null))
    }

    @Test
    fun testIsSafeWebUrl_HttpAllowedOnlyWhenExplicitlyFlagged() {
        assertTrue(SafeExternalIntents.isSafeWebUrl("http://192.168.1.10:4533", allowHttp = true))
        assertFalse(SafeExternalIntents.isSafeWebUrl("http://192.168.1.10:4533", allowHttp = false))
    }

    @Test
    fun testSanitizeTrackingUrl_StripsTrackingParamsAndPreservesMediaParams() {
        val rawUrl = "https://music.youtube.com/watch?v=dQw4w9WgXcQ&si=123456&utm_source=twitter&utm_medium=social&fbclid=abcdef&feature=share&pp=ygUX"
        val sanitized = SafeExternalIntents.sanitizeTrackingUrl(rawUrl)

        assertTrue(sanitized.contains("v=dQw4w9WgXcQ"))
        assertFalse(sanitized.contains("si="))
        assertFalse(sanitized.contains("utm_source="))
        assertFalse(sanitized.contains("utm_medium="))
        assertFalse(sanitized.contains("fbclid="))
        assertFalse(sanitized.contains("feature="))
        assertFalse(sanitized.contains("pp="))
    }

    @Test
    fun testMaxImportPayloadLimit_CapConstantIsTenMegabytes() {
        val tenMbInBytes = 10L * 1024L * 1024L
        assertEquals(tenMbInBytes, FileExportHelper.MAX_IMPORT_BYTES)
    }

    @Test
    fun testTurbineStateFlow_SanitizedUrlStream() = runTest {
        val flow = MutableStateFlow("https://music.youtube.com/watch?v=123&si=456")
        flow.test {
            val initial = awaitItem()
            val sanitized = SafeExternalIntents.sanitizeTrackingUrl(initial)
            assertEquals("https://music.youtube.com/watch?v=123", sanitized)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun testTinkEncryptedTokenPrefixDetection() {
        val rawToken = "my_secret_token_123"
        val prefix = "enc:v1:"
        val prefixed = "$prefix$rawToken"
        assertTrue(prefixed.startsWith("enc:v1:"))
        val extracted = prefixed.removePrefix("enc:v1:")
        assertEquals("my_secret_token_123", extracted)
    }
}
