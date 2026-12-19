package com.breeze.theme.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import android.widget.Toast
import com.breeze.theme.MainActivity
import com.breeze.theme.R
import com.breeze.theme.model.AppDockPrefs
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
                BreezeAppDockWidgetProvider.updateAll(context)
                ThemedShortcutManager.refreshAllPinnedShortcuts(context)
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
                BreezeAppDockWidgetProvider.updateAll(context)
                ThemedShortcutManager.refreshAllPinnedShortcuts(context)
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

class BreezeAppDockWidgetProvider : AppWidgetProvider() {

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            BreezePrefs.ACTION_NEXT_THEME -> {
                BreezePrefs.cycleNextPreset(context)
                updateAll(context)
                BreezeClockWidgetProvider.updateAll(context)
                BreezeSwitcherWidgetProvider.updateAll(context)
                ThemedShortcutManager.refreshAllPinnedShortcuts(context)
            }
            BreezePrefs.ACTION_THEME_CHANGED -> {
                updateAll(context)
            }
            BreezePrefs.ACTION_WIDGET_PINNED -> {
                updateAll(context)
                val label = intent.getStringExtra(BreezePrefs.EXTRA_WIDGET_LABEL) ?: "主题联动应用岛"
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
        private val SLOT_IDS = intArrayOf(
            R.id.dock_slot_0, R.id.dock_slot_1, R.id.dock_slot_2, R.id.dock_slot_3,
            R.id.dock_slot_4, R.id.dock_slot_5, R.id.dock_slot_6, R.id.dock_slot_7
        )
        private val ICON_IDS = intArrayOf(
            R.id.dock_icon_0, R.id.dock_icon_1, R.id.dock_icon_2, R.id.dock_icon_3,
            R.id.dock_icon_4, R.id.dock_icon_5, R.id.dock_icon_6, R.id.dock_icon_7
        )
        private val LABEL_IDS = intArrayOf(
            R.id.dock_label_0, R.id.dock_label_1, R.id.dock_label_2, R.id.dock_label_3,
            R.id.dock_label_4, R.id.dock_label_5, R.id.dock_label_6, R.id.dock_label_7
        )

        fun updateAll(context: Context) {
            val mgr = AppWidgetManager.getInstance(context)
            val ids = mgr.getAppWidgetIds(ComponentName(context, BreezeAppDockWidgetProvider::class.java))
            for (id in ids) updateSingle(context, mgr, id)
        }

        fun buildRemoteViews(context: Context): RemoteViews {
            val settings = BreezePrefs.load(context)
            val preset = settings.preset
            val apps = AppDockPrefs.loadSelectedApps(context)
            val views = RemoteViews(context.packageName, R.layout.widget_breeze_app_dock)

            views.setInt(
                R.id.widget_dock_root,
                "setBackgroundResource",
                if (preset.isDark) R.drawable.widget_bg_dark else R.drawable.widget_bg_light
            )
            views.setTextViewText(R.id.widget_dock_title, "${preset.emoji} ${preset.title} · 主题应用岛")
            views.setTextColor(R.id.widget_dock_title, preset.accentColor)
            views.setTextColor(R.id.widget_dock_next, preset.secondaryAccent)

            val openCustomizerPi = PendingIntent.getActivity(
                context,
                401,
                Intent(context, MainActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                    putExtra(MainActivity.EXTRA_OPEN_APP_DOCK, true)
                },
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            val nextThemePi = PendingIntent.getBroadcast(
                context,
                402,
                Intent(context, BreezeAppDockWidgetProvider::class.java).setAction(BreezePrefs.ACTION_NEXT_THEME),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            views.setOnClickPendingIntent(R.id.widget_dock_title, openCustomizerPi)
            views.setOnClickPendingIntent(R.id.widget_dock_next, nextThemePi)

            // Hide row 2 cleanly when user picks 4 or fewer apps
            views.setViewVisibility(R.id.widget_dock_row2, if (apps.size > 4) View.VISIBLE else View.GONE)

            val pm = context.packageManager
            for (i in SLOT_IDS.indices) {
                if (i < apps.size) {
                    val app = apps[i]
                    views.setViewVisibility(SLOT_IDS[i], View.VISIBLE)
                    val themedBmp = ThemedIconRenderer.renderThemedAppIcon(context, app.packageName, preset, sizePx = 128)
                    views.setImageViewBitmap(ICON_IDS[i], themedBmp)
                    views.setTextViewText(LABEL_IDS[i], app.label)
                    views.setTextColor(LABEL_IDS[i], preset.textPrimary)

                    val launchIntent = pm.getLaunchIntentForPackage(app.packageName)?.apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    if (launchIntent != null) {
                        val pi = PendingIntent.getActivity(
                            context,
                            500 + i,
                            launchIntent,
                            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                        )
                        views.setOnClickPendingIntent(SLOT_IDS[i], pi)
                    }
                } else {
                    views.setViewVisibility(SLOT_IDS[i], View.INVISIBLE)
                }
            }

            return views
        }

        private fun updateSingle(context: Context, mgr: AppWidgetManager, widgetId: Int) {
            mgr.updateAppWidget(widgetId, buildRemoteViews(context))
        }
    }
}
