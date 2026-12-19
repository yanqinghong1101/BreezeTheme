package com.breeze.theme

import android.annotation.SuppressLint
import android.app.AppOpsManager
import android.app.PendingIntent
import android.app.WallpaperManager
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Process
import android.provider.Settings
import android.view.MotionEvent
import android.view.View
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.breeze.theme.model.*
import com.breeze.theme.wallpaper.BreezeLiveWallpaperService
import com.breeze.theme.wallpaper.BreezeSceneRenderer
import com.breeze.theme.widget.BreezeClockWidgetProvider
import com.breeze.theme.widget.BreezeSwitcherWidgetProvider
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class PendingWidgetPin(
    val providerClass: Class<*>,
    val label: String
)

class MainActivity : ComponentActivity() {
    @Volatile
    var focusLostSincePin: Boolean = false
        private set

    @Volatile
    var pausedSincePin: Boolean = false
        private set

    private val resumeTick = mutableIntStateOf(0)

    fun resetPinTracking() {
        focusLostSincePin = false
        pausedSincePin = false
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (!hasFocus) {
            focusLostSincePin = true
        }
    }

    override fun onPause() {
        super.onPause()
        pausedSincePin = true
    }

    override fun onResume() {
        super.onResume()
        resumeTick.intValue += 1
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme {
                BreezeStudioScreen(
                    activity = this,
                    resumeTick = resumeTick.intValue
                )
            }
        }
    }
}

