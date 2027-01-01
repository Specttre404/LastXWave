package com.specttre404.lastxwave.data.feedback

import androidx.compose.runtime.Immutable
import com.specttre404.lastxwave.util.PrivacyAndAdShield
import com.specttre404.lastxwave.util.runCatchingCancellable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import javax.inject.Inject
import javax.inject.Singleton

@Immutable
enum class FeatureCategory(val label: String, val githubLabel: String) {
    PLAYBACK_DSP("Playback & DSP", "audio-dsp"),
    LYRICS("Lyrics & Sync", "lyrics"),
    UI_OPTICS("Harmonic Glass UI", "ui-ux"),
    DOWNLOADS("Downloads & Ringtone", "downloads"),
    OTHER("General Feature", "enhancement");

    companion object {
        fun fromLabel(label: String): FeatureCategory =
            entries.firstOrNull { it.label == label } ?: OTHER
    }
}

object GitHubFeatureRequestClient {
    const val TARGET_REPO = "Specttre404/LastXWave"
    const val NEW_ISSUE_WEB_URL = "https://github.com/Specttre404/LastXWave/issues/new"
    const val CREATE_ISSUE_API_URL = "https://api.github.com/repos/Specttre404/LastXWave/issues"

    fun formatIssueBody(
        description: String,
        category: FeatureCategory,
        includeDeviceInfo: Boolean,
        appVersion: String,
        androidVersion: String,
        refreshRateHz: Int,
        colorSpace: String,
    ): String {
        val redactedDescription = PrivacyAndAdShield.redactSensitiveData(description.trim())
        val sb = StringBuilder()
        sb.append("### Feature Description\n\n").append(redactedDescription).append("\n\n")
        sb.append("### Category\n`").append(category.label).append("` (`").append(category.githubLabel).append("`)\n\n")

        if (includeDeviceInfo) {
            sb.append("### Device & LastXWave Telemetry\n")
            sb.append("- **App Version:** ").append(appVersion).append("\n")
            sb.append("- **Android OS:** ").append(androidVersion).append("\n")
            sb.append("- **Display Mode:** ").append(refreshRateHz).append(" Hz (").append(colorSpace).append(")\n")
            sb.append("- **Native Stack:** Native C++20 Oboe • Media3 FFmpeg • libsoxr • TagLib • Room 3\n")
        }
        return sb.toString()
    }

    fun buildPrefilledIssueUrl(
        title: String,
        body: String,
        category: FeatureCategory,
    ): String {
        val encTitle = java.net.URLEncoder.encode(title.trim(), "UTF-8")
        val encBody = java.net.URLEncoder.encode(body.trim(), "UTF-8")
        val encLabels = java.net.URLEncoder.encode("enhancement,${category.githubLabel}", "UTF-8")
        return "$NEW_ISSUE_WEB_URL?labels=$encLabels&title=$encTitle&body=$encBody"
    }
}

@Singleton
class DirectGitHubIssueSubmitter @Inject constructor(
    private val okHttpClient: dagger.Lazy<OkHttpClient>,
) {
    suspend fun submitDirectToGitHub(
        personalAccessToken: String,
        title: String,
        body: String,
        category: FeatureCategory,
    ): Result<String> = withContext(Dispatchers.IO) {
        if (personalAccessToken.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("GitHub Token is empty"))
        }
        runCatchingCancellable {
            val jsonBody = buildJsonObject {
                put("title", title.trim())
                put("body", body.trim())
                put("labels", buildJsonArray {
                    add(kotlinx.serialization.json.JsonPrimitive("enhancement"))
                    add(kotlinx.serialization.json.JsonPrimitive(category.githubLabel))
                })
            }
            val mediaType = "application/vnd.github+json; charset=utf-8".toMediaType()
            val requestBody = jsonBody.toString().toRequestBody(mediaType)

            val req = Request.Builder()
                .url(GitHubFeatureRequestClient.CREATE_ISSUE_API_URL)
                .header("Authorization", "Bearer ${personalAccessToken.trim()}")
                .header("Accept", "application/vnd.github+json")
                .header("X-GitHub-Api-Version", "2022-11-28")
                .header("User-Agent", "LastXWave/Android")
                .post(requestBody)
                .build()

            okHttpClient.get().newCall(req).execute().use { res ->
                val responseStr = res.body?.string().orEmpty()
                if (res.isSuccessful) {
                    val root = Json.parseToJsonElement(responseStr).jsonObject
                    val htmlUrl = root["html_url"]?.jsonPrimitive?.content
                        ?: "https://github.com/${GitHubFeatureRequestClient.TARGET_REPO}/issues"
                    Result.success(htmlUrl)
                } else {
                    Result.failure(IllegalStateException("GitHub API HTTP ${res.code}: ${res.message}"))
                }
            }
        }.getOrElse { Result.failure(it) }
    }
}
