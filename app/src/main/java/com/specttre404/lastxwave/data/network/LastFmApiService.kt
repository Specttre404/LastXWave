package com.specttre404.lastxwave.data.network

import io.ktor.client.HttpClient
import io.ktor.client.network.sockets.ConnectTimeoutException
import io.ktor.client.network.sockets.SocketTimeoutException
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.request.forms.submitForm
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.Parameters
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import java.io.IOException
import java.nio.channels.UnresolvedAddressException

data class LastFmResponseBody(val text: String) {
    fun string(): String = text
}

data class LastFmResponse(
    val isSuccessful: Boolean,
    val statusCode: Int,
    val responseBody: LastFmResponseBody?,
) {
    fun code(): Int = statusCode
    fun body(): LastFmResponseBody? = responseBody
}

/**
 * Ktor 3.6.3 backed Last.fm API service (OkHttp 5.5.1 engine).
 * Exposes generic GET/POST matching Last.fm's method parameter routing with 0 retrofit dependencies.
 */
interface LastFmApiService {

    suspend fun get(params: Map<String, String>): LastFmResponse

    suspend fun post(params: Map<String, String>): LastFmResponse

    companion object {
        const val BASE_URL = "https://ws.audioscrobbler.com/"
    }
}

class KtorLastFmApiService(
    private val httpClient: HttpClient,
) : LastFmApiService {

    override suspend fun get(params: Map<String, String>): LastFmResponse {
        return try {
            val response: HttpResponse = httpClient.get("2.0/") {
                params.forEach { (key, value) ->
                    parameter(key, value)
                }
            }
            val text = response.bodyAsText()
            LastFmResponse(
                isSuccessful = response.status.isSuccess(),
                statusCode = response.status.value,
                responseBody = LastFmResponseBody(text),
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            throw e
        } catch (e: ConnectTimeoutException) {
            throw IOException(e.message ?: "Network unreachable", e)
        } catch (e: SocketTimeoutException) {
            throw IOException(e.message ?: "Network unreachable", e)
        } catch (e: HttpRequestTimeoutException) {
            throw IOException(e.message ?: "Network unreachable", e)
        } catch (e: UnresolvedAddressException) {
            throw IOException(e.message ?: "Network unreachable", e)
        } catch (e: Exception) {
            LastFmResponse(
                isSuccessful = false,
                statusCode = 500,
                responseBody = null,
            )
        }
    }

    override suspend fun post(params: Map<String, String>): LastFmResponse {
        return try {
            val response: HttpResponse = httpClient.submitForm(
                url = "2.0/",
                formParameters = Parameters.build {
                    params.forEach { (key, value) ->
                        append(key, value)
                    }
                },
            )
            val text = response.bodyAsText()
            LastFmResponse(
                isSuccessful = response.status.isSuccess(),
                statusCode = response.status.value,
                responseBody = LastFmResponseBody(text),
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            throw e
        } catch (e: ConnectTimeoutException) {
            throw IOException(e.message ?: "Network unreachable", e)
        } catch (e: SocketTimeoutException) {
            throw IOException(e.message ?: "Network unreachable", e)
        } catch (e: HttpRequestTimeoutException) {
            throw IOException(e.message ?: "Network unreachable", e)
        } catch (e: UnresolvedAddressException) {
            throw IOException(e.message ?: "Network unreachable", e)
        } catch (e: Exception) {
            LastFmResponse(
                isSuccessful = false,
                statusCode = 500,
                responseBody = null,
            )
        }
    }
}
