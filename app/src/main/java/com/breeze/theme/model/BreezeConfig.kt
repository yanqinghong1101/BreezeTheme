package com.breeze.theme.model

import android.content.Context
import android.content.Intent

enum class ThemeCategory(val displayName: String) {
    ALL("全部"),
    FRESH("清新治愈"),
    CUTE("萌宠治愈"),
    FANTASY("奇幻梦境"),
    TECH("未来科技")
}

enum class AnimalMascot {
    NONE,
    CAT,
    SHIBA,
    BUNNY,
    PANDA,
    WHALE,
    FOX
}

enum class ParticleStyle(val displayName: String, val icon: String) {
    BUBBLES("晶莹水泡", "🫧"),
    PETALS("飘落樱瓣", "🌸"),
    SPARKLES("星光微尘", "✨"),
    LEAVES("清风叶影", "🍃"),
    PAW_PRINTS("软萌肉垫", "🐾"),
    CUTE_HEARTS("元气爱心", "💕"),
    MINI_FISH("星海小鱼", "🐟"),
    JELLYFISH("荧光水母", "🪼"),
    FIREFLIES("流萤星灯", "🏮"),
    NEURAL_NET("神经光网", "🌐"),
    DATA_STREAM("赛博光流", "⚡"),
    HEX_NODES("全息六边", "⬡")
}

