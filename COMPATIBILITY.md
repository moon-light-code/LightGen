# LightGen — Device & Processor Compatibility (v1)

## Minimum Requirements

- **Android 10 or higher (API 29+, 64-bit arm64-v8a)** · **Modern GPU with GLES 3 / Vulkan** · **Zero Root needed**
- **Android 11–17 activation:** Built-in Wireless Debugging pairing flow or Shizuku.
- **Android 10 activation:** Shizuku detection or copyable 1-line PC USB ADB command.

## Automatic Hardware Optimization & 3-Tier Verdict

On launch, LightGen runs a native C++ Vulkan/GLES hardware probe and displays an upfront **3-tier Compatibility Verdict**:

- **Guaranteed · Verified Working** — Proven hardware path with full frame-synthesis support.
- **May Not Work · Beta** — Experimental / variable driver path; start in Economy Mode (`2×`, `20%–35%` Flow Scale).
- **Lightweight Mode · Perf Only** — Hardware compute sits outside real-time frame-synthesis headroom; unlocks **Deep Booster, Spatial Sharpness + HDR Vibrance, Refresh-Rate Lock, Metrics HUD, Tactical Crosshair, Focus Shield, and Private Vault**.

## Recommended Setup for Best Thermals & Smoothness

- **Turn OFF your phone's built-in gaming overlay:** Disable **Game Turbo** (POCO / Xiaomi / Redmi), **Game Booster** (Samsung), **Games Toolkit** (OnePlus / realme / OPPO), **Ultra Game Mode** (vivo / iQOO), **Moto Gametime** (Motorola), **Game Genie** (ASUS), **XArena / Game Mode** (Infinix / Tecno), built-in FPS counters, and floating chat bubbles before playing.
- **Use a phone cooler during Frame Generation:** Higher FPS (`2×` / `3×`) drives extra GPU and display throughput, which naturally increases battery drain and heat.
- **Keep Flow Scale on `AUTO`:** Automatically scales motion-tracking resolution to match your GPU tier and thermal headroom.
