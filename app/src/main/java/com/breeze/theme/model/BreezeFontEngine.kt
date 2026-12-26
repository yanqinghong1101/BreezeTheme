package com.breeze.theme.model

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Typeface
import android.net.Uri
import android.widget.Toast
import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.FontFamily
import java.io.File
import java.util.concurrent.ConcurrentHashMap

enum class BreezeFontStyle(
    val displayName: String,
    val badge: String,
    val samplePoem: String,
    val candidatePaths: List<String>
) {
    AUTO_THEME(
        displayName = "随主题智配",
        badge = "智能",
        samplePoem = "清风拂山岗 · 明月照大江",
        candidatePaths = emptyList()
    ),
    MISANS_CLEAN(
        displayName = "小米兰亭体",
        badge = "现代",
        samplePoem = "极简纯粹 · 呼吸感现代排版",
        candidatePaths = listOf("/product/fonts/MiSansVF.ttf", "/system/fonts/MiSansVF.ttf")
    ),
    ZHUZI_ROUND(
        displayName = "方正筑紫A圆",
        badge = "软萌",
        samplePoem = "软绵绵的奶霜猫猫与夏日晴空",
        candidatePaths = listOf("/product/fonts/FZFWZhuZiAYuanJWB.TTF", "/product/fonts/MiSansRoundedSC.ttf")
    ),
    CARE_KAITI(
        displayName = "在乎手写楷",
        badge = "手写",
        samplePoem = "春水初生，春林初盛，春风十里",
        candidatePaths = listOf("/product/fonts/Coca-ColaCareFontKaiTi.TTF")
    ),
    MI_SERIF(
        displayName = "小米雅宋衬线",
        badge = "文艺",
        samplePoem = "星河入梦，极光流转于深海之渊",
        candidatePaths = listOf("/product/fonts/MiSerifSCVF.ttf", "/product/fonts/MiSerif.ttf")
    ),
    DELA_DISPLAY(
        displayName = "德拉重黑海报",
        badge = "潮流",
        samplePoem = "BREEZE 2026 · 先锋视觉宣言",
        candidatePaths = listOf("/product/fonts/DelaGothicOne.otf")
    ),
    CYBER_MONO(
        displayName = "赛博极客数显",
        badge = "科技",
        samplePoem = "NEURAL LINK // 120HZ ONLINE",
        candidatePaths = listOf("/product/fonts/MitypeMonoVF.ttf", "/product/fonts/MiClockMono.otf")
    )
}

data class GlobalFontRecommendation(
    val name: String,
    val searchKeyword: String,
    val styleTag: String,
    val description: String,
    val previewStyle: BreezeFontStyle
)

object BreezeFontEngine {

    private val typefaceCache = ConcurrentHashMap<BreezeFontStyle, Typeface>()
    private val fontFamilyCache = ConcurrentHashMap<BreezeFontStyle, FontFamily>()

    val curatedGlobalFonts = listOf(
        GlobalFontRecommendation(
            name = "方正筑紫A圆 / 软萌圆体",
            searchKeyword = "筑紫圆",
            styleTag = "🐾 萌宠绝配",
            description = "圆润饱满日系杂志感，全手机微信聊天超可爱",
            previewStyle = BreezeFontStyle.ZHUZI_ROUND
        ),
        GlobalFontRecommendation(
            name = "可口可乐在乎体",
            searchKeyword = "可口可乐在乎体",
            styleTag = "🍃 免费公益字库",
            description = "温润手写楷书笔触，兼顾长期阅读舒适度",
            previewStyle = BreezeFontStyle.CARE_KAITI
        ),
        GlobalFontRecommendation(
            name = "霞鹜文楷 (LXGW)",
            searchKeyword = "霞鹜文楷",
            styleTag = "✨ 文艺高口碑",
            description = "开源界口碑极高的清秀楷宋结合字体，看书聊天极舒服",
            previewStyle = BreezeFontStyle.CARE_KAITI
        ),
        GlobalFontRecommendation(
            name = "清松手写体 / 沐瑶软笔",
            searchKeyword = "手写免费",
            styleTag = "🌸 清新治愈",
            description = "自然流畅的日常手写笔记感，少女心与治愈感拉满",
            previewStyle = BreezeFontStyle.ZHUZI_ROUND
        ),
        GlobalFontRecommendation(
            name = "方正清刻本悦宋 / 雅宋",
            searchKeyword = "宋 免费",
            styleTag = "🔮 奇幻典雅",
            description = "纤细高雅的现代衬线宋体，锁屏与系统标题极具高级感",
            previewStyle = BreezeFontStyle.MI_SERIF
        ),
        GlobalFontRecommendation(
            name = "未来几何黑 / 科技像素",
            searchKeyword = "科技 免费",
            styleTag = "⚡ 赛博硬核",
            description = "利落几何折角与未来数字感，完美契合暗黑科技主题",
            previewStyle = BreezeFontStyle.CYBER_MONO
        )
    )

    fun resolveEffectiveStyle(selected: BreezeFontStyle, preset: BreezePreset): BreezeFontStyle {
        if (selected != BreezeFontStyle.AUTO_THEME) return selected
        return when {
            preset.isCute -> BreezeFontStyle.ZHUZI_ROUND
            preset.isFantasy -> BreezeFontStyle.MI_SERIF
            preset.isTech -> BreezeFontStyle.CYBER_MONO
            preset.id == "sakura_mist" || preset.id == "forest_mist" -> BreezeFontStyle.CARE_KAITI
            else -> BreezeFontStyle.MISANS_CLEAN
        }
    }

