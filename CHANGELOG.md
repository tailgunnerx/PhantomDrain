# Changelog

## v1.3 (2026-12-27)
- Widgets now display live Charger Quality & Wattage (`Best • 22.4W`, `Good`, `OK`, `Slow`, `Bad`) with color-coded quality accents.
- Added instant widget refresh on charger plug/unplug (`ACTION_POWER_CONNECTED` / `ACTION_POWER_DISCONNECTED`) plus tap-header-to-refresh.
- Added custom PhantomDrain adaptive launcher icon.

## v1.2 (2026-12-27)
- Added Charger Quality Rating (Best / Good / OK / Slow / Very Bad) with live wattage (W), plugged source, and cable/adapter diagnostics.
- Added Ampere-style Light and Dark Home Screen Widgets showing live mA, charging/discharging status, battery %, and temperature.
- Fixed status bar and navigation bar icon contrast on dark theme so system icons (clock, battery, signal) are always visible.
- Polished UI with vector navigation icons, refined card borders, and reduced false-positive risk scores for keyboard/IME apps.

## v1.1 (2026-12-27)
- Added Settings button in the top bar with app preferences, Changelog viewer, and direct link to the GitHub repository (`github.com/tailgunnerx/PhantomDrain`).

## v1.0 (2026-12-07)
- Initial release of PhantomDrain.
- Live Battery & Cell Health monitor (percentage ring, current draw mA, temperature, voltage, estimated full-charge capacity, live sparkline).
- Background Data Watchdog correlating per-app Wi-Fi/mobile traffic against foreground screen time (1h / 6h / 24h) with one-tap Android App Info shortcut.
- Guided Drain Troubleshooting tab with interactive Screen-Off Baseline Test and 5-step S23 diagnostic checklist.