enum class BreezePreset(
    val id: String,
    val title: String,
    val subtitle: String,
    val emoji: String,
    val category: ThemeCategory,
    val isDark: Boolean,
    val isTech: Boolean,
    val bgTop: Int,
    val bgMid: Int,
    val bgBottom: Int,
    val orbColors: IntArray,
    val waveColor: Int,
    val particleColor: Int,
    val accentColor: Int,
    val secondaryAccent: Int,
    val textPrimary: Int,
    val textSecondary: Int,
    val defaultParticleStyle: ParticleStyle,
    val mascot: AnimalMascot = AnimalMascot.NONE
) {
    // --- 清新治愈系列 (6套) ---
    MINT_DEW(
        id = "mint_dew",
        title = "薄荷晨露",
        subtitle = "丁达尔晨光与冰透薄荷水泡",
        emoji = "🍃",
        category = ThemeCategory.FRESH,
        isDark = false,
        isTech = false,
        bgTop = 0xFFE6FFFA.toInt(),
        bgMid = 0xFFD8F8F0.toInt(),
        bgBottom = 0xFFF2FDFA.toInt(),
        orbColors = intArrayOf(0x885EEAD4.toInt(), 0x807DD3FC.toInt(), 0x77A7F3D0.toInt(), 0x66FFFFFF.toInt()),
        waveColor = 0x4434D399.toInt(),
        particleColor = 0xCCFFFFFF.toInt(),
        accentColor = 0xFF0D9488.toInt(),
        secondaryAccent = 0xFF38BDF8.toInt(),
        textPrimary = 0xFF0F2F2E.toInt(),
        textSecondary = 0xFF3F6E6C.toInt(),
        defaultParticleStyle = ParticleStyle.BUBBLES
    ),
    SEA_SALT(
        id = "sea_salt",
        title = "晴空海盐",
        subtitle = "清透天青与海风微光",
        emoji = "☁️",
        category = ThemeCategory.FRESH,
        isDark = false,
        isTech = false,
        bgTop = 0xFFE0F2FE.toInt(),
        bgMid = 0xFFEFF6FF.toInt(),
        bgBottom = 0xFFF8FAFC.toInt(),
        orbColors = intArrayOf(0x8838BDF8.toInt(), 0x7793C5FD.toInt(), 0x77A5F3FC.toInt(), 0x88FFFFFF.toInt()),
        waveColor = 0x4038BDF8.toInt(),
        particleColor = 0xD8FFFFFF.toInt(),
        accentColor = 0xFF0284C7.toInt(),
        secondaryAccent = 0xFF0EA5E9.toInt(),
        textPrimary = 0xFF0C2D48.toInt(),
        textSecondary = 0xFF476A87.toInt(),
        defaultParticleStyle = ParticleStyle.SPARKLES
    ),
    SAKURA_MIST(
        id = "sakura_mist",
        title = "初春樱雾",
        subtitle = "浅粉柔光与微风花瓣雨",
        emoji = "🌸",
        category = ThemeCategory.FRESH,
        isDark = false,
        isTech = false,
        bgTop = 0xFFFFF1F2.toInt(),
        bgMid = 0xFFFCE7F3.toInt(),
        bgBottom = 0xFFFFF7ED.toInt(),
        orbColors = intArrayOf(0x80FDA4AF.toInt(), 0x77F9A8D4.toInt(), 0x77FDE68A.toInt(), 0x88FFFFFF.toInt()),
        waveColor = 0x3DF472B6.toInt(),
        particleColor = 0xDDFFB3C6.toInt(),
        accentColor = 0xFFDB2777.toInt(),
        secondaryAccent = 0xFFFB7185.toInt(),
        textPrimary = 0xFF3F1D2B.toInt(),
        textSecondary = 0xFF7D4B60.toInt(),
        defaultParticleStyle = ParticleStyle.PETALS
    ),
    FOREST_MIST(
        id = "forest_mist",
        title = "雨后森息",
        subtitle = "森林斜阳与鼠尾草叶影",
        emoji = "🌿",
        category = ThemeCategory.FRESH,
        isDark = false,
        isTech = false,
        bgTop = 0xFFECFDF5.toInt(),
        bgMid = 0xFFDCFCE7.toInt(),
        bgBottom = 0xFFF7FEE7.toInt(),
        orbColors = intArrayOf(0x806EE7B7.toInt(), 0x77BEF264.toInt(), 0x7086EFAC.toInt(), 0x77FFFFFF.toInt()),
        waveColor = 0x3D22C55E.toInt(),
        particleColor = 0xCC4ADE80.toInt(),
        accentColor = 0xFF15803D.toInt(),
        secondaryAccent = 0xFF10B981.toInt(),
        textPrimary = 0xFF143622.toInt(),
        textSecondary = 0xFF486F56.toInt(),
        defaultParticleStyle = ParticleStyle.LEAVES
    ),
    PEACH_SODA(
        id = "peach_soda",
        title = "蜜桃苏打",
        subtitle = "奶油蜜桃与沁凉柠檬气泡",
        emoji = "🍑",
        category = ThemeCategory.FRESH,
        isDark = false,
        isTech = false,
        bgTop = 0xFFFFF7ED.toInt(),
        bgMid = 0xFFFFEDD5.toInt(),
        bgBottom = 0xFFFEFCE8.toInt(),
        orbColors = intArrayOf(0x80FDBA74.toInt(), 0x77FCA5A5.toInt(), 0x77FDE047.toInt(), 0x88FFFFFF.toInt()),
        waveColor = 0x3DFB923C.toInt(),
        particleColor = 0xD8FFFFFF.toInt(),
        accentColor = 0xFFEA580C.toInt(),
        secondaryAccent = 0xFFF59E0B.toInt(),
        textPrimary = 0xFF431D0E.toInt(),
        textSecondary = 0xFF8A563F.toInt(),
        defaultParticleStyle = ParticleStyle.BUBBLES
    ),
    MOONLIGHT_ICE(
        id = "moonlight_ice",
        title = "月光冰川",
        subtitle = "护眼冷月星空与偶发流星",
        emoji = "🌙",
        category = ThemeCategory.FRESH,
        isDark = true,
        isTech = false,
        bgTop = 0xFF0A1428.toInt(),
        bgMid = 0xFF122644.toInt(),
        bgBottom = 0xFF0D1B2A.toInt(),
        orbColors = intArrayOf(0x6638BDF8.toInt(), 0x602DD4BF.toInt(), 0x55818CF8.toInt(), 0x4467E8F9.toInt()),
        waveColor = 0x4038BDF8.toInt(),
        particleColor = 0xCCE0F2FE.toInt(),
        accentColor = 0xFF38BDF8.toInt(),
        secondaryAccent = 0xFF2DD4BF.toInt(),
        textPrimary = 0xFFF1F5F9.toInt(),
        textSecondary = 0xFF94A3B8.toInt(),
        defaultParticleStyle = ParticleStyle.SPARKLES
    ),

    // --- 萌宠治愈系列 (6套) ---
    CREAM_CAT(
        id = "cream_cat",
        title = "奶霜猫咪",
        subtitle = "软萌奶猫 · 摸头呼噜冒音符",
        emoji = "🐱",
        category = ThemeCategory.CUTE,
        isDark = false,
        isTech = false,
        bgTop = 0xFFFFF8F2.toInt(),
        bgMid = 0xFFFFEFE6.toInt(),
        bgBottom = 0xFFFFF4F6.toInt(),
        orbColors = intArrayOf(0x77FBCFE8.toInt(), 0x77FDE68A.toInt(), 0x70FED7AA.toInt(), 0x88FFFFFF.toInt()),
        waveColor = 0x3FF472B6.toInt(),
        particleColor = 0xDDF472B6.toInt(),
        accentColor = 0xFFE11D74.toInt(),
        secondaryAccent = 0xFFFB923C.toInt(),
        textPrimary = 0xFF3E2228.toInt(),
        textSecondary = 0xFF835B63.toInt(),
        defaultParticleStyle = ParticleStyle.PAW_PRINTS,
        mascot = AnimalMascot.CAT
    ),
    SUNNY_SHIBA(
        id = "sunny_shiba",
        title = "晴日柴犬",
        subtitle = "暖阳柴柴 · 开心吐舌摇尾巴",
        emoji = "🐕",
        category = ThemeCategory.CUTE,
        isDark = false,
        isTech = false,
        bgTop = 0xFFFFFBEB.toInt(),
        bgMid = 0xFFFEF3C7.toInt(),
        bgBottom = 0xFFFFF7ED.toInt(),
        orbColors = intArrayOf(0x80FCD34D.toInt(), 0x77FDBA74.toInt(), 0x66FCA5A5.toInt(), 0x88FFFFFF.toInt()),
        waveColor = 0x42F59E0B.toInt(),
        particleColor = 0xDDE58E26.toInt(),
        accentColor = 0xFFD97706.toInt(),
        secondaryAccent = 0xFFFB7185.toInt(),
        textPrimary = 0xFF422006.toInt(),
        textSecondary = 0xFF855226.toInt(),
        defaultParticleStyle = ParticleStyle.PAW_PRINTS,
        mascot = AnimalMascot.SHIBA
    ),
    BERRY_BUNNY(
        id = "berry_bunny",
        title = "草莓兔兔",
        subtitle = "软绵垂耳兔与粉紫爱心",
        emoji = "🐰",
        category = ThemeCategory.CUTE,
        isDark = false,
        isTech = false,
        bgTop = 0xFFFFF1F6.toInt(),
        bgMid = 0xFFFCE7F3.toInt(),
        bgBottom = 0xFFF5F3FF.toInt(),
        orbColors = intArrayOf(0x80F9A8D4.toInt(), 0x77DDD6FE.toInt(), 0x70FDA4AF.toInt(), 0x88FFFFFF.toInt()),
        waveColor = 0x3BEC4899.toInt(),
        particleColor = 0xDDF472B6.toInt(),
        accentColor = 0xFFEC4899.toInt(),
        secondaryAccent = 0xFFA855F7.toInt(),
        textPrimary = 0xFF431836.toInt(),
        textSecondary = 0xFF865475.toInt(),
        defaultParticleStyle = ParticleStyle.CUTE_HEARTS,
        mascot = AnimalMascot.BUNNY
    ),
    BAMBOO_PANDA(
        id = "bamboo_panda",
        title = "竹林团子",
        subtitle = "圆滚滚小熊猫与清风竹叶",
        emoji = "🐼",
        category = ThemeCategory.CUTE,
        isDark = false,
        isTech = false,
        bgTop = 0xFFF2FBF5.toInt(),
        bgMid = 0xFFE2F7EA.toInt(),
        bgBottom = 0xFFF7FEE7.toInt(),
        orbColors = intArrayOf(0x7886EFAC.toInt(), 0x70A7F3D0.toInt(), 0x66D9F99D.toInt(), 0x88FFFFFF.toInt()),
        waveColor = 0x3D22C55E.toInt(),
        particleColor = 0xCC22C55E.toInt(),
        accentColor = 0xFF16A34A.toInt(),
        secondaryAccent = 0xFF10B981.toInt(),
        textPrimary = 0xFF143120.toInt(),
        textSecondary = 0xFF4B6D57.toInt(),
        defaultParticleStyle = ParticleStyle.LEAVES,
        mascot = AnimalMascot.PANDA
    ),
    MAPLE_FOX(
        id = "maple_fox",
        title = "枫糖小狐",
        subtitle = "蓬松大尾巴小狐狸与秋日暖光",
        emoji = "🦊",
        category = ThemeCategory.CUTE,
        isDark = false,
        isTech = false,
        bgTop = 0xFFFFF5ED.toInt(),
        bgMid = 0xFFFFE6D5.toInt(),
        bgBottom = 0xFFFFF0F3.toInt(),
        orbColors = intArrayOf(0x80FB923C.toInt(), 0x77FDBA74.toInt(), 0x70FDA4AF.toInt(), 0x88FFFFFF.toInt()),
        waveColor = 0x3FFA7921.toInt(),
        particleColor = 0xDDF97316.toInt(),
        accentColor = 0xFFEA580C.toInt(),
        secondaryAccent = 0xFFF43F5E.toInt(),
        textPrimary = 0xFF431A08.toInt(),
        textSecondary = 0xFF8C4A27.toInt(),
        defaultParticleStyle = ParticleStyle.LEAVES,
        mascot = AnimalMascot.FOX
    ),
    DREAM_WHALE(
        id = "dream_whale",
        title = "星海蓝鲸",
        subtitle = "治愈夜空小鲸鱼与星海鱼群",
        emoji = "🐳",
        category = ThemeCategory.CUTE,
        isDark = true,
        isTech = false,
        bgTop = 0xFF0A1931.toInt(),
        bgMid = 0xFF132D54.toInt(),
        bgBottom = 0xFF0B1F3A.toInt(),
        orbColors = intArrayOf(0x6638BDF8.toInt(), 0x55818CF8.toInt(), 0x552DD4BF.toInt(), 0x447DD3FC.toInt()),
        waveColor = 0x4238BDF8.toInt(),
        particleColor = 0xDD7DD3FC.toInt(),
        accentColor = 0xFF38BDF8.toInt(),
        secondaryAccent = 0xFFF472B6.toInt(),
        textPrimary = 0xFFF0F9FF.toInt(),
        textSecondary = 0xFF93C5FD.toInt(),
        defaultParticleStyle = ParticleStyle.MINI_FISH,
        mascot = AnimalMascot.WHALE
    ),

    // --- 奇幻梦境系列 (4套 · 全新上线!) ---
    JELLY_ABYSS(
        id = "jelly_abyss",
        title = "荧光水母",
        subtitle = "深海幽蓝水母群与律动触须",
        emoji = "🪼",
        category = ThemeCategory.FANTASY,
        isDark = true,
        isTech = false,
        bgTop = 0xFF060B24.toInt(),
        bgMid = 0xFF0E1B42.toInt(),
        bgBottom = 0xFF15103A.toInt(),
        orbColors = intArrayOf(0x6622D3EE.toInt(), 0x58C084FC.toInt(), 0x5038BDF8.toInt(), 0x48F472B6.toInt()),
        waveColor = 0x4222D3EE.toInt(),
        particleColor = 0xEE67E8F9.toInt(),
        accentColor = 0xFF22D3EE.toInt(),
        secondaryAccent = 0xFFE879F9.toInt(),
        textPrimary = 0xFFF0FDFF.toInt(),
        textSecondary = 0xFFA5B4FC.toInt(),
        defaultParticleStyle = ParticleStyle.JELLYFISH
    ),
    SKY_LANTERN(
        id = "sky_lantern",
        title = "星愿流萤",
        subtitle = "暮色星空流萤天灯与流星雨",
        emoji = "🏮",
        category = ThemeCategory.FANTASY,
        isDark = true,
        isTech = false,
        bgTop = 0xFF0D0B26.toInt(),
        bgMid = 0xFF1D1742.toInt(),
        bgBottom = 0xFF2A1B3D.toInt(),
        orbColors = intArrayOf(0x66F59E0B.toInt(), 0x55FB7185.toInt(), 0x50818CF8.toInt(), 0x55FBBF24.toInt()),
        waveColor = 0x3DF59E0B.toInt(),
        particleColor = 0xEEFCD34D.toInt(),
        accentColor = 0xFFFBBF24.toInt(),
        secondaryAccent = 0xFFFB7185.toInt(),
        textPrimary = 0xFFFFFBEB.toInt(),
        textSecondary = 0xFFD8B4FE.toInt(),
        defaultParticleStyle = ParticleStyle.FIREFLIES
    ),
    AURORA_PRISM(
        id = "aurora_prism",
        title = "极光琉璃",
        subtitle = "北欧流动极光天幕与冰晶星尘",
        emoji = "🔮",
        category = ThemeCategory.FANTASY,
        isDark = true,
        isTech = false,
        bgTop = 0xFF041322.toInt(),
        bgMid = 0xFF0B253C.toInt(),
        bgBottom = 0xFF131836.toInt(),
        orbColors = intArrayOf(0x662DD4BF.toInt(), 0x58A855F7.toInt(), 0x5534D399.toInt(), 0x4838BDF8.toInt()),
        waveColor = 0x442DD4BF.toInt(),
        particleColor = 0xEEA7F3D0.toInt(),
        accentColor = 0xFF2DD4BF.toInt(),
        secondaryAccent = 0xFFC084FC.toInt(),
        textPrimary = 0xFFECFDF5.toInt(),
        textSecondary = 0xFF93C5FD.toInt(),
        defaultParticleStyle = ParticleStyle.SPARKLES
    ),
    GOLDEN_SUNSET(
        id = "golden_sunset",
        title = "落日熔金",
        subtitle = "晚霞浮光海面与呼吸落日",
        emoji = "🌅",
        category = ThemeCategory.FANTASY,
        isDark = false,
        isTech = false,
        bgTop = 0xFFFFE4E6.toInt(),
        bgMid = 0xFFFFEDD5.toInt(),
        bgBottom = 0xFFF3E8FF.toInt(),
        orbColors = intArrayOf(0x85FB923C.toInt(), 0x7CF43F5E.toInt(), 0x70C084FC.toInt(), 0x85FDE047.toInt()),
        waveColor = 0x48F97316.toInt(),
        particleColor = 0xEEFFFBEB.toInt(),
        accentColor = 0xFFE11D48.toInt(),
        secondaryAccent = 0xFFF59E0B.toInt(),
        textPrimary = 0xFF3B1222.toInt(),
        textSecondary = 0xFF834058.toInt(),
        defaultParticleStyle = ParticleStyle.FIREFLIES
    ),

    // --- 未来科技系列 (4套) ---
    CYBER_NEON(
        id = "cyber_neon",
        title = "赛博光网",
        subtitle = "电光青紫与指尖神经连线",
        emoji = "⚡",
        category = ThemeCategory.TECH,
        isDark = true,
        isTech = true,
        bgTop = 0xFF040714.toInt(),
        bgMid = 0xFF0A1029.toInt(),
        bgBottom = 0xFF060518.toInt(),
        orbColors = intArrayOf(0x6600F0FF.toInt(), 0x55FF2E93.toInt(), 0x557C3AED.toInt(), 0x4438BDF8.toInt()),
        waveColor = 0x4400F0FF.toInt(),
        particleColor = 0xEE00F0FF.toInt(),
        accentColor = 0xFF00E5FF.toInt(),
        secondaryAccent = 0xFFFF2E93.toInt(),
        textPrimary = 0xFFF0FDFF.toInt(),
        textSecondary = 0xFF94A3B8.toInt(),
        defaultParticleStyle = ParticleStyle.NEURAL_NET
    ),
    QUANTUM_MATRIX(
        id = "quantum_matrix",
        title = "量子矩阵",
        subtitle = "深邃翡翠数据流与脉冲环",
        emoji = "💠",
        category = ThemeCategory.TECH,
        isDark = true,
        isTech = true,
        bgTop = 0xFF020B08.toInt(),
        bgMid = 0xFF041C16.toInt(),
        bgBottom = 0xFF020A09.toInt(),
        orbColors = intArrayOf(0x5500FF9D.toInt(), 0x4D00D4FF.toInt(), 0x4410B981.toInt(), 0x336EE7B7.toInt()),
        waveColor = 0x4000FF9D.toInt(),
        particleColor = 0xEE00FF9D.toInt(),
        accentColor = 0xFF00E68A.toInt(),
        secondaryAccent = 0xFF00D4FF.toInt(),
        textPrimary = 0xFFECFDF5.toInt(),
        textSecondary = 0xFF7FA99B.toInt(),
        defaultParticleStyle = ParticleStyle.DATA_STREAM
    ),
    DEEP_SPACE(
        id = "deep_space",
        title = "深空星穹",
        subtitle = "暗物质星云与全息六边阵",
        emoji = "🌌",
        category = ThemeCategory.TECH,
        isDark = true,
        isTech = true,
        bgTop = 0xFF050716.toInt(),
        bgMid = 0xFF101638.toInt(),
        bgBottom = 0xFF070B1E.toInt(),
        orbColors = intArrayOf(0x666366F1.toInt(), 0x5538BDF8.toInt(), 0x50A855F7.toInt(), 0x4022D3EE.toInt()),
        waveColor = 0x3D818CF8.toInt(),
        particleColor = 0xDDA5B4FC.toInt(),
        accentColor = 0xFF818CF8.toInt(),
        secondaryAccent = 0xFF38BDF8.toInt(),
        textPrimary = 0xFFF1F5F9.toInt(),
        textSecondary = 0xFF94A3B8.toInt(),
        defaultParticleStyle = ParticleStyle.HEX_NODES
    ),
    HOLO_PULSE(
        id = "holo_pulse",
        title = "全息银白",
        subtitle = "极简亮色未来主义与光网",
        emoji = "🔷",
        category = ThemeCategory.TECH,
        isDark = false,
        isTech = true,
        bgTop = 0xFFEDF6FF.toInt(),
        bgMid = 0xFFE2EEFF.toInt(),
        bgBottom = 0xFFF5F9FF.toInt(),
        orbColors = intArrayOf(0x7060A5FA.toInt(), 0x6622D3EE.toInt(), 0x55818CF8.toInt(), 0x88FFFFFF.toInt()),
        waveColor = 0x382563EB.toInt(),
        particleColor = 0xCC0284C7.toInt(),
        accentColor = 0xFF2563EB.toInt(),
        secondaryAccent = 0xFF06B6D4.toInt(),
        textPrimary = 0xFF0F172A.toInt(),
        textSecondary = 0xFF475569.toInt(),
        defaultParticleStyle = ParticleStyle.NEURAL_NET
    );

    val isCute: Boolean get() = category == ThemeCategory.CUTE
    val isFantasy: Boolean get() = category == ThemeCategory.FANTASY

    companion object {
        fun fromId(id: String?): BreezePreset = entries.find { it.id == id } ?: MINT_DEW
    }
}

