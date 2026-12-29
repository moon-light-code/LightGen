# LightGen — Device & Processor Compatibility (v1.0.0)

## Minimum Requirements

- **Android 10 or higher (64-bit `arm64-v8a`)** · **Hardware Vulkan 1.1+ GPU** · **Zero Root needed**
- **Android 11–17 activation:** Built-in Wireless Debugging, Shizuku, PC ADB, or optional Direct Root.
- **Android 10 activation:** One-tap Shizuku detection, copyable 1-line PC USB ADB command, or optional Direct Root (`TRY SU`).
- **Universal APK packaging:** `arm64-v8a` + `armeabi-v7a` + `x86_64`. Optical frame generation requires 64-bit hardware with Vulkan 1.1+ compute support.

## Automatic Hardware Verification & 3-Tier Verdict

On startup, LightGen runs its native C++ `libvulkan.so` + GLES 3 micro-probe (`PROBE_SCHEMA_VERSION = 2`) and displays your upfront **3-tier Compatibility Verdict**:

- **Guaranteed · Verified Working** — Proven hardware path with full frame-generation support.
- **Driver Check** — Variable driver path; starts safely capped at `2×` with `AUTO` or `20%–35%` Flow Scale.
- **Not Working · Unsupported** — Strictly blocked from Frame Generation (32-bit-only `armeabi-v7a`, PowerVR, software Vulkan renderers, legacy GPUs, or `< Vulkan 1.1`). Displays a clear Frame-Gen blocker notice and unlocks **Lightweight Performance Mode** (Deep Booster, 7 Visual Filters, Sharpness + HDR Vibrance, Refresh-Rate Lock, Metrics HUD, Tactical Crosshair, Focus Shield & Vault).

## Hardware Tiers

1. **Flagship** — Full synthesis unlocked (`2×`, `3×`, and Custom multipliers up to 240 Hz panel-dependent, plus up to `100%` Flow Scale headroom). Covers Adreno 725/730/735/740/750/8xx, Immortalis / Mali-G715 / Mali-G720, and Xclipse 9xx.
2. **Upper-Mid** — Balanced mode with thermal-adaptive `AUTO` Flow Scale tuning (including dedicated **Samsung Galaxy A56 (`Exynos 1580` / `Xclipse 540`)** tuning, Adreno 650/660/720, Mali-G615/G710).
3. **Economy Mode (`20%–35%` Flow Scale, Sealed `2×` Cap)** — Lightweight profile for mid-range and budget GPUs (`Adreno 610/618/619/642/702/710`, `Mali-G57/G68/G77/G78/G610`) targeting smooth `30 → 60 FPS`. Low-end GPUs are **strictly capped at `2×`** to preserve thermal stability and prevent stutter.

## Recommended Tips

- **Turn OFF OEM gaming overlays** (Game Turbo, Game Booster, Games Toolkit, Ultra Game Mode, Moto Gametime, Game Genie, XArena) before launching games with LightGen.
- **Use a phone cooler** for extended `2×` / `3×` sessions to avoid thermal throttling and preserve steady frame pacing.
- **Keep Flow Scale on `AUTO`** so LightGen automatically adapts to GPU headroom.
