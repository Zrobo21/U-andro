package com.ultron.assistant.tools

import android.provider.Telephony
import android.os.Looper
import android.os.Handler
import android.media.RingtoneManager
import android.media.AudioAttributes
import android.os.StatFs
import android.os.Build
import android.net.ConnectivityManager
import android.app.ActivityManager
import android.provider.MediaStore
import android.content.ClipboardManager
import android.content.ClipData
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
            "open_url" -> args.getString("url").let {
                if (it.startsWith("https://")) open(Intent(Intent.ACTION_VIEW, Uri.parse(it)), "Opened")
                else "Failed: only https"
            }
            "navigate" -> open(Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=" + Uri.encode(args.getString("place")))), "Maps opened")
            "youtube_search" -> open(
                Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/results?search_query=" + Uri.encode(args.getString("query")))),
                "YouTube opened"
            )
            "share_text" -> open(
                Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, args.getString("text")), "Share"),
                "Share sheet opened"
            )
            "email_draft" -> open(
                Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:"))
                    .putExtra(Intent.EXTRA_EMAIL, arrayOf(args.getString("to")))
                    .putExtra(Intent.EXTRA_SUBJECT, args.getString("subject"))
                    .putExtra(Intent.EXTRA_TEXT, args.getString("body")),
                "Draft opened; not sent"
            )
            "open_camera" -> open(Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA), "Camera opened")
            "copy_text" -> {
                context.getSystemService(ClipboardManager::class.java)
                    .setPrimaryClip(ClipData.newPlainText("ULTRON", args.getString("text")))
                "Copied"
            }
            "ring_phone" -> {
                val tone = RingtoneManager.getRingtone(context, RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM))
                tone.audioAttributes = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build()
                tone.play()
                Handler(Looper.getMainLooper()).postDelayed({ tone.stop() }, 10_000)
                "Ringing"
            }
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
            else -> extra(name, args.optString("q"))
        }
    } catch (e: Exception) {
        "Failed: ${e.message}"
    }

    fun readSms(): String {
        val cursor = context.contentResolver.query(
            Telephony.Sms.Inbox.CONTENT_URI, arrayOf("address", "body"), null, null, "date DESC"
        ) ?: return "Failed: cannot read SMS"
        val found = cursor.use { c ->
            buildList {
                while (c.moveToNext() && size < 5) {
                    add("${c.getString(0)}: ${LocalCommands.maskCodes(c.getString(1) ?: "")}")
                }
            }
        }
        return found.joinToString("\n\n").ifEmpty { "No SMS" }
    }

    private fun extra(name: String, q: String): String {
        val e = Uri.encode(q)
        fun view(url: String) = open(Intent(Intent.ACTION_VIEW, Uri.parse(url)), "Opened")
        fun app(category: String) = open(Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, category), "Opened")
        fun screen(action: String) = open(Intent(action), "Screen opened")
        val audio = context.getSystemService(AudioManager::class.java)
        return when (name) {
            "current_time" -> java.time.ZonedDateTime.now().toString()
            "storage_info" -> "Free storage: ${StatFs(context.filesDir.path).availableBytes / 1_000_000} MB"
            "ram_info" -> {
                val info = ActivityManager.MemoryInfo()
                context.getSystemService(ActivityManager::class.java).getMemoryInfo(info)
                "Free RAM: ${info.availMem / 1_000_000} MB"
            }
            "network_info" ->
                if (context.getSystemService(ConnectivityManager::class.java).activeNetwork != null) "Network connected"
                else "No network"
            "device_info" -> "${Build.MANUFACTURER} ${Build.MODEL}, Android ${Build.VERSION.RELEASE}"
            "volume_level" -> "Volume ${audio.getStreamVolume(AudioManager.STREAM_MUSIC)} of ${audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC)}"
            "list_apps" -> context.packageManager
                .queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
                .joinToString { it.loadLabel(context.packageManager).toString() }
            "list_reminders" -> database.reminders()
                .joinToString("\n") { "${it.id}: ${it.text} at ${java.util.Date(it.at)}" }
                .ifEmpty { "No reminders" }
            "delete_reminder" -> {
                val id = q.toLongOrNull()
                if (id == null || database.reminders().none { it.id == id }) "Failed: no such reminder"
                else {
                    Reminders.cancel(context, id)
                    database.deleteReminder(id)
                    "Reminder deleted"
                }
            }
            "forget_memory" -> {
                val found = if (q.isBlank()) emptyList() else database.notes(q)
                if (found.size == 1) {
                    database.forget(found[0].id)
                    "Deleted: ${found[0].text}"
                } else "Failed: ${found.size} matches, delete it in Settings"
            }
            "volume_step" -> {
                val direction = when (q.lowercase()) {
                    "up" -> AudioManager.ADJUST_RAISE
                    "down" -> AudioManager.ADJUST_LOWER
                    "mute" -> AudioManager.ADJUST_MUTE
                    else -> return "Failed: use up, down or mute"
                }
                audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, direction, AudioManager.FLAG_SHOW_UI)
                "Volume changed"
            }
            "open_calculator" -> app(Intent.CATEGORY_APP_CALCULATOR)
            "open_gallery" -> app(Intent.CATEGORY_APP_GALLERY)
            "open_contacts" -> app(Intent.CATEGORY_APP_CONTACTS)
            "open_calendar" -> app(Intent.CATEGORY_APP_CALENDAR)
            "open_messages" -> app(Intent.CATEGORY_APP_MESSAGING)
            "open_files" -> app(Intent.CATEGORY_APP_FILES)
            "open_music" -> app(Intent.CATEGORY_APP_MUSIC)
            "open_browser" -> app(Intent.CATEGORY_APP_BROWSER)
            "open_email" -> app(Intent.CATEGORY_APP_EMAIL)
            "show_alarms" -> screen(AlarmClock.ACTION_SHOW_ALARMS)
            "record_video" -> screen(MediaStore.INTENT_ACTION_VIDEO_CAMERA)
            "add_contact" -> open(
                Intent(Intent.ACTION_INSERT, ContactsContract.Contacts.CONTENT_URI)
                    .putExtra(ContactsContract.Intents.Insert.NAME, q),
                "Form opened; not saved yet"
            )
            "play_song" -> open(
                Intent(MediaStore.INTENT_ACTION_MEDIA_PLAY_FROM_SEARCH).putExtra(SearchManager.QUERY, q),
                "Music app asked to play"
            )
            "play_store_search" -> view("https://play.google.com/store/search?q=$e")
            "wikipedia_search" -> view("https://en.wikipedia.org/w/index.php?search=$e")
            "weather_search" -> view("https://www.google.com/search?q=weather+$e")
            "news_search" -> view("https://news.google.com/search?q=$e")
            "translate_text" -> view("https://translate.google.com/?sl=auto&tl=en&text=$e")
            "directions" -> view("https://www.google.com/maps/dir/?api=1&destination=$e")
            "whatsapp_draft" -> view("https://wa.me/?text=$e")
            "airplane_settings" -> screen(Settings.ACTION_AIRPLANE_MODE_SETTINGS)
            "location_settings" -> screen(Settings.ACTION_LOCATION_SOURCE_SETTINGS)
            "data_settings" -> screen(Settings.ACTION_DATA_USAGE_SETTINGS)
            "battery_saver_settings" -> screen(Settings.ACTION_BATTERY_SAVER_SETTINGS)
            "storage_settings" -> screen(Settings.ACTION_INTERNAL_STORAGE_SETTINGS)
            else -> "Failed: unknown tool"
        }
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
