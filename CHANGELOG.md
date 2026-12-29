# Changelog

All notable changes to **LightGen** are documented in this file.

## v1.0.0 (Official Release) — 2026-12-29

Official global release of **LightGen v1.0.0** (`github.com/moon-light-code/LightGen`) — graduating the Obsidian Black & Pearl White Liquid Glass suite with live visual filters, ultra-light H.265 screen recording, Fair-Play safety controls, and strict hardware verification.

- **Official release polish:** Removes the `BETA` badge across the app UI, introduces synced Boot Splash & post-update **What's New** dialog, and adds the unified **Competitive Low Latency** (`sfLead = 3`) toggle layout under Frame Generation.
- **7 live visual filters:** Single-blend, NaN-safe GLSL passes for **Shadow / Night-Vision** (`NIGHT`), **Tactical Edge** (`EDGE`), **True OLED Black** (`OLED`), **Anime / Cel-Shaded** (`ANIME`), **Cyberpunk** (`CYBER`), **Thermal Scope** (`THERMAL`), and **Eye-Care Warm** (`WARM`) — with Fair-Play lock indicators on tactical filters.
- **Ultra-light H.265 Screen Recorder & Clean Screenshot:** Simplified recorder configuration (`480P / 720P / 1080P / NATIVE`, `30 / 60 / 90 / 120` FPS, `H.265` default with sublinear auto-bitrate, `192 kbps` AAC audio, `LG-FG FPS / ORIGINAL`, `GAME / MIC / BOTH / MUTE`, and **Clean gameplay** toggle) plus **1-tap Clean Screenshot** saving directly to local storage via `MediaStore`.
- **Fair-Play Mode & Anti-Cheat Safety Audit:** Added **Fair-Play Pure Display Mode**, **Auto Fair-Play (Competitive Games)**, transparent **Anti-Cheat Safety Audit** dialog, **Run Live Self-Test**, **Reset Display & System Overrides**, and optional **Seasonal Snow** appearance effect.
- **Strict hardware verification & cross-device tuning:** Added **Samsung Galaxy A56 (`Exynos 1580` / `Xclipse 540`)** tuned profile, strict rejection for incompatible chips (32-bit, PowerVR, software Vulkan, `< Vulkan 1.1`) with Frame-Gen blocker diagnostics, sealed **`2×` cap** on low-end GPUs, adaptive duplicate-frame pre-filter, universal ABI packaging (`arm64-v8a` + `armeabi-v7a` + `x86_64`), and **`PING`** readout in Metrics Studio & overlay HUD.
- **Smart Auto-Updater:** Added **SHA-256 checksum verification** on APK downloads in `UpdateChecker` with `FileProvider` install handoff.

---

## v1.0.0-beta (Open Beta) — 2026-12-27

Initial clean-room release of **LightGen** (`github.com/moon-light-code/LightGen`):

- **Obsidian Black & White Liquid Glass UI:** Built in Jetpack Compose with the Aperture Engine screen, Deep Booster dial, Metrics Studio live preview, Games & Private Vault hub, and streamlined Settings screen.
- **Native C++ NDK Probe & Optical Engine:** Runtime `libvulkan.so` + GLES 3 hardware probe returning an automatic 3-tier Compatibility Verdict (`Guaranteed`, `Beta`, `Lightweight`) plus `highp` optical-flow, CAS spatial sharpness, and HDR vibrance shaders.
- **In-Game Floating Command Dock & Edge Beacon:** Movable edge trigger opening a translucent 4-tab Command Dock (`LG-FG`, `METRICS`, `BOOST`, `AIM`), draggable Metrics HUD (`PILL` / `STACKED`), and Tactical Crosshair (`DOT`, `CROSS`, `OPEN`, `CHEVRON`).
- **Zero-Root Bridge & GitHub Releases:** Shizuku privileged shell service + Wireless Debugging pairing helper, automatic pause/resume on Home/Recents/Screen Off, and GitHub Actions APK builds.
