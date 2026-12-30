package com.yeardots.wallpaper

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import java.time.LocalDate

class YearDotsPreviewView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val renderer = YearDotsRenderer()
    private val clipPath = Path()
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 3f
        color = Color.parseColor("#2A2A32")
    }
    private val cornerRect = RectF()

    private var config: WallpaperConfig = WallpaperConfig()
    private var previewDate: LocalDate = LocalDate.now()

    fun updateState(newConfig: WallpaperConfig, date: LocalDate) {
        config = newConfig
        previewDate = date
        invalidate()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        cornerRect.set(1.5f, 1.5f, w - 1.5f, h - 1.5f)
        val radius = resources.displayMetrics.density * 24f
        clipPath.reset()
        clipPath.addRoundRect(cornerRect, radius, radius, Path.Direction.CW)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (width <= 0 || height <= 0) return

        val saveCount = canvas.save()
        canvas.clipPath(clipPath)
        renderer.render(
            canvas = canvas,
            width = width,
            height = height,
            progress = YearProgress.fromDate(previewDate),
            config = config,
            topInsetPx = height * 0.05f,
            bottomInsetPx = height * 0.04f
        )
        canvas.restoreToCount(saveCount)

        val radius = resources.displayMetrics.density * 24f
        canvas.drawRoundRect(cornerRect, radius, radius, borderPaint)
    }
}
