package com.ultron.assistant.tools

import com.ultron.assistant.data.SecureStore
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import com.ultron.assistant.MainActivity
import com.ultron.assistant.R
import com.ultron.assistant.data.Database
import com.ultron.assistant.data.Reminder

object Reminders {
    fun cancel(context: Context, id: Long) {
        PendingIntent.getBroadcast(
            context,
            id.toInt(),
            Intent(context, ReminderReceiver::class.java),
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )?.let { context.getSystemService(AlarmManager::class.java).cancel(it) }
    }

    fun schedule(context: Context, reminder: Reminder) {
        val intent = Intent(context, ReminderReceiver::class.java)
            .putExtra("id", reminder.id)
            .putExtra("text", reminder.text)
        val pending = PendingIntent.getBroadcast(
            context,
            reminder.id.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val alarms = context.getSystemService(AlarmManager::class.java)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarms.canScheduleExactAlarms()) {
            alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, reminder.at, pending)
        } else {
            alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, reminder.at, pending)
        }
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val database = Database.get(context)
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            // Alarms are lost on reboot, so set them again.
            TalkShortcut.update(context, SecureStore(context).shortcut)
            database.reminders().forEach { Reminders.schedule(context, it) }
            return
        }
        val id = intent.getLongExtra("id", 0)
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel("reminders", "Reminders", NotificationManager.IMPORTANCE_HIGH)
        )
        val open = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE
        )
        val notification = Notification.Builder(context, "reminders")
            .setSmallIcon(R.drawable.ic_launcher)
            .setContentTitle("ULTRON reminder")
            .setContentText(intent.getStringExtra("text"))
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        manager.notify(id.toInt(), notification)
        database.deleteReminder(id)
    }
}
