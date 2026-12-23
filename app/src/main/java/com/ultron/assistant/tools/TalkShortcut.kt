package com.ultron.assistant.tools

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.ultron.assistant.MainActivity
import com.ultron.assistant.R

/** An always-visible notification: one tap starts a voice conversation. */
object TalkShortcut {
    fun update(context: Context, show: Boolean) {
        val manager = context.getSystemService(NotificationManager::class.java)
        if (!show) {
            manager.cancel(-1)
            return
        }
        manager.createNotificationChannel(
            NotificationChannel("talk", "Talk shortcut", NotificationManager.IMPORTANCE_LOW)
        )
        val talk = PendingIntent.getActivity(
            context,
            1,
            Intent(context, MainActivity::class.java).setAction(Intent.ACTION_ASSIST),
            PendingIntent.FLAG_IMMUTABLE
        )
        val notification = Notification.Builder(context, "talk")
            .setSmallIcon(R.drawable.ic_launcher)
            .setContentTitle("ULTRON ready")
            .setContentText("Kotha bolte tap korun")
            .setContentIntent(talk)
            .setOngoing(true)
            .build()
        manager.notify(-1, notification)
    }
}
