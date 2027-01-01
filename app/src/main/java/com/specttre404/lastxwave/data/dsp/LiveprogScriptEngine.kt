package com.specttre404.lastxwave.data.dsp

data class LiveprogSlider(
    val id: Int,
    val name: String,
    val defaultValue: Float,
    val minValue: Float,
    val maxValue: Float,
    val step: Float,
)

data class LiveprogParsedScript(
    val title: String,
    val sliders: List<LiveprogSlider>,
    val scriptText: String,
)

object LiveprogScriptEngine {

    fun parse(scriptText: String, fallbackTitle: String = "Custom EEL2 Script"): LiveprogParsedScript {
        val sliders = mutableListOf<LiveprogSlider>()
        var scriptTitle = fallbackTitle

        val lines = scriptText.lines()
        for (line in lines) {
            val trimmed = line.trim()
            if (trimmed.startsWith("desc:", ignoreCase = true)) {
                scriptTitle = trimmed.substringAfter(":").trim()
                continue
            }
            if (trimmed.startsWith("slider", ignoreCase = true) && trimmed.contains(":")) {
                // slider1:0< -12,12,0.1 > Gain (dB)
                val sliderNum = trimmed.substring(6, trimmed.indexOf(":")).toIntOrNull() ?: continue
                val rest = trimmed.substringAfter(":")
                val parts = rest.split(">")
                val paramsStr = parts.getOrNull(0)?.replace("<", "")?.trim().orEmpty()
                val labelStr = parts.getOrNull(1)?.trim().orEmpty().ifBlank { "Slider $sliderNum" }

                val paramParts = paramsStr.split(",").map { it.trim() }
                val defaultVal = paramParts.getOrNull(0)?.toFloatOrNull() ?: 0f
                val minVal = paramParts.getOrNull(1)?.toFloatOrNull() ?: -12f
                val maxVal = paramParts.getOrNull(2)?.toFloatOrNull() ?: 12f
                val stepVal = paramParts.getOrNull(3)?.toFloatOrNull() ?: 0.1f

                sliders.add(
                    LiveprogSlider(
                        id = sliderNum,
                        name = labelStr,
                        defaultValue = defaultVal,
                        minValue = minVal,
                        maxValue = maxVal,
                        step = stepVal,
                    ),
                )
            }
        }

        return LiveprogParsedScript(
            title = scriptTitle,
            sliders = sliders,
            scriptText = scriptText,
        )
    }
}
