package com.yeardots.wallpaper

import android.app.WallpaperColors
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.graphics.Color
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.service.wallpaper.WallpaperService
import android.view.SurfaceHolder
import android.view.WindowInsets
import androidx.annotation.RequiresApi
import java.time.Duration
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

class YearDotsWallpaperService : WallpaperService() {

    override fun onCreateEngine(): Engine {
        return YearDotsEngine()
    }

    inner class YearDotsEngine : Engine(), SharedPreferences.OnSharedPreferenceChangeListener {

        private val handler = Handler(Looper.getMainLooper())
        private val renderer = YearDotsRenderer()

        private var width = 0
        private var height = 0
        private var topInsetPx = 0f
        private var bottomInsetPx = 0f
        private var isVisible = false
        private var lastDrawnDate: LocalDate? = null
        private var config: WallpaperConfig = WallpaperPreferences.load(this@YearDotsWallpaperService)

        private val midnightRunnable = Runnable {
            drawFrame(force = true)
            scheduleNextMidnightTick()
        }

        private val dateChangeReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                val today = LocalDate.now()
                if (today != lastDrawnDate || intent?.action == Intent.ACTION_TIMEZONE_CHANGED) {
                    drawFrame(force = true)
                }
                if (isVisible) {
                    scheduleNextMidnightTick()
                }
            }
        }

        override fun onCreate(surfaceHolder: SurfaceHolder?) {
            super.onCreate(surfaceHolder)
            config = WallpaperPreferences.load(this@YearDotsWallpaperService)
            WallpaperPreferences.prefs(this@YearDotsWallpaperService)
                .registerOnSharedPreferenceChangeListener(this)

            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_DATE_CHANGED)
                addAction(Intent.ACTION_TIME_CHANGED)
                addAction(Intent.ACTION_TIMEZONE_CHANGED)
                addAction(Intent.ACTION_SCREEN_ON)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                registerReceiver(dateChangeReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
            } else {
                registerReceiver(dateChangeReceiver, filter)
            }
        }

        override fun onSurfaceChanged(
            holder: SurfaceHolder?,
            format: Int,
            width: Int,
            height: Int
        ) {
            super.onSurfaceChanged(holder, format, width, height)
            this.width = width
            this.height = height
            drawFrame(force = true)
        }

        override fun onSurfaceRedrawNeeded(holder: SurfaceHolder?) {
            super.onSurfaceRedrawNeeded(holder)
            drawFrame(force = true)
        }

        override fun onVisibilityChanged(visible: Boolean) {
            super.onVisibilityChanged(visible)
            isVisible = visible
            if (visible) {
                val today = LocalDate.now()
                if (today != lastDrawnDate) {
                    drawFrame(force = true)
                } else {
                    drawFrame(force = false)
                }
                scheduleNextMidnightTick()
            } else {
                handler.removeCallbacks(midnightRunnable)
            }
        }

        override fun onApplyWindowInsets(insets: WindowInsets?) {
            super.onApplyWindowInsets(insets)
            if (insets != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val sys = insets.getInsets(WindowInsets.Type.systemBars())
                topInsetPx = sys.top.toFloat()
                bottomInsetPx = sys.bottom.toFloat()
                drawFrame(force = true)
            }
        }

        override fun onSharedPreferenceChanged(sharedPreferences: SharedPreferences?, key: String?) {
            config = WallpaperPreferences.load(this@YearDotsWallpaperService)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                notifyColorsChanged()
            }
            drawFrame(force = true)
        }

        @RequiresApi(Build.VERSION_CODES.O_MR1)
        override fun onComputeColors(): WallpaperColors {
            val palette = config.palette
            val hints = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                WallpaperColors.HINT_SUPPORTS_DARK_TEXT.takeIf { isLightColor(palette.backgroundColor) } ?: 0
            } else {
                0
            }
            return WallpaperColors(
                Color.valueOf(palette.backgroundColor),
                Color.valueOf(palette.todayColor),
                Color.valueOf(palette.remainingDotColor),
                hints
            )
        }

        override fun onDestroy() {
            handler.removeCallbacks(midnightRunnable)
            WallpaperPreferences.prefs(this@YearDotsWallpaperService)
                .unregisterOnSharedPreferenceChangeListener(this)
            try {
                unregisterReceiver(dateChangeReceiver)
            } catch (_: IllegalArgumentException) {
                // Already unregistered
            }
            super.onDestroy()
        }

        private fun scheduleNextMidnightTick() {
            handler.removeCallbacks(midnightRunnable)
            if (!isVisible) return

            val zone = ZoneId.systemDefault()
            val now = ZonedDateTime.now(zone)
            val nextMidnight = now.toLocalDate().plusDays(1).atStartOfDay(zone)
            val delayMs = Duration.between(now, nextMidnight).toMillis().coerceAtLeast(1000L)
            // Add a small 250ms buffer so LocalDate.now() is guaranteed to have rolled over
            handler.postDelayed(midnightRunnable, delayMs + 250L)
        }

        private fun drawFrame(force: Boolean) {
            val holder = surfaceHolder ?: return
            if (width <= 0 || height <= 0) return

            val today = LocalDate.now()
            if (!force && today == lastDrawnDate) return

            var canvas = null as android.graphics.Canvas?
            try {
                canvas = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    holder.lockHardwareCanvas()
                } else {
                    holder.lockCanvas()
                }
                if (canvas != null) {
                    val progress = YearProgress.fromDate(today)
                    renderer.render(
                        canvas = canvas,
                        width = width,
                        height = height,
                        progress = progress,
                        config = config,
                        topInsetPx = topInsetPx,
                        bottomInsetPx = bottomInsetPx
                    )
                    lastDrawnDate = today
                }
            } catch (_: Exception) {
                // Surface might be tearing down
            } finally {
                if (canvas != null) {
                    try {
                        holder.unlockCanvasAndPost(canvas)
                    } catch (_: Exception) {
                        // Ignore post failures on destroyed surfaces
                    }
                }
            }
        }

        private fun isLightColor(color: Int): Boolean {
            val luminance = (0.299 * Color.red(color) +
                0.587 * Color.green(color) +
                0.114 * Color.blue(color)) / 255.0
            return luminance > 0.6
        }
    }
}