data class BreezeSettings(
    val preset: BreezePreset = BreezePreset.MINT_DEW,
    val particleStyle: ParticleStyle = ParticleStyle.BUBBLES,
    val fontStyle: BreezeFontStyle = BreezeFontStyle.AUTO_THEME,
    val particleCount: Int = 38,
    val animationSpeed: Float = 1.0f,
    val enableTouchRipples: Boolean = true,
    val enableFingerParticles: Boolean = true,
    val enableGyroParallax: Boolean = true,
    val enableWaveRibbons: Boolean = true,
    val enableSilkTrail: Boolean = true,
    val enableAmbientMagic: Boolean = true,
    val enableDayNightSync: Boolean = false
)

object BreezePrefs {
    private const val PREF_NAME = "breeze_theme_prefs"
    const val ACTION_THEME_CHANGED = "com.breeze.theme.ACTION_THEME_CHANGED"
    const val ACTION_NEXT_THEME = "com.breeze.theme.ACTION_NEXT_THEME"
    const val ACTION_WIDGET_PINNED = "com.breeze.theme.ACTION_WIDGET_PINNED"
    const val EXTRA_WIDGET_LABEL = "extra_widget_label"

    fun load(context: Context): BreezeSettings {
        val sp = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val preset = BreezePreset.fromId(sp.getString("preset_id", BreezePreset.MINT_DEW.id))
        val styleName = sp.getString("particle_style", preset.defaultParticleStyle.name)
        val style = runCatching { ParticleStyle.valueOf(styleName ?: "") }.getOrDefault(preset.defaultParticleStyle)
        val fontName = sp.getString("font_style", BreezeFontStyle.AUTO_THEME.name)
        val font = runCatching { BreezeFontStyle.valueOf(fontName ?: "") }.getOrDefault(BreezeFontStyle.AUTO_THEME)
        return BreezeSettings(
            preset = preset,
            particleStyle = style,
            fontStyle = font,
            particleCount = sp.getInt("particle_count", 38).coerceIn(10, 80),
            animationSpeed = sp.getFloat("anim_speed", 1.0f).coerceIn(0.3f, 2.0f),
            enableTouchRipples = sp.getBoolean("touch_ripples", true),
            enableFingerParticles = sp.getBoolean("finger_particles", true),
            enableGyroParallax = sp.getBoolean("gyro_parallax", true),
            enableWaveRibbons = sp.getBoolean("wave_ribbons", true),
            enableSilkTrail = sp.getBoolean("silk_trail", true),
            enableAmbientMagic = sp.getBoolean("ambient_magic", true),
            enableDayNightSync = sp.getBoolean("day_night_sync", false)
        )
    }

