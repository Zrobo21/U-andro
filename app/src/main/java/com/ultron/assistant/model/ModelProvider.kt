package com.ultron.assistant.model

import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject

data class ChatMessage(
    val fromUser: Boolean,
    val text: String,
    val isError: Boolean = false,
    /** Stays on the phone: never sent to Gemini and never saved. */
    val local: Boolean = false
)

sealed interface ModelEvent {
    data class Text(val piece: String) : ModelEvent

    /** All raw parts of the finished turn, including tool calls. */
    data class Done(val parts: List<JSONObject>) : ModelEvent
}

interface ModelProvider {
    fun turn(
        apiKey: String,
        model: String,
        system: String,
        contents: JSONArray,
        tools: JSONArray
    ): Flow<ModelEvent>
}
