package com.ultron.assistant.model

import org.json.JSONObject

/** Reads one line of Gemini's server-sent event stream. */
object SseParser {
    fun partsFrom(line: String): List<JSONObject> {
        if (!line.startsWith("data:")) return emptyList()
        val json = runCatching { JSONObject(line.removePrefix("data:").trim()) }.getOrNull()
            ?: return emptyList()
        val parts = json.optJSONArray("candidates")
            ?.optJSONObject(0)
            ?.optJSONObject("content")
            ?.optJSONArray("parts") ?: return emptyList()
        return (0 until parts.length()).mapNotNull { parts.optJSONObject(it) }
    }

    fun visibleText(part: JSONObject): String =
        if (part.optBoolean("thought")) "" else part.optString("text")
}