private class BreezeLivePreviewView(context: Context, initialSettings: BreezeSettings) :
    View(context), SensorEventListener {

    private val renderer = BreezeSceneRenderer(initialSettings)
    private var lastFrameNanos = 0L
    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val accel = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    fun updateSettings(newSettings: BreezeSettings) {
        renderer.settings = newSettings
    }

    fun fireCenterShockwave() {
        if (width > 0 && height > 0) {
            renderer.triggerPulseAt(width * 0.5f, height * 0.38f, superPulse = true)
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        lastFrameNanos = System.nanoTime()
        if (accel != null) {
            sensorManager?.registerListener(this, accel, SensorManager.SENSOR_DELAY_GAME)
        }
    }

    override fun onDetachedFromWindow() {
        sensorManager?.unregisterListener(this)
        super.onDetachedFromWindow()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        renderer.resize(w, h)
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> renderer.onTouchDown(event.x, event.y)
            MotionEvent.ACTION_MOVE -> renderer.onTouchMove(event.x, event.y)
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> renderer.onTouchUp()
        }
        return true
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event?.sensor?.type == Sensor.TYPE_ACCELEROMETER) {
            renderer.setTilt(event.values[0], event.values[1])
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    override fun onDraw(canvas: Canvas) {
        val now = System.nanoTime()
        val dt = if (lastFrameNanos == 0L) 0.016f else (now - lastFrameNanos) / 1_000_000_000f
        lastFrameNanos = now
        renderer.stepAndDraw(canvas, dt)
        postInvalidateOnAnimation()
    }
}

@Composable
private fun BreezeStudioScreen(
    activity: MainActivity,
    resumeTick: Int
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    var settings by remember { mutableStateOf(BreezePrefs.load(context)) }
    var selectedCategory by remember { mutableStateOf(ThemeCategory.ALL) }
    var showAdvanced by remember { mutableStateOf(false) }
    var panelCollapsed by remember { mutableStateOf(false) }
    var previewViewRef by remember { mutableStateOf<BreezeLivePreviewView?>(null) }
    var clockPopTrigger by remember { mutableStateOf(false) }
    var pinHelpTarget by remember { mutableStateOf<PendingWidgetPin?>(null) }
    var pendingAutoRetryPin by remember { mutableStateOf<PendingWidgetPin?>(null) }
    var pinRequestInFlight by remember { mutableStateOf(false) }

    val preset = settings.preset

    // Smooth color morphing across all 10 Fresh & Tech themes!
    val accentColor by animateColorAsState(Color(preset.accentColor), tween(420), label = "accent")
    val secondaryAccent by animateColorAsState(Color(preset.secondaryAccent), tween(420), label = "secAccent")
    val glassBg by animateColorAsState(
        if (preset.isDark) Color(0xC60A1022) else Color(0xDAFFFFFF),
        tween(420),
        label = "glassBg"
    )
    val glassStroke by animateColorAsState(
        if (preset.isTech) Color(preset.accentColor).copy(alpha = 0.55f)
        else if (preset.isDark) Color(0x557DD3FC) else Color(0xEEFFFFFF),
        tween(420),
        label = "glassStroke"
    )
    val textMain by animateColorAsState(Color(preset.textPrimary), tween(420), label = "textMain")
    val textSub by animateColorAsState(Color(preset.textSecondary), tween(420), label = "textSub")

    val clockScale by animateFloatAsState(
        targetValue = if (clockPopTrigger) 1.045f else 1.0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMedium),
        label = "clockPop"
    )
    LaunchedEffect(clockPopTrigger) {
        if (clockPopTrigger) {
            delay(140)
            clockPopTrigger = false
        }
    }

    // Live updating minute clock
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(15_000L)
        }
    }
    val timeStr = remember(nowMillis) { SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(nowMillis)) }
    val dateStr = remember(nowMillis) { SimpleDateFormat("M月d日 EEEE", Locale.CHINA).format(Date(nowMillis)) }

    val filteredPresets = remember(selectedCategory) {
        when (selectedCategory) {
            ThemeCategory.ALL -> BreezePreset.entries
            else -> BreezePreset.entries.filter { it.category == selectedCategory }
        }
    }

    fun applySettings(updated: BreezeSettings, triggerShockwave: Boolean = false) {
        settings = updated
        BreezePrefs.save(context, updated)
        BreezeClockWidgetProvider.updateAll(context)
        BreezeSwitcherWidgetProvider.updateAll(context)
        if (triggerShockwave) {
            previewViewRef?.fireCenterShockwave()
            clockPopTrigger = true
        }
    }

    fun cycleNextTheme() {
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        val all = BreezePreset.entries
        val next = all[(all.indexOf(preset) + 1) % all.size]
        applySettings(settings.copy(preset = next, particleStyle = next.defaultParticleStyle), triggerShockwave = true)
    }

    fun triggerPinWidget(providerClass: Class<*>, label: String, isAutoRetry: Boolean = false) {
        if (pinRequestInFlight) return
        val mgr = AppWidgetManager.getInstance(context)
        val provider = ComponentName(context, providerClass)

        if (!mgr.isRequestPinAppWidgetSupported) {
            pinHelpTarget = PendingWidgetPin(providerClass, label)
            return
        }

        // On Xiaomi HyperOS / MIUI, OP_INSTALL_SHORTCUT (10017) defaults to ignore and
        // causes com.miui.home to silently drop CONFIRM_PIN_APPWIDGET without showing any dialog.
        val miuiAllowed = checkMiuiShortcutPermission(context)
        if (miuiAllowed == false) {
            if (isAutoRetry) {
                Toast.makeText(context, "未开启「桌面快捷方式」权限，可在桌面长按空白处手动添加", Toast.LENGTH_LONG).show()
            } else {
                pinHelpTarget = PendingWidgetPin(providerClass, label)
            }
            return
        }

        val previewViews = when (providerClass) {
            BreezeClockWidgetProvider::class.java -> BreezeClockWidgetProvider.buildRemoteViews(context)
            BreezeSwitcherWidgetProvider::class.java -> BreezeSwitcherWidgetProvider.buildRemoteViews(context)
            else -> null
        }
        val extras = previewViews?.let { rv ->
            Bundle().apply { putParcelable(AppWidgetManager.EXTRA_APPWIDGET_PREVIEW, rv) }
        }
        val callbackIntent = Intent(context, providerClass).apply {
            action = BreezePrefs.ACTION_WIDGET_PINNED
            putExtra(BreezePrefs.EXTRA_WIDGET_LABEL, label)
        }
        val successCallback = PendingIntent.getBroadcast(
            context,
            if (providerClass == BreezeClockWidgetProvider::class.java) 301 else 302,
            callbackIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val beforeCount = mgr.getAppWidgetIds(provider).size
        activity.resetPinTracking()
        val dispatched = runCatching {
            mgr.requestPinAppWidget(provider, extras, successCallback)
        }.getOrDefault(false)

        if (!dispatched) {
            pinHelpTarget = PendingWidgetPin(providerClass, label)
            return
        }

        // Verify that the launcher actually presented a system confirmation popup
        // (window loses focus / pauses) or pinned the widget, instead of silently dropping it.
        pinRequestInFlight = true
        scope.launch {
            try {
                var popupShownOrPinned = false
                repeat(15) {
                    delay(50L)
                    val afterCount = mgr.getAppWidgetIds(provider).size
                    if (activity.focusLostSincePin || activity.pausedSincePin || afterCount > beforeCount) {
                        popupShownOrPinned = true
                        return@repeat
                    }
                }
                if (!popupShownOrPinned) {
                    if (isAutoRetry) {
                        Toast.makeText(
                            context,
                            "桌面仍拦截了添加弹窗，请确认已开启「桌面快捷方式」或长按桌面手动添加",
                            Toast.LENGTH_LONG
                        ).show()
                    } else {
                        pinHelpTarget = PendingWidgetPin(providerClass, label)
                    }
                }
            } finally {
                pinRequestInFlight = false
            }
        }
    }

    LaunchedEffect(resumeTick) {
        val pending = pendingAutoRetryPin
        if (pending != null && resumeTick > 1) {
            pendingAutoRetryPin = null
            delay(280L)
            triggerPinWidget(pending.providerClass, pending.label, isAutoRetry = true)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // 1. Live 120Hz Interactive Preview Canvas
        AndroidView(
            factory = { ctx ->
                BreezeLivePreviewView(ctx, settings).also { previewViewRef = it }
            },
            update = { view ->
                previewViewRef = view
                view.updateSettings(settings)
            },
            modifier = Modifier.fillMaxSize()
        )

        // 2. Top Interactive Frosted Clock Card (Tap to fire harmonic shockwave + spring bounce!)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .scale(clockScale)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .background(glassBg.copy(alpha = 0.72f))
                    .border(
                        width = 1.3.dp,
                        brush = Brush.linearGradient(listOf(glassStroke, secondaryAccent.copy(alpha = 0.45f))),
                        shape = RoundedCornerShape(26.dp)
                    )
                    .clickable {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        clockPopTrigger = true
                        previewViewRef?.fireCenterShockwave()
                    }
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                "${preset.emoji} ${preset.title}",
                                color = accentColor,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                when {
                                    preset.isTech -> "TECH"
                                    preset.isCute -> "CUTE"
                                    else -> "FRESH"
                                },
                                color = secondaryAccent,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(secondaryAccent.copy(alpha = 0.16f))
                                    .padding(horizontal = 6.dp, vertical = 1.dp)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            IconButton(
                                onClick = { cycleNextTheme() },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(Icons.Default.Casino, "切换主题", tint = accentColor, modifier = Modifier.size(18.dp))
                            }
                            IconButton(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    panelCollapsed = !panelCollapsed
                                },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(
                                    if (panelCollapsed) Icons.Default.ExpandLess else Icons.Default.VisibilityOff,
                                    "纯享预览",
                                    tint = textSub,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                    Text(
                        timeStr,
                        color = textMain,
                        fontSize = 46.sp,
                        fontWeight = FontWeight.Light,
                        letterSpacing = 1.5.sp
                    )
                    Text(
                        when {
                            preset.isCute -> "$dateStr · 轻点摸头触发爱心跳跃 · 滑动逗弄萌宠眼神"
                            preset.isTech -> "$dateStr · 双击画面脉冲爆发 · 滑动召唤神经光束"
                            else -> "$dateStr · 双击画面脉冲爆发 · 滑动召唤流光水波"
                        },
                        color = textSub,
                        fontSize = 11.5.sp
                    )
                }
            }
        }

        // 3. Collapsed Pure-Play Floating Pill vs Expanded Studio Panel (Spring Slide Transition!)
        AnimatedVisibility(
            visible = panelCollapsed,
            enter = fadeIn(tween(260)) + slideInVertically(spring(dampingRatio = Spring.DampingRatioMediumBouncy)) { it },
            exit = fadeOut(tween(200)) + slideOutVertically { it },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 24.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = { cycleNextTheme() },
                    colors = ButtonDefaults.buttonColors(containerColor = glassBg),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.border(1.dp, glassStroke, RoundedCornerShape(24.dp))
                ) {
                    Text("${preset.emoji} 下一套", color = textMain, fontWeight = FontWeight.SemiBold)
                }
                Button(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        panelCollapsed = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                    shape = RoundedCornerShape(24.dp)
                ) {
                    Icon(Icons.Default.Palette, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("展开主题面板")
                }
            }
        }

        AnimatedVisibility(
            visible = !panelCollapsed,
            enter = fadeIn(tween(260)) + slideInVertically(spring(dampingRatio = Spring.DampingRatioLowBouncy)) { it / 2 },
            exit = fadeOut(tween(200)) + slideOutVertically { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(glassBg)
                    .border(
                        width = 1.3.dp,
                        brush = Brush.linearGradient(listOf(glassStroke, secondaryAccent.copy(alpha = 0.4f))),
                        shape = RoundedCornerShape(28.dp)
                    )
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(11.dp)
            ) {
                // Header + Category Filter Pills (horizontally scrollable for Fresh / Cute / Tech!)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ThemeCategory.entries.forEach { cat ->
                            val active = selectedCategory == cat
                            val chipScale by animateFloatAsState(
                                if (active) 1.04f else 0.96f,
                                spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                                label = "catScale"
                            )
                            Box(
                                modifier = Modifier
                                    .scale(chipScale)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (active) accentColor else accentColor.copy(alpha = 0.12f))
                                    .clickable {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        selectedCategory = cat
                                    }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    cat.displayName,
                                    color = if (active) (if (preset.isDark && preset.isTech) Color(0xFF040714) else Color.White) else textMain,
                                    fontSize = 12.sp,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    TextButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            showAdvanced = !showAdvanced
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                    ) {
                        Text(if (showAdvanced) "收起微调" else "动效微调", color = accentColor, fontSize = 12.sp)
                    }
                }

                // Spring-Interactive Theme Cards Carousel
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    filteredPresets.forEach { item ->
                        ThemePresetCard(
                            item = item,
                            selected = item == preset,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                applySettings(
                                    settings.copy(preset = item, particleStyle = item.defaultParticleStyle),
                                    triggerShockwave = true
                                )
                            }
                        )
                    }
                }

                // 7 Particle Styles (Fresh + Tech)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    ParticleStyle.entries.forEach { style ->
                        val active = settings.particleStyle == style
                        FilterChip(
                            selected = active,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                applySettings(settings.copy(particleStyle = style), triggerShockwave = true)
                            },
                            label = { Text("${style.icon} ${style.displayName}", fontSize = 11.5.sp) }
                        )
                    }
                }

                // Expandable Fine-Tune Controls
                AnimatedVisibility(visible = showAdvanced) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("粒子/节点密度: ${settings.particleCount}", color = textSub, fontSize = 12.sp)
                        Slider(
                            value = settings.particleCount.toFloat(),
                            onValueChange = { applySettings(settings.copy(particleCount = it.toInt())) },
                            valueRange = 14f..72f
                        )
                        Text("动画速率: ${String.format("%.1f", settings.animationSpeed)}x", color = textSub, fontSize = 12.sp)
                        Slider(
                            value = settings.animationSpeed,
                            onValueChange = { applySettings(settings.copy(animationSpeed = it)) },
                            valueRange = 0.4f..1.8f
                        )
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            MiniToggle(
                                when {
                                    preset.isTech -> "HUD脉冲波"
                                    preset.isCute -> "萌宠爱心波纹"
                                    else -> "触控水波"
                                },
                                settings.enableTouchRipples,
                                textMain
                            ) {
                                applySettings(settings.copy(enableTouchRipples = it))
                            }
                            MiniToggle("指尖光束/尾迹", settings.enableFingerParticles, textMain) {
                                applySettings(settings.copy(enableFingerParticles = it))
                            }
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            MiniToggle("3D陀螺仪视差", settings.enableGyroParallax, textMain) {
                                applySettings(settings.copy(enableGyroParallax = it))
                            }
                            MiniToggle(
                                when {
                                    preset.isTech -> "3D透视网格"
                                    preset.isCute -> "萌宠互动角色"
                                    else -> "流体波浪带"
                                },
                                settings.enableWaveRibbons,
                                textMain
                            ) {
                                applySettings(settings.copy(enableWaveRibbons = it))
                            }
                        }
                    }
                }

                // Spring-Bouncy Primary CTA
                val applyInteraction = remember { MutableInteractionSource() }
                val applyPressed by applyInteraction.collectIsPressedAsState()
                val applyScale by animateFloatAsState(
                    if (applyPressed) 0.95f else 1f,
                    spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                    label = "applyScale"
                )
                Button(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        launchLiveWallpaperPicker(context)
                    },
                    interactionSource = applyInteraction,
                    colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .scale(applyScale)
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Icon(Icons.Default.AutoAwesome, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "一键应用到桌面与锁屏",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = if (preset.isDark && preset.isTech) Color(0xFF040714) else Color.White
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            triggerPinWidget(BreezeClockWidgetProvider::class.java, "清风磨砂时钟")
                        },
                        enabled = !pinRequestInFlight,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("添加磨砂时钟组件", fontSize = 12.sp, color = accentColor)
                    }
                    OutlinedButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            triggerPinWidget(BreezeSwitcherWidgetProvider::class.java, "一键换肤胶囊")
                        },
                        enabled = !pinRequestInFlight,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("添加一键换肤胶囊", fontSize = 12.sp, color = accentColor)
                    }
                }
            }
        }

        // 4. Widget Pin Permission / Manual Fallback Guide Dialog (when HyperOS / launcher blocks popup)
        pinHelpTarget?.let { target ->
            val onXiaomi = isXiaomiDevice()
            val dialogContainer = if (preset.isDark) Color(0xF210172A) else Color(0xFAFFFFFF)
            AlertDialog(
                onDismissRequest = { pinHelpTarget = null },
                containerColor = dialogContainer,
                titleContentColor = textMain,
                textContentColor = textSub,
                icon = {
                    Icon(
                        imageVector = Icons.Default.Widgets,
                        contentDescription = null,
                        tint = accentColor
                    )
                },
                title = {
                    Text(
                        text = if (onXiaomi) "开启「桌面快捷方式」即可一键添加" else "添加「${target.label}」到桌面",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (onXiaomi) {
                            Text(
                                text = "小米 / HyperOS 默认拦截第三方应用弹出小组件确认窗口。点击下方按钮开启「桌面快捷方式 → 始终允许」，返回后将自动弹出系统添加窗口。",
                                fontSize = 13.5.sp,
                                lineHeight = 20.sp,
                                color = textMain
                            )
                        } else {
                            Text(
                                text = "当前系统桌面拦截了应用内一键添加弹窗，请开启「桌面快捷方式」权限，或按下方步骤手动添加：",
                                fontSize = 13.5.sp,
                                lineHeight = 20.sp,
                                color = textMain
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(accentColor.copy(alpha = 0.10f))
                                .border(1.dp, accentColor.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
                                .padding(12.dp)
                        ) {
                            Text(
                                text = "也可手动添加：\n1. 返回手机桌面，双指捏合或长按空白处\n2. 点击「添加小部件」→ 底部「安卓小部件」\n3. 找到「清风主题」→ 选择「${target.label}」",
                                fontSize = 12.sp,
                                lineHeight = 18.sp,
                                color = textSub
                            )
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            pendingAutoRetryPin = target
                            pinHelpTarget = null
                            openShortcutPermissionSettings(context)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = if (onXiaomi) "去开启权限" else "前往应用权限",
                            color = if (preset.isDark && preset.isTech) Color(0xFF040714) else Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                dismissButton = {
                    TextButton(onClick = { pinHelpTarget = null }) {
                        Text("稍后手动添加", color = textSub)
                    }
                }
            )
        }
    }
}

@Composable
private fun ThemePresetCard(
    item: BreezePreset,
    selected: Boolean,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = when {
            pressed -> 0.91f
            selected -> 1.05f
            else -> 0.96f
        },
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "cardScale"
    )
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .scale(scale)
            .width(86.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.verticalGradient(listOf(Color(item.bgTop), Color(item.bgMid)))
            )
            .border(
                width = if (selected) 2.2.dp else 1.dp,
                brush = Brush.linearGradient(
                    listOf(
                        Color(item.accentColor).copy(alpha = if (selected) 1f else 0.3f),
                        Color(item.secondaryAccent).copy(alpha = if (selected) 0.9f else 0.2f)
                    )
                ),
                shape = RoundedCornerShape(18.dp)
            )
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(Color(item.accentColor).copy(alpha = 0.22f)),
            contentAlignment = Alignment.Center
        ) {
            Text(item.emoji, fontSize = 16.sp)
        }
        Spacer(Modifier.height(6.dp))
        Text(
            item.title,
            color = Color(item.textPrimary),
            fontSize = 11.5.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1
        )
    }
}

