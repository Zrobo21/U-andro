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
        ToolSpec("open_url", "Open an https web address", mapOf("url" to "string")),
        ToolSpec("navigate", "Show a place in the maps app", mapOf("place" to "string")),
        ToolSpec("youtube_search", "Search YouTube", mapOf("query" to "string")),
        ToolSpec("share_text", "Share text with another app", mapOf("text" to "string")),
        ToolSpec("email_draft", "Open an email draft", mapOf("to" to "string", "subject" to "string", "body" to "string")),
        ToolSpec("open_camera", "Open the camera app"),
        ToolSpec("copy_text", "Copy text to the clipboard", mapOf("text" to "string")),
        ToolSpec("current_time", "Tell the date and time", emptyMap(), confirm = false),
        ToolSpec("storage_info", "Check free storage", emptyMap(), confirm = false),
        ToolSpec("ram_info", "Check free RAM", emptyMap(), confirm = false),
        ToolSpec("network_info", "Check the internet connection", emptyMap(), confirm = false),
        ToolSpec("device_info", "Tell phone model and Android version", emptyMap(), confirm = false),
        ToolSpec("volume_level", "Read media volume", emptyMap(), confirm = false),
        ToolSpec("list_apps", "List installed apps", emptyMap(), confirm = true),
        ToolSpec("list_reminders", "List pending reminders with ids", emptyMap(), confirm = true),
        ToolSpec("delete_reminder", "Delete a reminder by id", mapOf("q" to "string"), confirm = true),
        ToolSpec("forget_memory", "Delete one saved memory matching words", mapOf("q" to "string"), confirm = true),
        ToolSpec("volume_step", "Change volume: up, down or mute", mapOf("q" to "string"), confirm = true),
        ToolSpec("open_calculator", "Open calculator", emptyMap(), confirm = false),
        ToolSpec("open_gallery", "Open gallery", emptyMap(), confirm = false),
        ToolSpec("open_contacts", "Open contacts app", emptyMap(), confirm = false),
        ToolSpec("open_calendar", "Open calendar app", emptyMap(), confirm = false),
        ToolSpec("open_messages", "Open messages app", emptyMap(), confirm = false),
        ToolSpec("open_files", "Open file manager", emptyMap(), confirm = false),
        ToolSpec("open_music", "Open music app", emptyMap(), confirm = false),
        ToolSpec("open_browser", "Open web browser", emptyMap(), confirm = false),
        ToolSpec("open_email", "Open email app", emptyMap(), confirm = false),
        ToolSpec("show_alarms", "Show all alarms", emptyMap(), confirm = false),
        ToolSpec("record_video", "Open video camera", emptyMap(), confirm = false),
        ToolSpec("add_contact", "Open the new contact form with a name", mapOf("q" to "string"), confirm = true),
        ToolSpec("play_song", "Play a song or artist", mapOf("q" to "string"), confirm = false),
        ToolSpec("play_store_search", "Search the Play Store", mapOf("q" to "string"), confirm = false),
        ToolSpec("wikipedia_search", "Search Wikipedia", mapOf("q" to "string"), confirm = false),
        ToolSpec("weather_search", "Show weather for a place", mapOf("q" to "string"), confirm = false),
        ToolSpec("news_search", "Show news about a topic", mapOf("q" to "string"), confirm = false),
        ToolSpec("translate_text", "Open Google Translate with text", mapOf("q" to "string"), confirm = true),
        ToolSpec("directions", "Directions to a place", mapOf("q" to "string"), confirm = false),
        ToolSpec("whatsapp_draft", "Write a WhatsApp message; user picks the person", mapOf("q" to "string"), confirm = true),
        ToolSpec("airplane_settings", "Open airplane mode settings", emptyMap(), confirm = false),
        ToolSpec("location_settings", "Open location settings", emptyMap(), confirm = false),
        ToolSpec("data_settings", "Open mobile data usage", emptyMap(), confirm = false),
        ToolSpec("battery_saver_settings", "Open battery saver settings", emptyMap(), confirm = false),
        ToolSpec("storage_settings", "Open storage settings", emptyMap(), confirm = false),
        ToolSpec("ring_phone", "Ring loudly for 10 seconds to find the phone", confirm = false),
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
