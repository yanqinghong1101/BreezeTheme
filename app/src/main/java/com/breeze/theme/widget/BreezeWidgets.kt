package com.breeze.theme.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import android.widget.Toast
import com.breeze.theme.MainActivity
import com.breeze.theme.R
import com.breeze.theme.model.BreezePrefs
import java.util.Calendar

class BreezeClockWidgetProvider : AppWidgetProvider() {

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            BreezePrefs.ACTION_NEXT_THEME -> {
                BreezePrefs.cycleNextPreset(context)
                updateAll(context)
                BreezeSwitcherWidgetProvider.updateAll(context)
            }
            BreezePrefs.ACTION_THEME_CHANGED -> {
                updateAll(context)
            }
            BreezePrefs.ACTION_WIDGET_PINNED -> {
                updateAll(context)
                val label = intent.getStringExtra(BreezePrefs.EXTRA_WIDGET_LABEL) ?: "清风磨砂时钟"
                Toast.makeText(context, "✅ 已成功添加「$label」到桌面", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (id in appWidgetIds) {
            updateSingle(context, appWidgetManager, id)
        }
    }

    companion object {
        fun updateAll(context: Context) {
            val mgr = AppWidgetManager.getInstance(context)
            val ids = mgr.getAppWidgetIds(ComponentName(context, BreezeClockWidgetProvider::class.java))
            for (id in ids) updateSingle(context, mgr, id)
        }

        fun buildRemoteViews(context: Context): RemoteViews {
            val settings = BreezePrefs.load(context)
            val preset = settings.preset
            val views = RemoteViews(context.packageName, R.layout.widget_breeze_clock)

            views.setInt(
                R.id.widget_clock_root,
                "setBackgroundResource",
                if (preset.isDark) R.drawable.widget_bg_dark else R.drawable.widget_bg_light
            )
            views.setTextViewText(R.id.widget_greeting, currentGreeting())
            views.setTextColor(R.id.widget_greeting, preset.accentColor)
            views.setTextViewText(R.id.widget_theme_badge, "${preset.emoji} ${preset.title} ↻")
            views.setTextColor(R.id.widget_theme_badge, preset.accentColor)
            views.setTextColor(R.id.widget_time, preset.textPrimary)
            views.setTextColor(R.id.widget_date, preset.textSecondary)

            val openAppPi = PendingIntent.getActivity(
                context, 101,
                Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            val nextThemePi = PendingIntent.getBroadcast(
                context, 102,
                Intent(context, BreezeClockWidgetProvider::class.java).setAction(BreezePrefs.ACTION_NEXT_THEME),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            views.setOnClickPendingIntent(R.id.widget_clock_root, openAppPi)
            views.setOnClickPendingIntent(R.id.widget_theme_badge, nextThemePi)
            return views
        }

        private fun updateSingle(context: Context, mgr: AppWidgetManager, widgetId: Int) {
            mgr.updateAppWidget(widgetId, buildRemoteViews(context))
        }

        private fun currentGreeting(): String {
            val h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            return when (h) {
                in 5..8 -> "早安晨露 · 开启清爽一天"
                in 9..11 -> "上午好 · 微风轻拂"
                in 12..13 -> "午间小憩 · 保持好心情"
                in 14..17 -> "午后晴空 · 专注当下"
                in 18..21 -> "傍晚微风 · 放松片刻"
                else -> "夜色温柔 · 早点休息"
            }
        }
    }
}

class BreezeSwitcherWidgetProvider : AppWidgetProvider() {

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            BreezePrefs.ACTION_NEXT_THEME -> {
                BreezePrefs.cycleNextPreset(context)
                updateAll(context)
                BreezeClockWidgetProvider.updateAll(context)
            }
            BreezePrefs.ACTION_THEME_CHANGED -> {
                updateAll(context)
            }
            BreezePrefs.ACTION_WIDGET_PINNED -> {
                updateAll(context)
                val label = intent.getStringExtra(BreezePrefs.EXTRA_WIDGET_LABEL) ?: "一键换肤胶囊"
                Toast.makeText(context, "✅ 已成功添加「$label」到桌面", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (id in appWidgetIds) {
            updateSingle(context, appWidgetManager, id)
        }
    }

    companion object {
        fun updateAll(context: Context) {
            val mgr = AppWidgetManager.getInstance(context)
            val ids = mgr.getAppWidgetIds(ComponentName(context, BreezeSwitcherWidgetProvider::class.java))
            for (id in ids) updateSingle(context, mgr, id)
        }

        fun buildRemoteViews(context: Context): RemoteViews {
            val settings = BreezePrefs.load(context)
            val preset = settings.preset
            val views = RemoteViews(context.packageName, R.layout.widget_breeze_switcher)

            views.setInt(
                R.id.widget_switcher_root,
                "setBackgroundResource",
                if (preset.isDark) R.drawable.widget_bg_dark else R.drawable.widget_bg_light
            )
            views.setTextViewText(R.id.widget_switcher_icon, preset.emoji)
            views.setTextViewText(R.id.widget_switcher_title, preset.title)
            views.setTextColor(R.id.widget_switcher_title, preset.textPrimary)
            views.setTextColor(R.id.widget_switcher_sub, preset.accentColor)

            val nextPi = PendingIntent.getBroadcast(
                context, 201,
                Intent(context, BreezeSwitcherWidgetProvider::class.java).setAction(BreezePrefs.ACTION_NEXT_THEME),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            views.setOnClickPendingIntent(R.id.widget_switcher_root, nextPi)
            return views
        }

        private fun updateSingle(context: Context, mgr: AppWidgetManager, widgetId: Int) {
            mgr.updateAppWidget(widgetId, buildRemoteViews(context))
        }
    }
}