@Composable
private fun MiniToggle(label: String, checked: Boolean, textColor: Color, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = textColor, fontSize = 12.sp)
        Spacer(Modifier.width(6.dp))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

private fun isXiaomiDevice(): Boolean =
    Build.MANUFACTURER.equals("Xiaomi", ignoreCase = true) ||
        Build.BRAND.equals("Redmi", ignoreCase = true) ||
        Build.BRAND.equals("POCO", ignoreCase = true)

private fun checkMiuiShortcutPermission(context: Context): Boolean? {
    if (!isXiaomiDevice()) return null
    return runCatching {
        val ops = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager ?: return null
        val method = AppOpsManager::class.java.getMethod(
            "checkOpNoThrow",
            Int::class.javaPrimitiveType,
            Int::class.javaPrimitiveType,
            String::class.java
        )
        // MIUI / HyperOS OP_INSTALL_SHORTCUT = 10017
        val mode = method.invoke(ops, 10017, Process.myUid(), context.packageName) as Int
        mode == AppOpsManager.MODE_ALLOWED
    }.getOrNull()
}

private fun openShortcutPermissionSettings(context: Context) {
    if (isXiaomiDevice()) {
        val miuiIntent = Intent("miui.intent.action.APP_PERM_EDITOR").apply {
            putExtra("extra_pkgname", context.packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (runCatching { context.startActivity(miuiIntent) }.isSuccess) {
            Toast.makeText(
                context,
                "请将「桌面快捷方式」设为「始终允许」，然后返回即可自动弹出添加窗口",
                Toast.LENGTH_LONG
            ).show()
            return
        }
    }
    val appSettingsIntent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
        data = Uri.fromParts("package", context.packageName, null)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(appSettingsIntent) }.onFailure {
        Toast.makeText(context, "请在系统设置 → 应用管理 → 清风主题 → 权限管理中开启「桌面快捷方式」", Toast.LENGTH_LONG).show()
    }
}

private fun launchLiveWallpaperPicker(context: Context) {
    if (isXiaomiDevice()) {
        val chooser = Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER)
        val ok = runCatching { context.startActivity(chooser) }.isSuccess
        if (ok) {
            Toast.makeText(context, "请在列表中点击「清风 · 交互动态主题壁纸」→ 应用", Toast.LENGTH_LONG).show()
            return
        }
    }

    val directIntent = Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER).apply {
        putExtra(
            WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
            ComponentName(context, BreezeLiveWallpaperService::class.java)
        )
    }
    runCatching { context.startActivity(directIntent) }.onFailure {
        runCatching {
            context.startActivity(Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER))
            Toast.makeText(context, "请在列表中点击「清风 · 交互动态主题壁纸」→ 应用", Toast.LENGTH_LONG).show()
        }.onFailure {
            Toast.makeText(context, "请在手机「壁纸与个性化 → 动态壁纸」中选择「清风」", Toast.LENGTH_LONG).show()
        }
    }
}
