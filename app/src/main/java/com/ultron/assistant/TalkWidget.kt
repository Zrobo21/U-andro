package com.ultron.assistant

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews

/** Home screen button that starts a voice conversation. */
class TalkWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val talk = PendingIntent.getActivity(
            context,
            3,
            Intent(context, MainActivity::class.java).setAction(Intent.ACTION_ASSIST),
            PendingIntent.FLAG_IMMUTABLE
        )
        val views = RemoteViews(context.packageName, R.layout.widget)
        views.setOnClickPendingIntent(R.id.talk, talk)
        ids.forEach { manager.updateAppWidget(it, views) }
    }
}
