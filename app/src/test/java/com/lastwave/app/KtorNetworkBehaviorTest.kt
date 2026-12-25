package com.lastwave.app

import com.lastwave.app.data.network.KtorLastFmApiService
import com.lastwave.app.data.network.LastFmResponse
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.header
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class KtorNetworkBehaviorTest {

    @Test
    fun testKtorServiceIOExceptionPreservationWhenOffline() = runBlocking {
        val mockEngine = MockEngine {
            throw IOException("Network connection lost")
        }
        val client = HttpClient(mockEngine)
        val service = KtorLastFmApiService(client)

        var caughtIOException = false
        try {
            service.get(mapOf("method" to "artist.getinfo", "artist" to "Test"))
        } catch (e: IOException) {
            caughtIOException = true
            assertEquals("Network connection lost", e.message)
        }
        assertTrue("Ktor service must rethrow IOException when offline for scrobble retry", caughtIOException)
    }

    @Test
    fun testKtorServiceCancellationExceptionSafety() = runBlocking {
        val mockEngine = MockEngine {
            throw CancellationException("Coroutine canceled")
        }
        val client = HttpClient(mockEngine)
        val service = KtorLastFmApiService(client)

        var caughtCancellation = false
        try {
            service.get(mapOf("method" to "user.getinfo", "user" to "Test"))
        } catch (e: CancellationException) {
            caughtCancellation = true
        }
        assertTrue("Ktor service must rethrow CancellationException untouched", caughtCancellation)
    }

    @Test
    fun testKtorServiceSuccessResponseParsing() = runBlocking {
        val mockEngine = MockEngine { request ->
            val userAgent = request.headers[HttpHeaders.UserAgent] ?: ""
            assertTrue("Outbound requests must include User-Agent", userAgent.contains("Chrome/143"))
            respond(
                content = """{"user": {"name": "TestUser"}}""",
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, "application/json"),
            )
        }
        val client = HttpClient(mockEngine) {
            defaultRequest {
                header(HttpHeaders.UserAgent, "Mozilla/5.0 (Linux; Android 16; Pixel 9) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/143.0.0.0 Mobile Safari/537.36")
            }
        }
        val service = KtorLastFmApiService(client)

        val response: LastFmResponse = service.get(mapOf("method" to "user.getinfo", "user" to "TestUser"))
        assertTrue("Response should be successful", response.isSuccessful)
        assertEquals(200, response.statusCode)
        assertTrue("Response body should contain user info", response.responseBody?.string()?.contains("TestUser") == true)
    }
}
