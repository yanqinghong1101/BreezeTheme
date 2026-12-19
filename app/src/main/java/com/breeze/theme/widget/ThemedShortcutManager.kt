package com.breeze.theme.widget

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.graphics.drawable.Icon
import android.widget.Toast
import com.breeze.theme.model.BreezePrefs
import com.breeze.theme.model.BreezePreset
import com.breeze.theme.model.LaunchableApp

/**
 * Manages 1x1 dynamically themed pinned home-screen shortcuts (Option 2).
 * Every pinned shortcut created here is automatically re-rendered via ShortcutManager.updateShortcuts()
 * whenever the user switches BreezeTheme presets from inside the app or from any home widget.
 */
object ThemedShortcutManager {
    private const val ID_PREFIX = "breeze_app_"
    const val ACTION_SHORTCUT_PINNED = "com.breeze.theme.ACTION_SHORTCUT_PINNED"
    const val EXTRA_SHORTCUT_LABEL = "extra_shortcut_label"
    const val EXTRA_SHORTCUT_PKG = "extra_shortcut_pkg"

    fun shortcutIdFor(packageName: String): String = "$ID_PREFIX$packageName"

    fun isPinShortcutSupported(context: Context): Boolean {
        val sm = context.getSystemService(ShortcutManager::class.java) ?: return false
        return runCatching { sm.isRequestPinShortcutSupported }.getOrDefault(false)
    }

    fun getPinnedPackages(context: Context): Set<String> {
        val sm = context.getSystemService(ShortcutManager::class.java) ?: return emptySet()
        return runCatching {
            sm.pinnedShortcuts
                .asSequence()
                .filter { it.isPinned && it.id.startsWith(ID_PREFIX) }
                .map { it.id.removePrefix(ID_PREFIX) }
                .toSet()
        }.getOrDefault(emptySet())
    }

    fun buildShortcutInfo(
        context: Context,
        packageName: String,
        label: String,
        preset: BreezePreset
    ): ShortcutInfo {
        val bmp = ThemedIconRenderer.renderThemedAppIcon(context, packageName, preset, sizePx = 192)
        val launchIntent = Intent(context, ThemedAppLauncherActivity::class.java).apply {
            action = ThemedAppLauncherActivity.ACTION_LAUNCH_THEMED_APP
            putExtra(ThemedAppLauncherActivity.EXTRA_TARGET_PACKAGE, packageName)
            putExtra(ThemedAppLauncherActivity.EXTRA_TARGET_LABEL, label)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        return ShortcutInfo.Builder(context, shortcutIdFor(packageName))
            .setShortLabel(label.take(18))
            .setLongLabel(label)
            .setIcon(Icon.createWithBitmap(bmp))
            .setIntent(launchIntent)
            .build()
    }

    fun requestPinSingleApp(
        context: Context,
        app: LaunchableApp,
        preset: BreezePreset
    ): Boolean {
        val sm = context.getSystemService(ShortcutManager::class.java) ?: return false
        if (!runCatching { sm.isRequestPinShortcutSupported }.getOrDefault(false)) return false

        val info = buildShortcutInfo(context, app.packageName, app.label, preset)

        // If already pinned, immediately update its icon to the latest theme too!
        val alreadyPinned = getPinnedPackages(context).contains(app.packageName)
        if (alreadyPinned) {
            runCatching { sm.updateShortcuts(listOf(info)) }
        }

        val callbackIntent = Intent(context, ThemedShortcutPinnedReceiver::class.java).apply {
            action = ACTION_SHORTCUT_PINNED
            putExtra(EXTRA_SHORTCUT_LABEL, app.label)
            putExtra(EXTRA_SHORTCUT_PKG, app.packageName)
        }
        val callbackPi = PendingIntent.getBroadcast(
            context,
            (app.packageName.hashCode() and 0x7FFF) + 4000,
            callbackIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return runCatching {
            sm.requestPinShortcut(info, callbackPi.intentSender)
        }.getOrDefault(false)
    }

    fun refreshSingleShortcut(
        context: Context,
        app: LaunchableApp,
        preset: BreezePreset
    ): Boolean {
        val sm = context.getSystemService(ShortcutManager::class.java) ?: return false
        val info = buildShortcutInfo(context, app.packageName, app.label, preset)
        return runCatching { sm.updateShortcuts(listOf(info)) }.getOrDefault(false)
    }

    /**
     * Re-renders EVERY pinned 1x1 BreezeTheme app icon on the home screen to match the active preset.
     */
    fun refreshAllPinnedShortcuts(context: Context): Int {
        val sm = context.getSystemService(ShortcutManager::class.java) ?: return 0
        val preset = BreezePrefs.load(context).preset
        val pinned = runCatching {
            sm.pinnedShortcuts.filter { it.isPinned && it.id.startsWith(ID_PREFIX) }
        }.getOrDefault(emptyList())
        if (pinned.isEmpty()) return 0

        val updated = pinned.mapNotNull { existing ->
            val pkg = existing.id.removePrefix(ID_PREFIX)
            val label = existing.shortLabel?.toString()?.takeIf { it.isNotBlank() }
                ?: existing.longLabel?.toString()?.takeIf { it.isNotBlank() }
                ?: runCatching {
                    val ai = context.packageManager.getApplicationInfo(pkg, 0)
                    context.packageManager.getApplicationLabel(ai).toString()
                }.getOrDefault(pkg.substringAfterLast('.'))
            runCatching { buildShortcutInfo(context, pkg, label, preset) }.getOrNull()
        }
        if (updated.isNotEmpty()) {
            runCatching { sm.updateShortcuts(updated) }
        }
        return updated.size
    }
}

class ThemedShortcutPinnedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ThemedShortcutManager.ACTION_SHORTCUT_PINNED) {
            val label = intent.getStringExtra(ThemedShortcutManager.EXTRA_SHORTCUT_LABEL) ?: "应用"
            Toast.makeText(context, "✅ 已添加「$label」主题图标到桌面（换肤自动同步）", Toast.LENGTH_SHORT).show()
        }
    }
}
