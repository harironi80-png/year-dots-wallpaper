package com.yeardots.wallpaper

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.min

class YearDotsRenderer {

    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
    }

    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val primaryTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    }

    private val secondaryTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create("sans-serif", Typeface.NORMAL)
        letterSpacing = 0.08f
    }

    private val monthLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.LEFT
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        letterSpacing = 0.08f
    }

    private val progressTrackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val progressFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val dateFormatter = DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH)

    fun render(
        canvas: Canvas,
        width: Int,
        height: Int,
        progress: YearProgress,
        config: WallpaperConfig,
        topInsetPx: Float = 0f,
        bottomInsetPx: Float = 0f
    ) {
        if (width <= 0 || height <= 0) return

        val palette = config.palette
        canvas.drawColor(palette.backgroundColor)

        val w = width.toFloat()
        val h = height.toFloat()

        // Safe zone leaves comfortable margin for lock screen clock & bottom navigation/dock
        val safeTop = maxOf(topInsetPx, h * 0.08f)
        val safeBottom = maxOf(bottomInsetPx, h * 0.06f)
        val usableHeight = (h - safeTop - safeBottom).coerceAtLeast(h * 0.4f)
        val horizontalMargin = w * 0.11f
        val contentWidth = (w - horizontalMargin * 2f).coerceAtLeast(w * 0.5f)

        val showText = config.textPlacement != TextPlacement.HIDDEN
        val primaryFontSize = (min(w, h) * 0.044f).coerceIn(22f, 64f)
        val secondaryFontSize = (primaryFontSize * 0.43f).coerceIn(12f, 28f)
        val textBlockHeight = if (showText) {
            primaryFontSize * 1.25f + secondaryFontSize * 1.6f + primaryFontSize * 0.6f
        } else {
            0f
        }

        // Compute grid bounding height based on layout
        val maxGridHeight = (usableHeight - textBlockHeight - h * 0.04f).coerceAtLeast(usableHeight * 0.5f)

        val gridSpec = when (config.layout) {
            WallpaperLayout.CLASSIC_GRID -> measureFlatGrid(
                totalDots = progress.totalDays,
                columns = 15,
                maxWidth = contentWidth,
                maxHeight = maxGridHeight
            )
            WallpaperLayout.COMPACT_BLOCK -> measureFlatGrid(
                totalDots = progress.totalDays,
                columns = 20,
                maxWidth = contentWidth,
                maxHeight = maxGridHeight
            )
            WallpaperLayout.MONTH_BLOCKS -> measureMonthBlocks(
                maxWidth = contentWidth,
                maxHeight = maxGridHeight
            )
        }

        val gapBetweenGridAndText = if (showText) primaryFontSize * 0.85f else 0f
        val totalClusterHeight = gridSpec.height + textBlockHeight + gapBetweenGridAndText

        val remainingSlack = (usableHeight - totalClusterHeight).coerceAtLeast(0f)
        val clusterTop = safeTop + remainingSlack * config.verticalBias

        val gridTop: Float
        val textTop: Float
        when (config.textPlacement) {
            TextPlacement.TOP -> {
                textTop = clusterTop
                gridTop = clusterTop + textBlockHeight + gapBetweenGridAndText
            }
            TextPlacement.BOTTOM -> {
                gridTop = clusterTop
                textTop = clusterTop + gridSpec.height + gapBetweenGridAndText
            }
            TextPlacement.HIDDEN -> {
                gridTop = clusterTop
                textTop = 0f
            }
        }

        val gridLeft = (w - gridSpec.width) / 2f

        when (config.layout) {
            WallpaperLayout.CLASSIC_GRID -> drawFlatGrid(
                canvas = canvas,
                left = gridLeft,
                top = gridTop,
                spec = gridSpec,
                columns = 15,
                progress = progress,
                config = config
            )
            WallpaperLayout.COMPACT_BLOCK -> drawFlatGrid(
                canvas = canvas,
                left = gridLeft,
                top = gridTop,
                spec = gridSpec,
                columns = 20,
                progress = progress,
                config = config
            )
            WallpaperLayout.MONTH_BLOCKS -> drawMonthBlocks(
                canvas = canvas,
                left = gridLeft,
                top = gridTop,
                spec = gridSpec,
                progress = progress,
                config = config
            )
        }

        if (showText) {
            drawCounterText(
                canvas = canvas,
                centerX = w / 2f,
                top = textTop,
                primaryFontSize = primaryFontSize,
                secondaryFontSize = secondaryFontSize,
                barWidth = min(gridSpec.width, w * 0.56f),
                progress = progress,
                config = config
            )
        }
    }

    private data class GridSpec(
        val width: Float,
        val height: Float,
        val cellPitch: Float,
        val monthBlockWidth: Float = 0f,
        val monthBlockHeight: Float = 0f,
        val monthGapX: Float = 0f,
        val monthGapY: Float = 0f,
        val monthHeaderHeight: Float = 0f
    )

    private fun measureFlatGrid(
        totalDots: Int,
        columns: Int,
        maxWidth: Float,
        maxHeight: Float
    ): GridSpec {
        val rows = ceil(totalDots.toFloat() / columns.toFloat()).toInt()
        val pitchX = maxWidth / columns
        val pitchY = maxHeight / rows
        val pitch = min(pitchX, pitchY)
        return GridSpec(
            width = pitch * columns,
            height = pitch * rows,
            cellPitch = pitch
        )
    }

    private fun measureMonthBlocks(
        maxWidth: Float,
        maxHeight: Float
    ): GridSpec {
        // 3 columns of months x 4 rows of months; each month has 7 day columns x 6 week rows
        val blockCols = 3
        val blockRows = 4
        val daysPerRow = 7
        val maxWeekRows = 6

        // Aspect ratio tuning: allocate space for gap and month title
        val pitchFromW = maxWidth / (blockCols * daysPerRow + (blockCols - 1) * 1.4f)
        val pitchFromH = maxHeight / (blockRows * (maxWeekRows + 1.35f) + (blockRows - 1) * 1.2f)
        val pitch = min(pitchFromW, pitchFromH)

        val monthHeaderH = pitch * 1.25f
        val blockW = pitch * daysPerRow
        val blockH = monthHeaderH + pitch * maxWeekRows
        val gapX = pitch * 1.4f
        val gapY = pitch * 1.2f

        return GridSpec(
            width = blockCols * blockW + (blockCols - 1) * gapX,
            height = blockRows * blockH + (blockRows - 1) * gapY,
            cellPitch = pitch,
            monthBlockWidth = blockW,
            monthBlockHeight = blockH,
            monthGapX = gapX,
            monthGapY = gapY,
            monthHeaderHeight = monthHeaderH
        )
    }

    private fun drawFlatGrid(
        canvas: Canvas,
        left: Float,
        top: Float,
        spec: GridSpec,
        columns: Int,
        progress: YearProgress,
        config: WallpaperConfig
    ) {
        val baseRadius = spec.cellPitch * 0.29f * config.dotScale
        val total = progress.totalDays

        for (day in 1..total) {
            val idx = day - 1
            val col = idx % columns
            val row = idx / columns
            val cx = left + (col + 0.5f) * spec.cellPitch
            val cy = top + (row + 0.5f) * spec.cellPitch

            drawSingleDayDot(
                canvas = canvas,
                cx = cx,
                cy = cy,
                baseRadius = baseRadius,
                day = day,
                today = progress.dayOfYear,
                config = config
            )
        }
    }

    private fun drawMonthBlocks(
        canvas: Canvas,
        left: Float,
        top: Float,
        spec: GridSpec,
        progress: YearProgress,
        config: WallpaperConfig
    ) {
        val baseRadius = spec.cellPitch * 0.27f * config.dotScale
        val palette = config.palette
        monthLabelPaint.textSize = (spec.monthHeaderHeight * 0.62f).coerceIn(10f, 34f)

        progress.months.forEachIndexed { monthIndex, slice ->
            val blockCol = monthIndex % 3
            val blockRow = monthIndex / 3
            val bx = left + blockCol * (spec.monthBlockWidth + spec.monthGapX)
            val by = top + blockRow * (spec.monthBlockHeight + spec.monthGapY)

            val monthEndDay = slice.startDayOfYear + slice.dayCount - 1
            val isCurrentMonth = progress.dayOfYear in slice.startDayOfYear..monthEndDay
            val isPastMonth = monthEndDay < progress.dayOfYear

            monthLabelPaint.color = when {
                isCurrentMonth -> palette.todayColor
                isPastMonth -> palette.passedDotColor
                else -> palette.secondaryTextColor
            }

            canvas.drawText(
                slice.shortName,
                bx + spec.cellPitch * 0.15f,
                by + spec.monthHeaderHeight * 0.68f,
                monthLabelPaint
            )

            val dotsTop = by + spec.monthHeaderHeight
            for (d in 0 until slice.dayCount) {
                val cellIndex = slice.firstDayOfWeekOffset + d
                val col = cellIndex % 7
                val row = cellIndex / 7
                val cx = bx + (col + 0.5f) * spec.cellPitch
                val cy = dotsTop + (row + 0.5f) * spec.cellPitch
                val dayOfYear = slice.startDayOfYear + d

                drawSingleDayDot(
                    canvas = canvas,
                    cx = cx,
                    cy = cy,
                    baseRadius = baseRadius,
                    day = dayOfYear,
                    today = progress.dayOfYear,
                    config = config
                )
            }
        }
    }

    private fun drawSingleDayDot(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        baseRadius: Float,
        day: Int,
        today: Int,
        config: WallpaperConfig
    ) {
        val palette = config.palette
        when {
            day < today || (day == today && config.includeTodayAsPassed) -> {
                // Every passing day turns gray
                dotPaint.color = palette.passedDotColor
                canvas.drawCircle(cx, cy, baseRadius, dotPaint)
            }
            day == today -> {
                // Today: stand out with optional halo ring
                if (config.showTodayPulseRing) {
                    glowPaint.color = Color.argb(
                        55,
                        Color.red(palette.todayColor),
                        Color.green(palette.todayColor),
                        Color.blue(palette.todayColor)
                    )
                    canvas.drawCircle(cx, cy, baseRadius * 1.9f, glowPaint)

                    ringPaint.color = palette.todayColor
                    ringPaint.strokeWidth = (baseRadius * 0.28f).coerceAtLeast(1.5f)
                    canvas.drawCircle(cx, cy, baseRadius * 1.42f, ringPaint)
                }
                dotPaint.color = palette.todayColor
                canvas.drawCircle(cx, cy, baseRadius * 1.05f, dotPaint)
            }
            else -> {
                // Future / remaining day
                dotPaint.color = palette.remainingDotColor
                canvas.drawCircle(cx, cy, baseRadius, dotPaint)
            }
        }
    }

    private fun drawCounterText(
        canvas: Canvas,
        centerX: Float,
        top: Float,
        primaryFontSize: Float,
        secondaryFontSize: Float,
        barWidth: Float,
        progress: YearProgress,
        config: WallpaperConfig
    ) {
        val palette = config.palette
        val daysLeft = progress.daysLeft(config.includeTodayAsPassed)
        val daysPassed = progress.daysPassed(config.includeTodayAsPassed)
        val pctLeft = progress.percentLeft(config.includeTodayAsPassed)

        val leftLabel = when (daysLeft) {
            1 -> "1 day left"
            else -> "$daysLeft days left"
        }

        primaryTextPaint.textSize = primaryFontSize
        primaryTextPaint.color = palette.primaryTextColor
        val primaryBaseline = top + primaryFontSize
        canvas.drawText(leftLabel, centerX, primaryBaseline, primaryTextPaint)

        // Subtle thin progress bar
        val barTop = primaryBaseline + primaryFontSize * 0.38f
        val barHeight = (primaryFontSize * 0.09f).coerceIn(3f, 7f)
        val barLeft = centerX - barWidth / 2f
        val barRight = centerX + barWidth / 2f
        val cornerRadius = barHeight / 2f

        progressTrackPaint.color = palette.passedDotColor
        canvas.drawRoundRect(
            RectF(barLeft, barTop, barRight, barTop + barHeight),
            cornerRadius,
            cornerRadius,
            progressTrackPaint
        )

        val remainingFraction = (daysLeft.toFloat() / progress.totalDays.toFloat()).coerceIn(0f, 1f)
        if (remainingFraction > 0f) {
            progressFillPaint.color = palette.todayColor
            // Right-aligned or left-aligned remaining fraction; left-aligned for remaining
            val fillWidth = (barWidth * remainingFraction).coerceAtLeast(barHeight)
            canvas.drawRoundRect(
                RectF(barLeft, barTop, barLeft + fillWidth, barTop + barHeight),
                cornerRadius,
                cornerRadius,
                progressFillPaint
            )
        }

        // Secondary stats line
        val dateText = progress.date.format(dateFormatter).uppercase(Locale.ENGLISH)
        val secondaryText = if (config.showPercent) {
            String.format(
                Locale.ENGLISH,
                "%d · %s · %d/%d PASSED · %.1f%% LEFT",
                progress.year,
                dateText,
                daysPassed,
                progress.totalDays,
                pctLeft
            )
        } else {
            String.format(
                Locale.ENGLISH,
                "%d · %s · %d OF %d PASSED",
                progress.year,
                dateText,
                daysPassed,
                progress.totalDays
            )
        }

        secondaryTextPaint.textSize = secondaryFontSize
        secondaryTextPaint.color = palette.secondaryTextColor
        val secondaryBaseline = barTop + barHeight + secondaryFontSize * 1.45f
        canvas.drawText(secondaryText, centerX, secondaryBaseline, secondaryTextPaint)
    }
}
