# PhantomDrain

Android battery drain & background network watchdog built with Jetpack Compose.

## Features
- **Monitor**: Real-time battery percentage ring, current draw (mA), temperature, voltage, estimated full-charge capacity, and live current-draw sparkline.
- **Watchdog**: Correlates per-app Wi-Fi/mobile upload & download traffic against foreground screen time (1h / 6h / 24h) to flag background data drainers, with one-tap navigation to Android App Info.
- **Troubleshoot**: Interactive Screen-Off Baseline Test (`%/hr` standby drain verdict + apps active during the test window) and a 5-step diagnostic checklist.

## Build
```bash
./gradlew assembleDebug
```
