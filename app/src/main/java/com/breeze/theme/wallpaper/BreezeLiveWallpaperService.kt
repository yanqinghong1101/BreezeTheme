package com.breeze.theme.wallpaper

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.service.wallpaper.WallpaperService
import android.view.Choreographer
import android.view.MotionEvent
import android.view.SurfaceHolder
import com.breeze.theme.model.BreezePrefs

class BreezeLiveWallpaperService : WallpaperService() {

    override fun onCreateEngine(): Engine = BreezeWallpaperEngine()

    inner class BreezeWallpaperEngine : Engine(), Choreographer.FrameCallback, SensorEventListener {

        private val renderer = BreezeSceneRenderer(BreezePrefs.load(this@BreezeLiveWallpaperService))
        private var visible = false
        private var lastFrameNanos = 0L
        private var sensorManager: SensorManager? = null
        private var accelSensor: Sensor? = null

        private val themeChangeReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                renderer.settings = BreezePrefs.load(this@BreezeLiveWallpaperService)
            }
        }

        override fun onCreate(surfaceHolder: SurfaceHolder?) {
            super.onCreate(surfaceHolder)
            setTouchEventsEnabled(true)
            setOffsetNotificationsEnabled(true)
            sensorManager = getSystemService(Context.SENSOR_SERVICE) as? SensorManager
            accelSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

            val filter = IntentFilter(BreezePrefs.ACTION_THEME_CHANGED)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                registerReceiver(themeChangeReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
            } else {
                @Suppress("UnspecifiedRegisterReceiverFlag")
                registerReceiver(themeChangeReceiver, filter)
            }
        }

        override fun onDestroy() {
            stopLoop()
            runCatching { unregisterReceiver(themeChangeReceiver) }
            super.onDestroy()
        }

        override fun onSurfaceChanged(holder: SurfaceHolder?, format: Int, width: Int, height: Int) {
            super.onSurfaceChanged(holder, format, width, height)
            renderer.resize(width, height)
        }

        override fun onVisibilityChanged(isVisible: Boolean) {
            visible = isVisible
            if (isVisible) {
                renderer.settings = BreezePrefs.load(this@BreezeLiveWallpaperService)
                startLoop()
            } else {
                stopLoop()
            }
        }

        override fun onSurfaceDestroyed(holder: SurfaceHolder?) {
            visible = false
            stopLoop()
            super.onSurfaceDestroyed(holder)
        }

        override fun onOffsetsChanged(
            xOffset: Float,
            yOffset: Float,
            xOffsetStep: Float,
            yOffsetStep: Float,
            xPixelOffset: Int,
            yPixelOffset: Int
        ) {
            renderer.setPageOffset(xOffset)
        }

        override fun onTouchEvent(event: MotionEvent?) {
            if (event == null) return
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> renderer.onTouchDown(event.x, event.y)
                MotionEvent.ACTION_MOVE -> renderer.onTouchMove(event.x, event.y)
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> renderer.onTouchUp()
            }
            super.onTouchEvent(event)
        }

        override fun onSensorChanged(event: SensorEvent?) {
            if (event?.sensor?.type == Sensor.TYPE_ACCELEROMETER) {
                renderer.setTilt(event.values[0], event.values[1], event.values.getOrElse(2) { 0f })
            }
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

        private fun startLoop() {
            lastFrameNanos = System.nanoTime()
            Choreographer.getInstance().removeFrameCallback(this)
            Choreographer.getInstance().postFrameCallback(this)
            if ((renderer.settings.enableGyroParallax || renderer.settings.enableAmbientMagic) && accelSensor != null) {
                sensorManager?.registerListener(this, accelSensor, SensorManager.SENSOR_DELAY_GAME)
            }
        }

        private fun stopLoop() {
            Choreographer.getInstance().removeFrameCallback(this)
            sensorManager?.unregisterListener(this)
        }

        override fun doFrame(frameTimeNanos: Long) {
            if (!visible) return
            val dtSec = if (lastFrameNanos == 0L) 0.016f else (frameTimeNanos - lastFrameNanos) / 1_000_000_000f
            lastFrameNanos = frameTimeNanos

            val holder = surfaceHolder
            var canvas = try {
                holder.lockHardwareCanvas()
            } catch (_: Exception) {
                try {
                    holder.lockCanvas()
                } catch (_: Exception) {
                    null
                }
            }
            if (canvas != null) {
                try {
                    renderer.stepAndDraw(canvas, dtSec)
                } finally {
                    runCatching { holder.unlockCanvasAndPost(canvas) }
                }
            }
            if (visible) {
                Choreographer.getInstance().postFrameCallback(this)
            }
        }
    }
}
