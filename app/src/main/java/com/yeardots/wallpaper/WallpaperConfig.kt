package com.yeardots.wallpaper

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Color

enum class WallpaperLayout(val id: String, val label: String) {
    CLASSIC_GRID("classic_grid", "Classic Grid (15 cols)"),
    COMPACT_BLOCK("compact_block", "Compact Block (20 cols)"),
    MONTH_BLOCKS("month_blocks", "12 Month Blocks");

    companion object {
        fun fromId(id: String?): WallpaperLayout {
            return entries.firstOrNull { it.id == id } ?: CLASSIC_GRID
        }
    }
}

enum class TextPlacement(val id: String, val label: String) {
    BOTTOM("bottom", "Below Dots"),
    TOP("top", "Above Dots"),
    HIDDEN("hidden", "Dots Only");

    companion object {
        fun fromId(id: String?): TextPlacement {
            return entries.firstOrNull { it.id == id } ?: BOTTOM
        }
    }
}

data class DotPalette(
    val id: String,
    val name: String,
    val backgroundColor: Int,
    val passedDotColor: Int,
    val todayColor: Int,
    val remainingDotColor: Int,
    val primaryTextColor: Int,
    val secondaryTextColor: Int
)

object Palettes {
    val OBSIDIAN = DotPalette(
        id = "obsidian",
        name = "Obsidian",
        backgroundColor = Color.parseColor("#000000"),
        passedDotColor = Color.parseColor("#35353C"),
        todayColor = Color.parseColor("#FF5E3A"),
        remainingDotColor = Color.parseColor("#F5F5F7"),
        primaryTextColor = Color.parseColor("#FFFFFF"),
        secondaryTextColor = Color.parseColor("#8E8E98")
    )

    val NORDIC_SLATE = DotPalette(
        id = "nordic",
        name = "Nordic Slate",
        backgroundColor = Color.parseColor("#0D131A"),
        passedDotColor = Color.parseColor("#333D47"),
        todayColor = Color.parseColor("#F6C453"),
        remainingDotColor = Color.parseColor("#D9ECFF"),
        primaryTextColor = Color.parseColor("#F0F6FC"),
        secondaryTextColor = Color.parseColor("#7D8E9E")
    )

    val FOREST_SAGE = DotPalette(
        id = "forest",
        name = "Forest Sage",
        backgroundColor = Color.parseColor("#0A120E"),
        passedDotColor = Color.parseColor("#2F3B34"),
        todayColor = Color.parseColor("#A7F432"),
        remainingDotColor = Color.parseColor("#DDEFE3"),
        primaryTextColor = Color.parseColor("#EFFAF3"),
        secondaryTextColor = Color.parseColor("#7B9384")
    )

    val SOLARIS_GOLD = DotPalette(
        id = "solaris",
        name = "Solaris Gold",
        backgroundColor = Color.parseColor("#080808"),
        passedDotColor = Color.parseColor("#343436"),
        todayColor = Color.parseColor("#FFFFFF"),
        remainingDotColor = Color.parseColor("#FFB830"),
        primaryTextColor = Color.parseColor("#FFF4DC"),
        secondaryTextColor = Color.parseColor("#9A8B6E")
    )

    val ROSE_INK = DotPalette(
        id = "rose_ink",
        name = "Rose Ink",
        backgroundColor = Color.parseColor("#110D14"),
        passedDotColor = Color.parseColor("#3B3342"),
        todayColor = Color.parseColor("#FF4D8D"),
        remainingDotColor = Color.parseColor("#F4E8F9"),
        primaryTextColor = Color.parseColor("#FBF5FE"),
        secondaryTextColor = Color.parseColor("#9687A3")
    )

    val ALL = listOf(OBSIDIAN, NORDIC_SLATE, FOREST_SAGE, SOLARIS_GOLD, ROSE_INK)

    fun fromId(id: String?): DotPalette {
        return ALL.firstOrNull { it.id == id } ?: OBSIDIAN
    }
}

data class WallpaperConfig(
    val palette: DotPalette = Palettes.OBSIDIAN,
    val layout: WallpaperLayout = WallpaperLayout.CLASSIC_GRID,
    val textPlacement: TextPlacement = TextPlacement.BOTTOM,
    val dotScale: Float = 1.0f,         // 0.65f .. 1.35f
    val verticalBias: Float = 0.56f,    // 0.25f .. 0.78f (default slightly lower to clear lockscreen clock)
    val includeTodayAsPassed: Boolean = false,
    val showTodayPulseRing: Boolean = true,
    val showPercent: Boolean = true
)

object WallpaperPreferences {
    private const val PREFS_NAME = "year_dots_prefs"

    private const val KEY_PALETTE = "palette_id"
    private const val KEY_LAYOUT = "layout_id"
    private const val KEY_TEXT_PLACEMENT = "text_placement"
    private const val KEY_DOT_SCALE = "dot_scale"
    private const val KEY_VERTICAL_BIAS = "vertical_bias"
    private const val KEY_INCLUDE_TODAY_AS_PASSED = "include_today_as_passed"
    private const val KEY_SHOW_TODAY_RING = "show_today_ring"
    private const val KEY_SHOW_PERCENT = "show_percent"

    fun prefs(context: Context): SharedPreferences {
        return context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    fun load(context: Context): WallpaperConfig {
        val p = prefs(context)
        return WallpaperConfig(
            palette = Palettes.fromId(p.getString(KEY_PALETTE, Palettes.OBSIDIAN.id)),
            layout = WallpaperLayout.fromId(p.getString(KEY_LAYOUT, WallpaperLayout.CLASSIC_GRID.id)),
            textPlacement = TextPlacement.fromId(p.getString(KEY_TEXT_PLACEMENT, TextPlacement.BOTTOM.id)),
            dotScale = p.getFloat(KEY_DOT_SCALE, 1.0f).coerceIn(0.65f, 1.35f),
            verticalBias = p.getFloat(KEY_VERTICAL_BIAS, 0.56f).coerceIn(0.25f, 0.78f),
            includeTodayAsPassed = p.getBoolean(KEY_INCLUDE_TODAY_AS_PASSED, false),
            showTodayPulseRing = p.getBoolean(KEY_SHOW_TODAY_RING, true),
            showPercent = p.getBoolean(KEY_SHOW_PERCENT, true)
        )
    }

    fun save(context: Context, config: WallpaperConfig) {
        prefs(context).edit()
            .putString(KEY_PALETTE, config.palette.id)
            .putString(KEY_LAYOUT, config.layout.id)
            .putString(KEY_TEXT_PLACEMENT, config.textPlacement.id)
            .putFloat(KEY_DOT_SCALE, config.dotScale)
            .putFloat(KEY_VERTICAL_BIAS, config.verticalBias)
            .putBoolean(KEY_INCLUDE_TODAY_AS_PASSED, config.includeTodayAsPassed)
            .putBoolean(KEY_SHOW_TODAY_RING, config.showTodayPulseRing)
            .putBoolean(KEY_SHOW_PERCENT, config.showPercent)
            .apply()
    }
}
