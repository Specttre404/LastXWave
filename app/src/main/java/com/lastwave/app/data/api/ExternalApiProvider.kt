package com.lastwave.app.data.api

enum class ExternalApiProvider(
    val id: String,
    val displayName: String,
    val defaultBaseUrl: String,
    val defaultModel: String,
    val suggestedModels: List<String>,
    val requiresKey: Boolean,
) {
    NONE(
        id = "none",
        displayName = "Disabled (100% Offline)",
        defaultBaseUrl = "",
        defaultModel = "",
        suggestedModels = emptyList(),
        requiresKey = false,
    ),
    GEMINI(
        id = "gemini",
        displayName = "Google Gemini API",
        defaultBaseUrl = "https://generativelanguage.googleapis.com/v1beta",
        defaultModel = "gemini-4.0-pro",
        suggestedModels = listOf("gemini-4.0-pro", "gemini-4.0-flash", "gemini-3.0-pro", "gemini-2.5-pro", "gemini-2.5-flash"),
        requiresKey = true,
    ),
    OPENAI(
        id = "openai",
        displayName = "OpenAI API",
        defaultBaseUrl = "https://api.openai.com/v1",
        defaultModel = "gpt-5",
        suggestedModels = listOf("gpt-5", "gpt-5-mini", "gpt-4.1", "o3-mini"),
        requiresKey = true,
    ),
    CLAUDE(
        id = "claude",
        displayName = "Anthropic Claude API",
        defaultBaseUrl = "https://api.anthropic.com/v1",
        defaultModel = "claude-4-sonnet",
        suggestedModels = listOf("claude-4-opus", "claude-4-sonnet", "claude-3-7-sonnet-latest"),
        requiresKey = true,
    ),
    OPENROUTER(
        id = "openrouter",
        displayName = "OpenRouter Gateway",
        defaultBaseUrl = "https://openrouter.ai/api/v1",
        defaultModel = "google/gemini-4.0-pro",
        suggestedModels = listOf("google/gemini-4.0-pro", "anthropic/claude-4-sonnet", "openai/gpt-5", "deepseek/deepseek-r1"),
        requiresKey = true,
    ),
    GROQ(
        id = "groq",
        displayName = "Groq Fast Inference",
        defaultBaseUrl = "https://api.groq.com/openai/v1",
        defaultModel = "llama-3.3-70b-versatile",
        suggestedModels = listOf("llama-3.3-70b-versatile", "deepseek-r1-distill-llama-70b"),
        requiresKey = true,
    ),
    DEEPSEEK(
        id = "deepseek",
        displayName = "DeepSeek API",
        defaultBaseUrl = "https://api.deepseek.com/v1",
        defaultModel = "deepseek-chat",
        suggestedModels = listOf("deepseek-chat", "deepseek-reasoner"),
        requiresKey = true,
    ),
    OLLAMA(
        id = "ollama",
        displayName = "Local Ollama / LM Studio",
        defaultBaseUrl = "http://127.0.0.1:11434/v1",
        defaultModel = "llama3.2",
        suggestedModels = listOf("llama3.2", "qwen2.5", "gemma3"),
        requiresKey = false,
    ),
    CUSTOM(
        id = "custom",
        displayName = "Custom Endpoint",
        defaultBaseUrl = "",
        defaultModel = "",
        suggestedModels = emptyList(),
        requiresKey = false,
    );

    companion object {
        fun fromId(id: String?): ExternalApiProvider {
            if (id.isNullOrBlank()) return NONE
            return entries.firstOrNull { it.id.equals(id, ignoreCase = true) || it.name.equals(id, ignoreCase = true) } ?: NONE
        }
    }
}

fun buildModelsProbeUrl(provider: ExternalApiProvider, customBaseUrl: String): String {
    if (provider == ExternalApiProvider.NONE) return ""
    val base = customBaseUrl.trim().ifBlank { provider.defaultBaseUrl }.trimEnd('/')
    if (base.isEmpty()) return ""
    return if (base.endsWith("/models")) base else "$base/models"
}

fun buildCompletionEndpointUrl(provider: ExternalApiProvider, customBaseUrl: String, modelId: String): String {
    if (provider == ExternalApiProvider.NONE) return ""
    val base = customBaseUrl.trim().ifBlank { provider.defaultBaseUrl }.trimEnd('/')
    if (base.isEmpty()) return ""

    return when (provider) {
        ExternalApiProvider.NONE -> ""
        ExternalApiProvider.GEMINI -> {
            val model = modelId.trim().ifBlank { provider.defaultModel }
            val suffix = ":generateContent"
            val targetBase = if (base.endsWith("/models")) base else "$base/models"
            if (targetBase.endsWith(suffix)) targetBase else "$targetBase/$model$suffix"
        }
        ExternalApiProvider.CLAUDE -> {
            if (base.endsWith("/messages")) base else "$base/messages"
        }
        else -> {
            if (base.endsWith("/chat/completions")) base else "$base/chat/completions"
        }
    }
}

fun extractCompletionText(provider: ExternalApiProvider, responseBody: String): String? {
    if (responseBody.isBlank() || provider == ExternalApiProvider.NONE) return null
    return runCatching {
        val json = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }
        val root = json.parseToJsonElement(responseBody) as? kotlinx.serialization.json.JsonObject ?: return@runCatching null

        when (provider) {
            ExternalApiProvider.GEMINI -> {
                val candidates = root["candidates"] as? kotlinx.serialization.json.JsonArray
                val firstCandidate = candidates?.getOrNull(0) as? kotlinx.serialization.json.JsonObject
                val content = firstCandidate?.get("content") as? kotlinx.serialization.json.JsonObject
                val parts = content?.get("parts") as? kotlinx.serialization.json.JsonArray
                val firstPart = parts?.getOrNull(0) as? kotlinx.serialization.json.JsonObject
                (firstPart?.get("text") as? kotlinx.serialization.json.JsonPrimitive)?.content
            }
            ExternalApiProvider.CLAUDE -> {
                val contentArray = root["content"] as? kotlinx.serialization.json.JsonArray
                val firstItem = contentArray?.getOrNull(0) as? kotlinx.serialization.json.JsonObject
                (firstItem?.get("text") as? kotlinx.serialization.json.JsonPrimitive)?.content
            }
            else -> {
                val choices = root["choices"] as? kotlinx.serialization.json.JsonArray
                val firstChoice = choices?.getOrNull(0) as? kotlinx.serialization.json.JsonObject
                val message = firstChoice?.get("message") as? kotlinx.serialization.json.JsonObject
                (message?.get("content") as? kotlinx.serialization.json.JsonPrimitive)?.content
            }
        }
    }.getOrNull()
}
