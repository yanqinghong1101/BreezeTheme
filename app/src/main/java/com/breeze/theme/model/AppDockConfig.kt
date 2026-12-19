package com.breeze.theme.model

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build

data class LaunchableApp(
    val packageName: String,
    val label: String
)

object AppDockPrefs {
    private const val PREF_NAME = "breeze_app_dock_prefs"
    private const val KEY_PACKAGES = "selected_packages"
    const val MAX_DOCK_APPS = 8

    private val PRIORITY_PACKAGES = listOf(
        "com.tencent.mm",                  // 微信
        "com.eg.android.AlipayGphone",     // 支付宝
        "com.ss.android.ugc.aweme",        // 抖音
        "com.xingin.xhs",                  // 小红书
        "tv.danmaku.bili",                 // 哔哩哔哩
        "com.tencent.mobileqq",            // QQ
        "com.taobao.taobao",               // 淘宝
        "com.sankuai.meituan",             // 美团
        "com.netease.cloudmusic",          // 网易云音乐
        "com.tencent.qqmusic",             // QQ音乐
        "com.android.camera",              // 相机
        "com.miui.gallery",                // 相册
        "com.android.settings",            // 设置
        "com.android.browser",             // 浏览器
        "com.android.calendar",            // 日历
        "com.miui.notes",                  // 笔记
        "com.android.deskclock"            // 时钟
    )

    fun loadAllLaunchableApps(context: Context): List<LaunchableApp> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val activities = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, 0)
        }

        val seen = LinkedHashMap<String, LaunchableApp>()
        for (ri in activities) {
            val pkg = ri.activityInfo?.packageName ?: continue
            if (pkg == context.packageName) continue
            if (!seen.containsKey(pkg)) {
                val label = runCatching { ri.loadLabel(pm).toString().trim() }
                    .getOrNull()
                    ?.takeIf { it.isNotEmpty() }
                    ?: pkg.substringAfterLast('.')
                seen[pkg] = LaunchableApp(pkg, label)
            }
        }
        return seen.values.sortedWith(
            compareBy<LaunchableApp> { app ->
                val idx = PRIORITY_PACKAGES.indexOf(app.packageName)
                if (idx >= 0) idx else Int.MAX_VALUE
            }.thenBy { it.label.lowercase() }
        )
    }

    fun loadSelectedApps(context: Context): List<LaunchableApp> {
        val allApps = loadAllLaunchableApps(context)
        val byPkg = allApps.associateBy { it.packageName }
        val sp = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val raw = sp.getString(KEY_PACKAGES, null)

        if (!raw.isNullOrBlank()) {
            val saved = raw.split(",")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .mapNotNull { byPkg[it] }
                .distinctBy { it.packageName }
                .take(MAX_DOCK_APPS)
            if (saved.isNotEmpty()) {
                return saved
            }
        }

        // First-run smart default selection from apps actually installed on this phone
        val defaults = allApps.take(MAX_DOCK_APPS)
        if (defaults.isNotEmpty()) {
            saveSelectedPackages(context, defaults.map { it.packageName }, broadcast = false)
        }
        return defaults
    }

    fun saveSelectedPackages(context: Context, packages: List<String>, broadcast: Boolean = true) {
        val cleaned = packages.distinct().take(MAX_DOCK_APPS)
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_PACKAGES, cleaned.joinToString(","))
            .apply()
        if (broadcast) {
            context.sendBroadcast(Intent(BreezePrefs.ACTION_THEME_CHANGED).setPackage(context.packageName))
        }
    }
}
