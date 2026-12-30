package com.yeardots.wallpaper

import android.app.WallpaperManager
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.materialswitch.MaterialSwitch
import java.time.LocalDate
import java.time.Year
import java.time.format.DateTimeFormatter
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var previewView: YearDotsPreviewView
    private lateinit var summaryText: TextView
    private lateinit var simulateDateLabel: TextView
    private lateinit var simulateSeekBar: SeekBar
    private lateinit var resetTodayButton: MaterialButton
    private lateinit var setWallpaperButton: MaterialButton

    private lateinit var paletteContainer: LinearLayout
    private lateinit var layoutChipGroup: ChipGroup
    private lateinit var textPlacementChipGroup: ChipGroup
    private lateinit var dotSizeSeekBar: SeekBar
    private lateinit var verticalBiasSeekBar: SeekBar
    private lateinit var switchTodayRing: MaterialSwitch
    private lateinit var switchIncludeTodayPassed: MaterialSwitch
    private lateinit var switchShowPercent: MaterialSwitch

    private lateinit var config: WallpaperConfig
    private var previewDate: LocalDate = LocalDate.now()
    private val dateFormatter = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.ENGLISH)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        config = WallpaperPreferences.load(this)

        bindViews()
        setupPaletteSwatches()
        setupLayoutChips()
        setupTextPlacementChips()
        setupSlidersAndSwitches()
        setupSimulationControls()
        setupSetWallpaperButton()

        refreshUi()
    }

    override fun onResume() {
        super.onResume()
        previewDate = LocalDate.now()
        simulateSeekBar.max = Year.of(previewDate.year).length() - 1
        simulateSeekBar.progress = previewDate.dayOfYear - 1
        refreshUi()
    }

    private fun bindViews() {
        previewView = findViewById(R.id.previewView)
        summaryText = findViewById(R.id.summaryText)
        simulateDateLabel = findViewById(R.id.simulateDateLabel)
        simulateSeekBar = findViewById(R.id.simulateSeekBar)
        resetTodayButton = findViewById(R.id.resetTodayButton)
        setWallpaperButton = findViewById(R.id.setWallpaperButton)

        paletteContainer = findViewById(R.id.paletteContainer)
        layoutChipGroup = findViewById(R.id.layoutChipGroup)
        textPlacementChipGroup = findViewById(R.id.textPlacementChipGroup)
        dotSizeSeekBar = findViewById(R.id.dotSizeSeekBar)
        verticalBiasSeekBar = findViewById(R.id.verticalBiasSeekBar)
        switchTodayRing = findViewById(R.id.switchTodayRing)
        switchIncludeTodayPassed = findViewById(R.id.switchIncludeTodayPassed)
        switchShowPercent = findViewById(R.id.switchShowPercent)
    }

    private fun setupPaletteSwatches() {
        paletteContainer.removeAllViews()
        val density = resources.displayMetrics.density
        val sizePx = (44 * density).toInt()
        val marginPx = (10 * density).toInt()

        Palettes.ALL.forEach { palette ->
            val swatch = View(this).apply {
                val params = LinearLayout.LayoutParams(sizePx, sizePx)
                params.marginEnd = marginPx
                layoutParams = params
                contentDescription = palette.name
                tag = palette.id
                setOnClickListener {
                    updateConfig(config.copy(palette = palette))
                    updatePaletteSelection()
                }
            }
            paletteContainer.addView(swatch)
        }
        updatePaletteSelection()
    }

    private fun updatePaletteSelection() {
        val density = resources.displayMetrics.density
        for (i in 0 until paletteContainer.childCount) {
            val child = paletteContainer.getChildAt(i)
            val palette = Palettes.ALL[i]
            val selected = palette.id == config.palette.id
            val bg = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(palette.remainingDotColor)
                setStroke(
                    ((if (selected) 3.5f else 1.5f) * density).toInt(),
                    if (selected) palette.todayColor else Color.parseColor("#44444E")
                )
            }
            child.background = bg
            child.scaleX = if (selected) 1.12f else 1.0f
            child.scaleY = if (selected) 1.12f else 1.0f
        }
    }

    private fun setupLayoutChips() {
        layoutChipGroup.removeAllViews()
        WallpaperLayout.entries.forEach { layout ->
            val chip = createChoiceChip(layout.label, layout == config.layout)
            chip.id = View.generateViewId()
            chip.tag = layout
            layoutChipGroup.addView(chip)
        }
        layoutChipGroup.setOnCheckedStateChangeListener { group, checkedIds ->
            val checkedId = checkedIds.firstOrNull() ?: return@setOnCheckedStateChangeListener
            val chip = group.findViewById<Chip>(checkedId)
            val layout = chip?.tag as? WallpaperLayout ?: return@setOnCheckedStateChangeListener
            updateConfig(config.copy(layout = layout))
        }
    }

    private fun setupTextPlacementChips() {
        textPlacementChipGroup.removeAllViews()
        TextPlacement.entries.forEach { placement ->
            val chip = createChoiceChip(placement.label, placement == config.textPlacement)
            chip.id = View.generateViewId()
            chip.tag = placement
            textPlacementChipGroup.addView(chip)
        }
        textPlacementChipGroup.setOnCheckedStateChangeListener { group, checkedIds ->
            val checkedId = checkedIds.firstOrNull() ?: return@setOnCheckedStateChangeListener
            val chip = group.findViewById<Chip>(checkedId)
            val placement = chip?.tag as? TextPlacement ?: return@setOnCheckedStateChangeListener
            updateConfig(config.copy(textPlacement = placement))
        }
    }

    private fun createChoiceChip(label: String, checked: Boolean): Chip {
        return Chip(this).apply {
            text = label
            isCheckable = true
            isChecked = checked
            setTextColor(Color.WHITE)
            chipBackgroundColor = ColorStateList(
                arrayOf(
                    intArrayOf(android.R.attr.state_checked),
                    intArrayOf()
                ),
                intArrayOf(
                    Color.parseColor("#FF5E3A"),
                    Color.parseColor("#1D1D24")
                )
            )
            chipStrokeWidth = 0f
        }
    }

    private fun setupSlidersAndSwitches() {
        // dotScale: 0.65f .. 1.35f mapped to 0 .. 70
        dotSizeSeekBar.max = 70
        dotSizeSeekBar.progress = ((config.dotScale - 0.65f) * 100f).toInt().coerceIn(0, 70)
        dotSizeSeekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser) {
                    val scale = 0.65f + (progress / 100f)
                    updateConfig(config.copy(dotScale = scale))
                }
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        // verticalBias: 0.25f .. 0.78f mapped to 0 .. 53
        verticalBiasSeekBar.max = 53
        verticalBiasSeekBar.progress = ((config.verticalBias - 0.25f) * 100f).toInt().coerceIn(0, 53)
        verticalBiasSeekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser) {
                    val bias = 0.25f + (progress / 100f)
                    updateConfig(config.copy(verticalBias = bias))
                }
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        switchTodayRing.isChecked = config.showTodayPulseRing
        switchTodayRing.setOnCheckedChangeListener { _, isChecked ->
            updateConfig(config.copy(showTodayPulseRing = isChecked))
        }

        switchIncludeTodayPassed.isChecked = config.includeTodayAsPassed
        switchIncludeTodayPassed.setOnCheckedChangeListener { _, isChecked ->
            updateConfig(config.copy(includeTodayAsPassed = isChecked))
        }

        switchShowPercent.isChecked = config.showPercent
        switchShowPercent.setOnCheckedChangeListener { _, isChecked ->
            updateConfig(config.copy(showPercent = isChecked))
        }
    }

    private fun setupSimulationControls() {
        val today = LocalDate.now()
        simulateSeekBar.max = Year.of(today.year).length() - 1
        simulateSeekBar.progress = today.dayOfYear - 1

        simulateSeekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser) {
                    val year = LocalDate.now().year
                    previewDate = LocalDate.ofYearDay(year, progress + 1)
                    refreshUi()
                }
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        resetTodayButton.setOnClickListener {
            previewDate = LocalDate.now()
            simulateSeekBar.max = Year.of(previewDate.year).length() - 1
            simulateSeekBar.progress = previewDate.dayOfYear - 1
            refreshUi()
        }
    }

    private fun setupSetWallpaperButton() {
        setWallpaperButton.setOnClickListener {
            WallpaperPreferences.save(this, config)
            val component = ComponentName(this, YearDotsWallpaperService::class.java)
            val intent = Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER).apply {
                putExtra(WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT, component)
            }
            try {
                startActivity(intent)
            } catch (_: ActivityNotFoundException) {
                try {
                    startActivity(Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER))
                } catch (_: Exception) {
                    Toast.makeText(
                        this,
                        getString(R.string.wallpaper_chooser_error),
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    private fun updateConfig(newConfig: WallpaperConfig) {
        config = newConfig
        WallpaperPreferences.save(this, config)
        refreshUi()
    }

    private fun refreshUi() {
        previewView.updateState(config, previewDate)
        val progress = YearProgress.fromDate(previewDate)
        val daysLeft = progress.daysLeft(config.includeTodayAsPassed)
        val daysPassed = progress.daysPassed(config.includeTodayAsPassed)
        val isRealToday = previewDate == LocalDate.now()

        summaryText.text = getString(
            R.string.summary_format,
            daysLeft,
            daysPassed,
            progress.totalDays
        )
        simulateDateLabel.text = if (isRealToday) {
            "Previewing Today · ${previewDate.format(dateFormatter)}"
        } else {
            "Simulating · ${previewDate.format(dateFormatter)} (Day ${progress.dayOfYear}/${progress.totalDays})"
        }
        resetTodayButton.visibility = if (isRealToday) View.GONE else View.VISIBLE
    }
}
