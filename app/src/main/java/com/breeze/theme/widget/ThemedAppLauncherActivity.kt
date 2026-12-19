package com.breeze.theme.widget

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.Toast

/**
 * Invisible zero-flicker trampoline activity used by 1x1 dynamically themed pinned shortcuts.
 * Keeps ShortcutManager intents 100% valid across all Android 8~17 / HyperOS versions and
 * resilient to target apps updating their internal launcher activity names.
 */
class ThemedAppLauncherActivity : Activity() {

    companion object {
        const val ACTION_LAUNCH_THEMED_APP = "com.breeze.theme.ACTION_LAUNCH_THEMED_APP"
        const val EXTRA_TARGET_PACKAGE = "extra_target_package"
        const val EXTRA_TARGET_LABEL = "extra_target_label"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val pkg = intent?.getStringExtra(EXTRA_TARGET_PACKAGE)
        val label = intent?.getStringExtra(EXTRA_TARGET_LABEL) ?: "应用"

        if (!pkg.isNullOrBlank()) {
            val launchIntent = packageManager.getLaunchIntentForPackage(pkg)?.apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
            }
            if (launchIntent != null) {
                runCatching { startActivity(launchIntent) }.onFailure {
                    Toast.makeText(this, "无法打开「$label」", Toast.LENGTH_SHORT).show()
                }
            } else {
                Toast.makeText(this, "未找到「$label」，可能已被卸载", Toast.LENGTH_SHORT).show()
            }
        }
        finish()
        @Suppress("DEPRECATION")
        overridePendingTransition(0, 0)
    }
}
