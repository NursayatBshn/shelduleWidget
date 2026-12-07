package com.se2521.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Build
import android.view.View
import android.widget.RemoteViews

class ScheduleWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (appWidgetId in appWidgetIds) {
            updateWidget(context, appWidgetManager, appWidgetId)
        }
        scheduleNextUpdate(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH) {
            refreshAll(context)
        }
    }

    companion object {
        const val ACTION_REFRESH = "com.se2521.widget.ACTION_REFRESH"

        fun refreshAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, ScheduleWidgetProvider::class.java))
            for (id in ids) {
                updateWidget(context, manager, id)
            }
            scheduleNextUpdate(context)
        }

        fun updateWidget(context: Context, manager: AppWidgetManager, appWidgetId: Int) {
            val state = ScheduleData.getState(context)
            val colors = WidgetPrefs.getColors(context)
            val views = RemoteViews(context.packageName, R.layout.widget_schedule)

            val bgColor = WidgetPrefs.parseColorSafe(colors.bgHex, "#1F2737")
            val accentColor = WidgetPrefs.parseColorSafe(colors.accentHex, "#A8C7FA")
            val onlineColor = WidgetPrefs.parseColorSafe(colors.onlineHex, "#34D399")
            val textColor = WidgetPrefs.parseColorSafe(colors.textHex, "#F8FAFC")

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                views.setColorStateList(R.id.widget_root, "setBackgroundTintList", ColorStateList.valueOf(bgColor))
            }

            views.setTextViewText(R.id.tv_status, state.statusText)
            views.setTextColor(R.id.tv_status, accentColor)
            views.setTextViewText(R.id.tv_main_title, state.mainLesson.title)
            views.setTextColor(R.id.tv_main_title, textColor)
            views.setTextViewText(R.id.tv_main_room, state.mainLesson.room)
            views.setTextViewText(R.id.tv_main_time, state.mainLesson.timeRange)
            views.setProgressBar(R.id.pb_lesson, 100, state.progress, false)

            if (state.mainLesson.isOnline) {
                views.setInt(R.id.tv_main_room, "setBackgroundResource", R.drawable.room_bg_online)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    views.setColorStateList(R.id.tv_main_room, "setBackgroundTintList", ColorStateList.valueOf(onlineColor))
                }
                views.setTextColor(R.id.tv_main_room, Color.parseColor("#052E16"))
            } else {
                views.setInt(R.id.tv_main_room, "setBackgroundResource", R.drawable.room_bg_offline)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    views.setColorStateList(R.id.tv_main_room, "setBackgroundTintList", ColorStateList.valueOf(accentColor))
                }
                views.setTextColor(R.id.tv_main_room, Color.parseColor("#0B2447"))
            }

            views.setTextViewText(R.id.tv_next_header, state.nextHeader)

            val rows = listOf(
                Triple(R.id.row_next_1, R.id.tv_next_1_title, R.id.tv_next_1_sub),
                Triple(R.id.row_next_2, R.id.tv_next_2_title, R.id.tv_next_2_sub),
                Triple(R.id.row_next_3, R.id.tv_next_3_title, R.id.tv_next_3_sub)
            )
            for (i in rows.indices) {
                val (rowId, titleId, subId) = rows[i]
                val item = state.upcoming.getOrNull(i)
                if (item != null) {
                    views.setViewVisibility(rowId, View.VISIBLE)
                    views.setTextViewText(titleId, item.title)
                    views.setTextViewText(subId, "${item.startShort} · ${item.room}")
                } else {
                    views.setViewVisibility(rowId, View.GONE)
                }
            }

            // Tap widget to open editor/settings
            val openIntent = Intent(context, MainActivity::class.java)
            val pending = PendingIntent.getActivity(
                context, 0, openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, pending)

            manager.updateAppWidget(appWidgetId, views)
        }

        private fun scheduleNextUpdate(context: Context) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val intent = Intent(context, ScheduleWidgetProvider::class.java).apply {
                action = ACTION_REFRESH
            }
            val pending = PendingIntent.getBroadcast(
                context, 1, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val triggerAt = System.currentTimeMillis() + 60_000L
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC, triggerAt, pending)
        }
    }
}
