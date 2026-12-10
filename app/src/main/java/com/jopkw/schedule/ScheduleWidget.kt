package com.jopkw.schedule

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import java.util.Calendar

class ScheduleWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, mgr: AppWidgetManager, ids: IntArray) {
        refresh(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_REFRESH,
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_DATE_CHANGED -> refresh(context)
        }
    }

    companion object {
        const val ACTION_REFRESH = "com.jopkw.schedule.REFRESH"

        private fun refreshIntent(context: Context): PendingIntent {
            val i = Intent(context, ScheduleWidget::class.java).setAction(ACTION_REFRESH)
            return PendingIntent.getBroadcast(
                context, 0, i,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        fun refresh(context: Context) {
            val mgr = AppWidgetManager.getInstance(context)
            val ids = mgr.getAppWidgetIds(ComponentName(context, ScheduleWidget::class.java))
            if (ids.isEmpty()) return

            val ui = Schedule.compute(Calendar.getInstance())
            val pi = refreshIntent(context)

            val rv = RemoteViews(context.packageName, R.layout.widget)
            rv.setTextViewText(R.id.head, ui.head)
            rv.setTextViewText(R.id.main, ui.main)
            rv.setTextViewText(R.id.sub, ui.sub)
            rv.setTextViewText(R.id.next, ui.next)
            rv.setTextViewText(R.id.tmr, ui.tomorrow)
            rv.setViewVisibility(R.id.sub, if (ui.sub.isEmpty()) View.GONE else View.VISIBLE)
            rv.setViewVisibility(R.id.next, if (ui.next.isEmpty()) View.GONE else View.VISIBLE)
            rv.setOnClickPendingIntent(R.id.root, pi)
            mgr.updateAppWidget(ids, rv)

            // Наступне оновлення — рівно на межі уроку/перерви
            val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            am.setAndAllowWhileIdle(AlarmManager.RTC, ui.nextAtMillis, pi)
        }
    }
}
