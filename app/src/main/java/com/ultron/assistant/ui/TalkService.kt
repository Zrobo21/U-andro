package com.ultron.assistant.ui

import com.ultron.assistant.tools.ToolRunner
import com.ultron.assistant.data.Database
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import com.ultron.assistant.R
import com.ultron.assistant.data.SecureStore
import com.ultron.assistant.model.GeminiProvider
import com.ultron.assistant.model.ModelEvent
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

private const val STOP = "stop"
private const val HOUR = 60 * 60 * 1000L

/** Screen-off mode: answers sentences that contain "Ultron". Chat only, no phone actions. */
class TalkService : Service() {
    private val scope = MainScope()
    private val handler = Handler(Looper.getMainLooper())
    private var voice: Voice? = null
    private var lock: PowerManager.WakeLock? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        show()
        if (voice == null) {
            lock = getSystemService(PowerManager::class.java)
                .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "ultron:talk")
                .apply { acquire(HOUR) }
            voice = Voice(
                this,
                onListening = {},
                onSpeaking = {},
                onHeard = { heard(it) },
                onProblem = { listenSoon() },
                onFinished = { listenSoon() }
            )
            listenSoon()
            // Stop by itself after an hour to protect the battery.
            handler.postDelayed({ stopSelf() }, HOUR)
        }
        return START_NOT_STICKY
    }

    private fun show() {
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel("listen", "Screen-off mode", NotificationManager.IMPORTANCE_LOW)
        )
        val stop = PendingIntent.getService(
            this, 2, Intent(this, TalkService::class.java).setAction(STOP), PendingIntent.FLAG_IMMUTABLE
        )
        val notification = Notification.Builder(this, "listen")
            .setSmallIcon(R.drawable.ic_launcher)
            .setContentTitle("ULTRON shunchhe (tap = bondho)")
            .setContentText("Bolun: Ultron, ...")
            .setContentIntent(stop)
            .setOngoing(true)
            .build()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            startForeground(2, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE)
        } else {
            startForeground(2, notification)
        }
    }

    private fun listenSoon() {
        handler.postDelayed({ voice?.listen(SecureStore(this).speechLanguage) }, 700)
    }

    private fun heard(text: String) {
        val store = SecureStore(this)
        val key = store.apiKey()
        val called = text.contains("ultron", true) || text.contains("আলট্রন")
        if (called && listOf("ring", "kothay", "কোথায়").any { text.contains(it, true) }) {
            ToolRunner(this, Database.get(this)).run("ring_phone", JSONObject())
            handler.postDelayed({ listenSoon() }, 11_000)
            return
        }
        if (!called || key == null) {
            listenSoon()
            return
        }
        scope.launch {
            val reply = StringBuilder()
            try {
                val contents = JSONArray().put(
                    JSONObject().put("role", "user")
                        .put("parts", JSONArray().put(JSONObject().put("text", text)))
                )
                GeminiProvider().turn(
                    key, store.model,
                    "You are ULTRON. Answer briefly in the user's language. You cannot do phone actions now.",
                    contents, JSONArray()
                ).collect { if (it is ModelEvent.Text) reply.append(it.piece) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                reply.append("Uttor ante parini.")
            }
            if (voice?.speak(reply.toString(), store.speechLanguage) != true) listenSoon()
        }
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        scope.cancel()
        voice?.shutdown()
        voice = null
        if (lock?.isHeld == true) lock?.release()
        super.onDestroy()
    }
}
