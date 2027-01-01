package os.student.focus.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import os.student.focus.FocusApp
import os.student.focus.MainActivity
import os.student.focus.R
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object WidgetUpdater {
    fun push(context: Context) {
        val app = context.applicationContext as? FocusApp
        val status = app?.graph?.sessions?.status?.value
        val text = if (status?.active == true) {
            val min = status.remainingMs / 60000
            val sec = (status.remainingMs / 1000) % 60
            String.format(Locale.US, "%d:%02d", min, sec)
        } else {
            "Idle"
        }
        val clock = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
        update(context, FocusWidgetProvider::class.java, R.layout.widget_focus, text, "Focus")
        update(context, ClockWidgetProvider::class.java, R.layout.widget_focus, clock, "Clock")
        val goal = "Study"
        update(context, ProgressWidgetProvider::class.java, R.layout.widget_focus, goal, "Progress")
        update(context, TaskWidgetProvider::class.java, R.layout.widget_focus, "Task", "Next")
    }

    private fun update(context: Context, cls: Class<*>, layout: Int, value: String, label: String) {
        val manager = AppWidgetManager.getInstance(context)
        val component = ComponentName(context, cls)
        val ids = manager.getAppWidgetIds(component)
        if (ids.isEmpty()) return
        val views = RemoteViews(context.packageName, layout)
        views.setTextViewText(R.id.widget_value, value)
        views.setTextViewText(R.id.widget_label, label)
        val open = PendingIntent.getActivity(
            context,
            cls.name.hashCode(),
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        views.setOnClickPendingIntent(R.id.widget_root, open)
        manager.updateAppWidget(ids, views)
    }
}

class FocusWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        WidgetUpdater.push(context)
    }
}

class ClockWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        WidgetUpdater.push(context)
    }
}

class ProgressWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        WidgetUpdater.push(context)
    }
}

class TaskWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        WidgetUpdater.push(context)
    }
}
