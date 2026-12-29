# LightGen — Privacy Policy (v1.0.0)

LightGen (`github.com/moon-light-code/LightGen`) is a local, offline-first Android utility. Your data stays on your device.

## What LightGen does NOT collect
- No user accounts or sign-in.
- No analytics, tracking, ad SDKs, or telemetry upload.
- No collection or upload of personal identifiers, files, screen recordings, or screenshots.
- Microphone audio is accessed **only** if you explicitly choose `MIC` or `BOTH` and grant `RECORD_AUDIO` during a local screen recording.

## Network access
LightGen uses the internet solely when you trigger **Smart Auto-Updater** (`CHECK` / download against `moon-light-code/LightGen/main/version.json` and GitHub Releases) or tap **GitHub** / **Report Issue** links to `https://github.com/moon-light-code/LightGen`.

## Local storage & permissions
- Preferences, per-game profiles, and session stats remain inside private app storage.
- User-initiated H.265 recordings (`Movies/LightGen`) and Clean Screenshots (`Pictures/LightGen`) are saved strictly on your device via Android `MediaStore`.
- Optional permissions (`SYSTEM_ALERT_WINDOW`, `POST_NOTIFICATIONS`, Battery Exemption, Wireless Debugging / Shizuku, `MediaProjection`, `RECORD_AUDIO`) are requested transparently with zero Accessibility Service usage.
