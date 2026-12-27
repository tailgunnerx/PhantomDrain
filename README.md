# PhantomDrain

100% offline Android battery drain analyzer, charger quality tester, background network watchdog, and Ampere-style home screen widgets built with Jetpack Compose.

## Features
- **Live Battery & Cell Health Monitor**: Real-time battery ring, current draw (`mA`), voltage (`V`), temperature (`°C`), estimated full-charge capacity (`mAh`), and a live current-draw sparkline.
- **Charger & Cable Quality Rating**: Measures real-time wattage (`W`), plugged source (AC / USB / Wireless), and session Min/Max `mA` to rate your charger & cable from **Best (Super Fast)** down to **Very Bad (Trickle)**.
- **Ampere-Style Home Screen Widgets**: Includes both **Dark** and **Light** 2×2 widgets color-coded for Discharging, Charging, Full, and Over-voltage/Overheat alerts.
- **Background Data Watchdog**: Correlates per-app Wi-Fi/mobile upload & download traffic against foreground screen time (1h / 6h / 24h) to flag background data drainers, with one-tap shortcuts to Android App Info.
- **Guided Troubleshooting**: Interactive **Screen-Off Baseline Test** (`%/hr` standby drain verdict + apps active during the test window) and a 5-step diagnostic checklist.

## Build
```bash
./gradlew assembleDebug
```

## Changelog
See [CHANGELOG.md](CHANGELOG.md).