    fun hasBuiltinFontFile(style: BreezeFontStyle): Boolean {
        return style.candidatePaths.any { path ->
            runCatching { File(path).let { it.exists() && it.canRead() } }.getOrDefault(false)
        }
    }

    fun getAndroidTypeface(style: BreezeFontStyle, preset: BreezePreset): Typeface {
        val effective = resolveEffectiveStyle(style, preset)
        return typefaceCache.getOrPut(effective) {
            for (path in effective.candidatePaths) {
                val tf = runCatching {
                    val file = File(path)
                    if (file.exists() && file.canRead()) Typeface.createFromFile(file) else null
                }.getOrNull()
                if (tf != null) return@getOrPut tf
            }
            when (effective) {
                BreezeFontStyle.MI_SERIF -> Typeface.SERIF
                BreezeFontStyle.CARE_KAITI -> Typeface.SERIF
                BreezeFontStyle.CYBER_MONO -> Typeface.MONOSPACE
                else -> Typeface.SANS_SERIF
            }
        }
    }

    fun getComposeFontFamily(style: BreezeFontStyle, preset: BreezePreset): FontFamily {
        val effective = resolveEffectiveStyle(style, preset)
        return fontFamilyCache.getOrPut(effective) {
            val tf = getAndroidTypeface(effective, preset)
            runCatching { FontFamily(tf) }.getOrElse {
                when (effective) {
                    BreezeFontStyle.MI_SERIF -> FontFamily.Serif
                    BreezeFontStyle.CYBER_MONO -> FontFamily.Monospace
                    else -> FontFamily.SansSerif
                }
            }
        }
    }

    fun buildTypography(fontFamily: FontFamily): Typography {
        val base = Typography()
        return Typography(
            displayLarge = base.displayLarge.copy(fontFamily = fontFamily),
            displayMedium = base.displayMedium.copy(fontFamily = fontFamily),
            displaySmall = base.displaySmall.copy(fontFamily = fontFamily),
            headlineLarge = base.headlineLarge.copy(fontFamily = fontFamily),
            headlineMedium = base.headlineMedium.copy(fontFamily = fontFamily),
            headlineSmall = base.headlineSmall.copy(fontFamily = fontFamily),
            titleLarge = base.titleLarge.copy(fontFamily = fontFamily),
            titleMedium = base.titleMedium.copy(fontFamily = fontFamily),
            titleSmall = base.titleSmall.copy(fontFamily = fontFamily),
            bodyLarge = base.bodyLarge.copy(fontFamily = fontFamily),
            bodyMedium = base.bodyMedium.copy(fontFamily = fontFamily),
            bodySmall = base.bodySmall.copy(fontFamily = fontFamily),
            labelLarge = base.labelLarge.copy(fontFamily = fontFamily),
            labelMedium = base.labelMedium.copy(fontFamily = fontFamily),
            labelSmall = base.labelSmall.copy(fontFamily = fontFamily)
        )
    }

    /**
     * Opens Xiaomi Official Font Store directly on the Fonts tab (skipping Theme Store home ads!).
     */
    fun openSystemGlobalFontStore(context: Context, searchKeywordToCopy: String? = null) {
        if (!searchKeywordToCopy.isNullOrBlank()) {
            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            cm?.setPrimaryClip(ClipData.newPlainText("font_keyword", searchKeywordToCopy))
        }

        // Verified HyperOS 4.0 official Fonts channel deep link:
        val xiaomiFontTabIntent = Intent(Intent.ACTION_VIEW).apply {
            addCategory(Intent.CATEGORY_BROWSABLE)
            data = Uri.parse("theme://zhuti.xiaomi.com/mainpage?S.EXTRA_NAV_ID=homepage&S.EXTRA_TAB_ID=fonts&miref=settings")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val launchedStore = runCatching { context.startActivity(xiaomiFontTabIntent) }.isSuccess
        if (launchedStore) {
            val msg = if (!searchKeywordToCopy.isNullOrBlank()) {
                "已复制「$searchKeywordToCopy」，在顶部搜索框粘贴即可下载并应用到全手机"
            } else {
                "已直达小米官方全局字体库，挑选后点击「应用」即可全机永久生效"
            }
            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
            return
        }

        openSystemFontWeightAndSwitchSettings(context)
    }

    /**
     * Opens Xiaomi HyperOS's native "字体样式和大小" (MiSans / 小米兰亭Pro / 已下载字体切换 + 无级粗细调节).
     */
    fun openSystemFontWeightAndSwitchSettings(context: Context) {
        val miuiFontSettings = Intent("miui.intent.action.FONT_SIZE_SETTINGS").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (runCatching { context.startActivity(miuiFontSettings) }.isSuccess) {
            Toast.makeText(context, "可在此切换已下载全局字体，或无级调节全手机字体粗细与大小", Toast.LENGTH_SHORT).show()
            return
        }
        val displayFallback = Intent(android.provider.Settings.ACTION_DISPLAY_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(displayFallback) }
    }

    /**
     * Opens Xiaomi HyperOS 4.0's native "字体管理 · 导入本地 TTF/OTF 字体" manager.
     */
    fun openSystemLocalTtfImporter(context: Context) {
        val importIntent = Intent("com.xiaomi.action.FONTS_MANAGER").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (runCatching { context.startActivity(importIntent) }.isSuccess) {
            Toast.makeText(context, "可导入手机内的 .ttf / .otf 字体文件", Toast.LENGTH_SHORT).show()
            return
        }
        openSystemFontWeightAndSwitchSettings(context)
    }
}
