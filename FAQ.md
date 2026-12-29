# LightGen — Community Q&A (v1.0.0)

### 1. How does LightGen improve smoothness?
LightGen pairs a native C++ optical synthesis engine, adaptive Refresh-Rate Lock, **Competitive Low Latency**, and **Deep Booster** background cleanup while operating strictly as an external Liquid Glass overlay — never patching or modifying game files.

### 2. What are the 7 live Visual Filters in v1.0.0?
LightGen includes **Shadow / Night-Vision** (`NIGHT`), **Tactical Edge** (`EDGE`), **True OLED Black** (`OLED`), **Anime / Cel-Shaded** (`ANIME`), **Cyberpunk** (`CYBER`), **Thermal Scope** (`THERMAL`), and **Eye-Care Warm** (`WARM`) rendered in a single NaN-safe GLSL shader pass alongside **Spatial Sharpness** and **HDR Vibrance**.

### 3. How does the Ultra-Light Screen Recorder work?
The Screen Recorder uses Android's hardware `MediaProjection` + `H.265 (HEVC)` encoder by default with sublinear auto-bitrate, optional microphone capture (`192 kbps AAC`), a **Clean gameplay (hide HUD in recording)** toggle, and **1-tap Clean Screenshot** saving directly to your device (`Movies/LightGen` and `Pictures/LightGen`).

### 4. What does Fair-Play Mode do?
Enabling **Fair-Play Pure Display Mode** (or **Auto Fair-Play** for PUBG Mobile, BGMI, CODM, Free Fire, Wild Rift, etc.) locks **Tactical Crosshair**, **Tactical Visual Filters** (`NIGHT`, `EDGE`, `THERMAL`), **Mistouch Guard**, **Auto-Boost**, and **Private Vault** off cleanly. Review **Settings → Account & Anti-Cheat Safety** anytime.

### 5. Why are low-end GPUs capped at 2× or blocked?
Pushing beyond hardware compute limits causes stutter and excessive heat. Low-end chips enforce a sealed **`2×` cap**, while unsupported GPUs (32-bit, PowerVR, software Vulkan, `< Vulkan 1.1`) block Frame Generation cleanly and keep Deep Booster, Filters, HUD, and Refresh Lock available.

### 6. How do I update LightGen?
Open **Settings → Smart Auto-Updater** (`CHECK`), or download the latest verified APK directly from [github.com/moon-light-code/LightGen/releases](https://github.com/moon-light-code/LightGen/releases). Updates are checked against `version.json` and verified via SHA-256 before installer handoff.