    fun save(context: Context, settings: BreezeSettings) {
        val sp = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        sp.edit()
            .putString("preset_id", settings.preset.id)
            .putString("particle_style", settings.particleStyle.name)
            .putString("font_style", settings.fontStyle.name)
            .putInt("particle_count", settings.particleCount)
            .putFloat("anim_speed", settings.animationSpeed)
            .putBoolean("touch_ripples", settings.enableTouchRipples)
            .putBoolean("finger_particles", settings.enableFingerParticles)
            .putBoolean("gyro_parallax", settings.enableGyroParallax)
            .putBoolean("wave_ribbons", settings.enableWaveRibbons)
            .putBoolean("silk_trail", settings.enableSilkTrail)
            .putBoolean("ambient_magic", settings.enableAmbientMagic)
            .putBoolean("day_night_sync", settings.enableDayNightSync)
            .apply()

        context.sendBroadcast(Intent(ACTION_THEME_CHANGED).setPackage(context.packageName))
    }

    fun cycleNextPreset(context: Context): BreezeSettings {
        val cur = load(context)
        val all = BreezePreset.entries
        val nextPreset = all[(all.indexOf(cur.preset) + 1) % all.size]
        val updated = cur.copy(preset = nextPreset, particleStyle = nextPreset.defaultParticleStyle)
        save(context, updated)
        return updated
    }
}
