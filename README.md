<p align="center">
  <img src="docs/icon.svg" width="96" height="96" alt="PhantomDrain Icon" />
</p>

<h1 align="center">PhantomDrain</h1>

<p align="center">
  <a href="https://github.com/tailgunnerx/PhantomDrain"><img src="https://img.shields.io/badge/Platform-Android%207.0%2B-3DDC84?logo=android&logoColor=white" alt="Platform" /></a>
  <a href="https://github.com/tailgunnerx/PhantomDrain"><img src="https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?logo=kotlin&logoColor=white" alt="Kotlin" /></a>
  <a href="https://github.com/tailgunnerx/PhantomDrain/releases/latest"><img src="https://img.shields.io/badge/Version-1.3-A855F7" alt="Version" /></a>
  <a href="#privacy--permissions"><img src="https://img.shields.io/badge/100%25-Offline%20%26%20No%20Root-34D399" alt="Offline" /></a>
</p>

**PhantomDrain** is a 100% offline, no-root Android battery drain analyzer, charger & cable quality tester, background network watchdog, and home screen widget suite built with Jetpack Compose.

Built to answer the two questions Android's stock battery settings never clearly explain:
1. **Why is my battery draining while the screen is off?** (Cell wear vs. background data/wakeups)
2. **Is my charger and cable actually good—or silently bottlenecking my phone?**

---

## Screenshots

| Live Monitor & Charger Rating | Background Watchdog | Guided Troubleshooting | Settings & Changelog |
| :---: | :---: | :---: | :---: |
| <img src="docs/screenshots/monitor.png" width="210" alt="Monitor" /> | <img src="docs/screenshots/watchdog.png" width="210" alt="Watchdog" /> | <img src="docs/screenshots/troubleshoot.png" width="210" alt="Troubleshoot" /> | <img src="docs/screenshots/settings.png" width="210" alt="Settings" /> |

---

## Features

### 1. Live Battery & Cell Health Monitor
- **Real-Time Telemetry**: Live battery percentage ring, instantaneous & average current draw (`mA`), voltage (`V`), temperature (`°C`), and battery health status.
- **Estimated Full-Charge Capacity**: Computes approximate remaining vs. full-charge capacity (`mAh`) from `BATTERY_PROPERTY_CHARGE_COUNTER` to help distinguish aging battery chemistry from software drain.
- **Live Current Sparkline**: Rolling graph of discharge (`+mA`) and charge (`-mA`) spikes over time.

### 2. Charger & Cable Quality Rating
Measures real-time wattage (`W = mA × V`), power source (`AC Wall Charger`, `USB Port`, `Wireless Pad`, `Dock`), and session Min/Max `mA` to rate your charger and cable:

| Tier | Power / Current | What It Means |
| :--- | :--- | :--- |
| **Best (Super Fast)** | ≥ 16 W or ≥ 2800 mA | High-wattage PD/PPS charger & healthy cable |
| **Good (Fast)** | 10–16 W or 1800–2800 mA | Solid fast-charging speed |
| **OK (Standard)** | 5–10 W or 900–1800 mA | Standard 5V charging — a USB-C PD charger will be faster |
| **Slow (Weak)** | 2.2–5 W or 400–900 mA | Weak power delivery — check your cable or adapter |
| **Very Bad (Trickle)** | < 2.2 W or < 400 mA | Barely charging — replace cable or power brick |

### 3. Ampere-Style Home Screen Widgets (Light & Dark)
- Includes both **PhantomDrain (Dark)** and **PhantomDrain (Light)** 2×2 home screen widgets.
- Displays live current (`mA`), charging/discharging status, battery percentage, and temperature.
- Color-coded by state: **Orange** (Discharging), **Teal** (Charging), **Blue** (Full), and **Red** (Over-voltage / Overheat alerts).

### 4. Background Data Watchdog
- Correlates per-app Wi-Fi & mobile upload (`TX`) and download (`RX`) traffic against foreground screen time across **1h**, **6h**, and **24h** windows.
- Assigns a **0–100 Risk Score** to surface apps quietly transmitting data while unused, while filtering out common keyboard/IME false positives.
- One-tap shortcut on any app to open Android **App Info** to restrict background battery, force stop, or uninstall.

### 5. Guided Troubleshooting & Screen-Off Baseline Test
- **Screen-Off Baseline Test**: Tap **Start**, lock your phone for 15–30 minutes, then tap **Analyze Now** to measure exact standby `%/hr` drain (`Healthy < 2%/hr`, `Elevated 2–5%/hr`, `Abnormal > 5%/hr`) and list the apps active during that exact window.
- **5-Step Diagnostic Checklist**: Practical workflow covering Usage Access, standby baselines, high-TX culprits, Deep Sleeping Apps, and optional `adb shell dumpsys batterystats` kernel wakelock inspection.

---

## Privacy & Permissions
- **100% Offline**: No analytics, no ads, no cloud sync, no internet permission required.
- **`PACKAGE_USAGE_STATS` (Usage Access)**: Optional; required only for the **Watchdog** tab and **Baseline Test** to read per-app background network and foreground usage stats locally on-device.
- **`QUERY_ALL_PACKAGES`**: Used locally to resolve installed package names into readable app names in the Watchdog list.

---

## Building from Source
Requires Android SDK 36 and JDK 17+:
```bash
git clone https://github.com/tailgunnerx/PhantomDrain.git
cd PhantomDrain
./gradlew assembleDebug
```

## Changelog
See [CHANGELOG.md](CHANGELOG.md) (also viewable in-app via **Settings → Changelog**).
