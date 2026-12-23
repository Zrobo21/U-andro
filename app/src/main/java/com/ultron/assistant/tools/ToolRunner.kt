package com.ultron.assistant.tools

import android.app.SearchManager
import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.os.BatteryManager
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.provider.ContactsContract
import android.provider.Settings
import android.view.KeyEvent
import com.ultron.assistant.data.Database
import org.json.JSONObject

/** Runs one approved tool and returns a short result for the model. */
class ToolRunner(private val context: Context, private val database: Database) {

    fun run(name: String, args: JSONObject): String = try {
        when (name) {
            "open_app" -> openApp(args.getString("name"))
            "set_alarm" -> setAlarm(args.getInt("hour"), args.getInt("minute"), args.optString("label"))
            "set_timer" -> setTimer(args.getInt("seconds"), args.optString("label"))
            "add_reminder" -> addReminder(args.getString("time"), args.getString("text"))
            "add_calendar_event" -> addEvent(args.getString("title"), args.getString("time"))
            "find_contact" -> findContact(args.getString("name"))
            "dial" -> open(Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", args.getString("number"), null)), "Dialer opened; not called yet")
            "draft_sms" -> open(
                Intent(Intent.ACTION_SENDTO, Uri.fromParts("smsto", args.getString("number"), null))
                    .putExtra("sms_body", args.getString("text")),
                "Draft opened; not sent yet"
            )
            "web_search" -> open(
                Intent(Intent.ACTION_WEB_SEARCH).putExtra(SearchManager.QUERY, args.getString("query")),
                "Search opened in browser"
            )
            "set_volume" -> setVolume(args.getInt("percent"))
            "open_settings" -> openSettings(args.getString("screen"))
            "flashlight" -> flashlight(args.getBoolean("on"))
            "media" -> media(args.getString("action"))
            "battery" -> "Battery: " + context.getSystemService(BatteryManager::class.java)
                .getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) + "%"
            "remember" -> {
                database.remember(args.getString("text"))
                "Saved"
            }
            "recall" -> database.notes(args.getString("query"))
                .joinToString("\n") { it.text }
                .ifEmpty { "Nothing found" }
            else -> "Failed: unknown tool"
        }
    } catch (e: Exception) {
        "Failed: ${e.message}"
    }

    private fun open(intent: Intent, success: String): String {
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        return success
    }

    private fun openApp(name: String): String {
        val packages = context.packageManager
        val launchable = packages.queryIntentActivities(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0
        )
        val wanted = name.trim()
        if (wanted.isEmpty()) return "Failed: no app name"
        val match = launchable.firstOrNull { it.loadLabel(packages).toString().equals(wanted, true) }
            ?: launchable.firstOrNull { it.loadLabel(packages).toString().contains(wanted, true) }
            ?: return "Failed: app not found"
        val intent = packages.getLaunchIntentForPackage(match.activityInfo.packageName)
            ?: return "Failed: cannot open"
        return open(intent, "Opened ${match.loadLabel(packages)}")
    }

    private fun setAlarm(hour: Int, minute: Int, label: String): String {
        if (hour !in 0..23 || minute !in 0..59) return "Failed: invalid time"
        val intent = Intent(AlarmClock.ACTION_SET_ALARM)
            .putExtra(AlarmClock.EXTRA_HOUR, hour)
            .putExtra(AlarmClock.EXTRA_MINUTES, minute)
            .putExtra(AlarmClock.EXTRA_MESSAGE, label)
        return open(intent, "Alarm request sent to the clock app")
    }

    private fun setTimer(seconds: Int, label: String): String {
        if (seconds !in 1..86400) return "Failed: invalid length"
        val intent = Intent(AlarmClock.ACTION_SET_TIMER)
            .putExtra(AlarmClock.EXTRA_LENGTH, seconds)
            .putExtra(AlarmClock.EXTRA_MESSAGE, label)
        return open(intent, "Timer request sent to the clock app")
    }

    private fun addReminder(time: String, text: String): String {
        val at = parseTime(time) ?: return "Failed: time must be yyyy-MM-dd HH:mm"
        if (at <= System.currentTimeMillis()) return "Failed: that time has passed"
        Reminders.schedule(context, database.addReminder(at, text))
        return "Reminder set for $time"
    }

    private fun addEvent(title: String, time: String): String {
        val at = parseTime(time) ?: return "Failed: time must be yyyy-MM-dd HH:mm"
        val intent = Intent(Intent.ACTION_INSERT, CalendarContract.Events.CONTENT_URI)
            .putExtra(CalendarContract.Events.TITLE, title)
            .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, at)
        return open(intent, "Event form opened; the user must save it")
    }

    private fun findContact(name: String): String {
        if (name.isBlank()) return "Failed: no name"
        val phone = ContactsContract.CommonDataKinds.Phone.NUMBER
        val display = ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME
        val cursor = context.contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            arrayOf(display, phone),
            "$display LIKE ?",
            arrayOf("%$name%"),
            null
        ) ?: return "Failed: cannot read contacts"
        val found = cursor.use { c ->
            buildList { while (c.moveToNext() && size < 5) add("${c.getString(0)}: ${c.getString(1)}") }
        }
        return found.joinToString("\n").ifEmpty { "No contact found" }
    }

    private fun setVolume(percent: Int): String {
        val audio = context.getSystemService(AudioManager::class.java)
        val max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        audio.setStreamVolume(AudioManager.STREAM_MUSIC, max * percent.coerceIn(0, 100) / 100, 0)
        return "Volume set"
    }

    private fun openSettings(screen: String): String {
        val action = when (screen.lowercase()) {
            "wifi" -> Settings.ACTION_WIFI_SETTINGS
            "bluetooth" -> Settings.ACTION_BLUETOOTH_SETTINGS
            "display" -> Settings.ACTION_DISPLAY_SETTINGS
            "sound" -> Settings.ACTION_SOUND_SETTINGS
            else -> return "Failed: unknown screen"
        }
        return open(Intent(action), "Settings opened")
    }

    private fun flashlight(on: Boolean): String {
        val camera = context.getSystemService(CameraManager::class.java)
        val id = camera.cameraIdList.firstOrNull {
            camera.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        } ?: return "Failed: no flashlight"
        camera.setTorchMode(id, on)
        return if (on) "Flashlight on" else "Flashlight off"
    }

    private fun media(action: String): String {
        val key = when (action) {
            "play_pause" -> KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE
            "next" -> KeyEvent.KEYCODE_MEDIA_NEXT
            "previous" -> KeyEvent.KEYCODE_MEDIA_PREVIOUS
            else -> return "Failed: unknown action"
        }
        val audio = context.getSystemService(AudioManager::class.java)
        audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, key))
        audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, key))
        return "Media key sent"
    }
}
