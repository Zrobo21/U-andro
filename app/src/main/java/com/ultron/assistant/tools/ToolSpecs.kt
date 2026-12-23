package com.ultron.assistant.tools

import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import org.json.JSONArray
import org.json.JSONObject

/** confirm = the user must approve on screen before the tool runs. */
data class ToolSpec(
    val name: String,
    val description: String,
    val params: Map<String, String> = emptyMap(),
    val confirm: Boolean = true
)

object ToolSpecs {
    val all = listOf(
        ToolSpec("open_app", "Open an installed app by name", mapOf("name" to "string")),
        ToolSpec("set_alarm", "Set an alarm in the clock app", mapOf("hour" to "integer", "minute" to "integer", "label" to "string")),
        ToolSpec("set_timer", "Start a countdown timer", mapOf("seconds" to "integer", "label" to "string")),
        ToolSpec("add_reminder", "Notify the user later. time format: yyyy-MM-dd HH:mm, local", mapOf("time" to "string", "text" to "string")),
        ToolSpec("add_calendar_event", "Open a pre-filled calendar event. time format: yyyy-MM-dd HH:mm", mapOf("title" to "string", "time" to "string")),
        ToolSpec("find_contact", "Look up phone numbers of a contact", mapOf("name" to "string")),
        ToolSpec("dial", "Open the dialer with a number; the user presses call", mapOf("number" to "string")),
        ToolSpec("draft_sms", "Open a message draft; the user presses send", mapOf("number" to "string", "text" to "string")),
        ToolSpec("web_search", "Open a web search in the browser. You do not see the results", mapOf("query" to "string")),
        ToolSpec("set_volume", "Set media volume in percent", mapOf("percent" to "integer")),
        ToolSpec("open_settings", "Open a settings screen: wifi, bluetooth, display or sound", mapOf("screen" to "string")),
        ToolSpec("flashlight", "Turn the flashlight on or off", mapOf("on" to "boolean"), confirm = false),
        ToolSpec("media", "Control music: play_pause, next or previous", mapOf("action" to "string"), confirm = false),
        ToolSpec("battery", "Read the battery level", confirm = false),
        ToolSpec("remember", "Save a fact the user asked you to remember", mapOf("text" to "string")),
        ToolSpec("recall", "Search saved memory", mapOf("query" to "string"), confirm = false)
    )

    fun find(name: String): ToolSpec? = all.firstOrNull { it.name == name }

    fun declarations(): JSONArray {
        val list = JSONArray()
        for (tool in all) {
            val declaration = JSONObject()
                .put("name", tool.name)
                .put("description", tool.description)
            if (tool.params.isNotEmpty()) {
                val properties = JSONObject()
                tool.params.forEach { (key, type) -> properties.put(key, JSONObject().put("type", type)) }
                declaration.put(
                    "parameters",
                    JSONObject()
                        .put("type", "object")
                        .put("properties", properties)
                        .put("required", JSONArray(tool.params.keys.toList()))
                )
            }
            list.put(declaration)
        }
        return list
    }
}

private val TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")

/** Epoch milliseconds, or null when the text is not a valid time. */
fun parseTime(text: String, zone: ZoneId = ZoneId.systemDefault()): Long? = runCatching {
    LocalDateTime.parse(text.trim(), TIME_FORMAT).atZone(zone).toInstant().toEpochMilli()
}.getOrNull()
