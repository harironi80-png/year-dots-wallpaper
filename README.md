# Year Dots Daily — Android Live Wallpaper

A lightweight, battery-efficient Android **Live Wallpaper** that visualizes every day of the current year as a grid of dots:

- **Passed days turn gray**: Every day that passes automatically turns muted gray.
- **Today highlighted**: The current day stands out with an accent dot and subtle glow ring (or can be toggled to turn gray immediately).
- **Days left counter**: Displays how many days remain in the year, a progress bar, and passed/total counts (`% left`).
- **Automatic daily updates**: Listens to midnight rollovers, `ACTION_DATE_CHANGED`, timezone changes, and screen wake events (`ACTION_SCREEN_ON`)—with zero background polling when the screen is off.

## Customization

Open the **Year Dots** app to preview and customize:
- **5 Color Palettes**: Obsidian, Nordic Slate, Forest Sage, Solaris Gold, Rose Ink
- **3 Dot Layouts**: Classic Grid (15 columns), Compact Block (20 columns), 12 Month Blocks
- **Counter Placement**: Below dots, Above dots, or Dots Only
- **Position & Sizing**: Dot size slider, vertical offset slider (to clear lock-screen clocks), and toggle switches
- **Day Simulator**: Scrub through any day of the year in the preview to see how dots turn gray over time

## Download APK (Android)

Download directly on your Android phone:
- **[YearDots-v1.0.0.apk](https://github.com/harironi80-png/year-dots-wallpaper/raw/main/releases/YearDots-v1.0.0.apk)**

## Build & Install

```bash
./gradlew testDebugUnitTest assembleDebug
```

Debug APK output:
`app/build/outputs/apk/debug/app-debug.apk`

Install onto a connected Android device via ADB:
```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Then open **Year Dots** on your phone and tap **Set as Live Wallpaper** (Home screen, or Home & Lock screen).
