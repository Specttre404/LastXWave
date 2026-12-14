<div align="center">

  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/assets/hero-banner-dark.svg">
    <img src="docs/assets/hero-banner-light.svg" alt="LastXWave Hero Banner" width="100%">
  </picture>

  <br /><br />

  <p align="center">
    <picture>
      <source media="(prefers-color-scheme: dark)" srcset="docs/assets/badges/status-dark.svg">
      <img src="docs/assets/badges/status-light.svg" alt="Status">
    </picture>
    &nbsp;&nbsp;
    <picture>
      <source media="(prefers-color-scheme: dark)" srcset="docs/assets/badges/version-dark.svg">
      <img src="docs/assets/badges/version-light.svg" alt="Version">
    </picture>
    &nbsp;&nbsp;
    <picture>
      <source media="(prefers-color-scheme: dark)" srcset="docs/assets/badges/platform-dark.svg">
      <img src="docs/assets/badges/platform-light.svg" alt="Platform">
    </picture>
  </p>

  <p align="center">
    <picture>
      <source media="(prefers-color-scheme: dark)" srcset="docs/assets/badges/ui-dark.svg">
      <img src="docs/assets/badges/ui-light.svg" alt="UI System">
    </picture>
    &nbsp;&nbsp;
    <picture>
      <source media="(prefers-color-scheme: dark)" srcset="docs/assets/badges/visual-dark.svg">
      <img src="docs/assets/badges/visual-light.svg" alt="Visuals">
    </picture>
    &nbsp;&nbsp;
    <picture>
      <source media="(prefers-color-scheme: dark)" srcset="docs/assets/badges/audio-dark.svg">
      <img src="docs/assets/badges/audio-light.svg" alt="Audio Engine">
    </picture>
  </p>

  <p align="center">
    <picture>
      <source media="(prefers-color-scheme: dark)" srcset="docs/assets/badges/framework-dark.svg">
      <img src="docs/assets/badges/framework-light.svg" alt="Framework">
    </picture>
    &nbsp;&nbsp;
    <picture>
      <source media="(prefers-color-scheme: dark)" srcset="docs/assets/badges/language-dark.svg">
      <img src="docs/assets/badges/language-light.svg" alt="Language">
    </picture>
    &nbsp;&nbsp;
    <picture>
      <source media="(prefers-color-scheme: dark)" srcset="docs/assets/badges/architecture-dark.svg">
      <img src="docs/assets/badges/architecture-light.svg" alt="Architecture">
    </picture>
  </p>

  <br />

  [**Vision**](#-vision--philosophy) &nbsp;•&nbsp;
  [**Features**](#-flagship-features) &nbsp;•&nbsp;
  [**Expressive Glass**](#-2-expressive-glass-design-engine) &nbsp;•&nbsp;
  [**Audio Architecture**](#-1-hi-res-audio--native-c20-dsp-suite) &nbsp;•&nbsp;
  [**Changelog**](CHANGELOG.md) &nbsp;•&nbsp;
  [**Roadmap**](ROADMAP.md) &nbsp;•&nbsp;
  [**Security**](SECURITY.md) &nbsp;•&nbsp;
  [**Contributing**](CONTRIBUTING.md) &nbsp;•&nbsp;
  [**Credits**](#-credits--acknowledgements)

  <br />

</div>

---

## 🎵 About LastXWave

**LastXWave** (`Specttre404/LastXWave`, maintained by [`@Ishan____404`](https://github.com/Specttre404)) is an independent, open-source, local-first Android audiophile music player built natively with **Jetpack Compose**, **AndroidX Media3 / ExoPlayer**, and a custom **Native C++20 JNI Audio Engine** (`libsoxr` resampling, 31-band EQ, Studio Master Clarity, Direct USB DAC routing).

Distributed directly as a **single ultra-lightweight ~18 MB Release APK** (`:app`), LastXWave delivers high-fidelity audio playback, full offline media management, rich synced TTML/LRC lyrics, and an expressive visual interface—with **zero cloud accounts, zero telemetry, zero analytics, zero ads, and zero paywalls**.

---

## 🌟 Vision & Philosophy

> *"Pure Sound. True Ownership. Crafted for Audiophiles."*

1. **Local-First Ownership:** Your playlists (Room DB + SAF M3U8/CSV), audio presets, playback history, and listening habits belong exclusively on your device.
2. **Truthful Audio Engineering:** No fake badges, placebo toggles, or arbitrary upsampling. Every bit-depth, sample rate, USB DAC verdict, and live 60ms dBFS/LUFS meter is measured directly from the live audio pipeline.
3. **Expressive Glass Craft:** Merging **Google Material 3 Expressive** (Android 18 Beta 1 spatial springs, morphing shapes, Google Sans Flex variable typography) with **Apple Liquid Glass** (iOS 27.3 RC optical refraction, specular rims, continuous clarity control, gliding touch lenses) backed by first-class accessibility (Reduce Transparency, Increase Contrast, Reduced Motion).
4. **Lean Engineering Discipline:** Single Android-only Release APK, Next-Gen R8 Full Mode shrinking, zero `:tv`/`:wear` bloat, and fast 120Hz UI responsiveness.

---

## 🚀 Flagship Features

### 🎧 1. Hi-Res Audio & Native C++20 DSP Suite
- **24-bit/192kHz & 24-bit/96kHz FLAC Streaming:** Network-aware quality tiering with live provider latency diagnostics (`HEALTHY` / `DEGRADED` / `FALLBACK`).
- **Direct USB DAC Bit-Perfect Routing:** Bypasses Android's system mixer via OpenSL ES / AAudio native sinks with truthful live **Signal Path Verification** (`SignalPathDialog`).
- **Live 60ms dBFS & LUFS Telemetry:** Measured Peak L/R dBFS, Short-Term LUFS, and Stereo Correlation meters updated live during playback.
- **Studio Master Clarity & Native C++20 DSP:**
  - 31-Band Equalizer + Preamp Gain (live coefficient smoothing without playback interruption).
  - 3-Band Multiband Compressor (MBC) Night Mode (8:1 ratio + soft-knee limiter).
  - High-precision `libsoxr` Resampling, AutoEQ preset parser (10,000+ headphone profiles), Liveprog script engine, Stereo Balance, Mono Downmix, and Hearing Guard dB limiters.
- **On-Device Smart DJ Automix:** `SmartAutomixEngine` with `>8-Min Track OOM Guard`, MediaTek SoC tempo ramp clamps, and seamless gapless crossfading.

### 🎨 2. Expressive Glass Design Engine
- **Unified iOS 27.3 RC × Android 18 M3 Expressive Aesthetics:** Single-pass AGSL optical glass refraction, directional specular bezel highlights, and darkened readability rims.
- **Continuous Glass Clarity Control:** Continuous `0%` (crystal-clear refractive lens) ↔ `100%` (frosted glass) clarity slider with live 120Hz preview stage.
- **Floating Edge-to-Edge Liquid Glass Pill Dock:** Edge-to-edge `32.dp` capsule floating dock with expressive shape-morphing tab indicators.
- **Redesigned Full Player:** Editorial top bar, asymmetric metadata typography, morphing Play/Pause FAB, and single-row floating utility capsule.
- **7 Distinct Seekbar Styles:** `Android 18 Wavy Fluid`, `Nuvia Live Waveform` (48 acoustic spectrum bars), `Prism Neon Ribbon` (#7F52FF → #00E5FF → #FF2E93), `ViVi Capsule Stadium`, `Analog Mixing Console`, `Metro Segmented Dash`, and `Cider Minimal Needle`.
- **Local `.mp4` Canvas Backdrop Resolver:** Zero-dependency `TextureView` loop player for local sidecar and linked animated covers.

### ⚙️ 3. Native Power Tweaks Pack
- **Start Page Selector:** Configure startup tab (`Feed`, `Discover`, `Playlists`, `Downloads`).
- **Floating Dock Customization:** Optional 4th `Downloads` nav tab, `Icon-Only Dock` mode (`54.dp` compact capsule), and gliding glass drop animations.
- **Privacy Link Sanitizer:** Automatically strips tracking parameters (`?si=`, `utm_*`, `fbclid=`) when sharing songs, albums, or playlists.
- **Permanent Repeat Mode:** Persists Repeat Off / All / One setting across cold app restarts.
- **List Cover Sizing:** Customizable track row thumbnail size (`Compact 48dp`, `Standard 56dp`, `Large 68dp`).
- **Player & Gestures:** Disable Dynamic Player Color (force obsidian `#07090F` / AMOLED `#000000`), Icon-Only Player Buttons, Disable Artwork Swipe-to-Skip, and Force Portrait orientation lock.

### 📜 4. Synced Lyrics & OS Integration
- **TTML & LRC Lyrics Engine:** Duet agent alignment (`ttm:agent`), background vocals (`x-bg`), syllable timing, LRCLIB / LRC.red / Kugou fallback, and built-in LRC editor.
- **Status Bar Synced Lyrics:** Broadcasts active lyric line to Lyric Getter API (`cn.lyric.getter.api`) and Super Lyric API (`com.hchen.superlyric`).
- **Jetpack Glance Home Widget & Quick Settings Tile:** Reactive `CompactPlayerGlanceWidget` and QS "Identify Song" Tile Service.
- **SAF M3U8 & CSV Transfer:** SAF document export/import compatible with Exportify CSV and standard M3U8 playlists directly into Room DB.

---

## 🛠️ Build & Distribution

LastXWave is built with standard Android Gradle Tooling and compiled under **JDK 21**, **NDK 28.2**, and **CMake 3.22.1**.

### Local Build Commands

```bash
# 1. Compile Release Kotlin sources
./gradlew app:compileReleaseKotlin

# 2. Run unit test suite (45 passed tests)
./gradlew app:test

# 3. Assemble single ultra-lightweight Release APK
./gradlew app:assembleRelease
```

The compiled Release APK will be generated at:
`app/build/outputs/apk/release/app-release.apk` (~18.0 MB)

---

## 📊 Project Status & Roadmap

LastXWave is actively maintained as a production-grade open-source project.

- **Current Version:** `v2026.12` (Expressive Glass & Power Tweaks Release)
- **Changelog:** Detailed version history in [`CHANGELOG.md`](CHANGELOG.md).
- **Roadmap:** Future plans and permanent non-goals in [`ROADMAP.md`](ROADMAP.md).

---

## 🛡️ Security & Policies

Please refer to our repository policy guidelines:

- 🔒 **Security Policy & Vulnerability Reporting:** [`SECURITY.md`](SECURITY.md)
- 🤝 **Contributing Guidelines:** [`CONTRIBUTING.md`](CONTRIBUTING.md)
- 📜 **Code of Conduct:** [`CODE_OF_CONDUCT.md`](CODE_OF_CONDUCT.md)
- ⚠️ **Disclaimer:** [`DISCLAIMER.md`](DISCLAIMER.md)

---

## 💖 Credits & Acknowledgements

LastXWave is built on top of incredible open-source projects and community software:

- **Upstream & Open-Source Community:** Upstream project contributors, AndroidX Media3 / ExoPlayer, Room, Hilt, and Kotlin Coroutines.
- **Native Audio DSP:** `libsoxr` high-quality audio resampling library, OpenSL ES, and AAudio native sinks.
- **Design Systems & Fonts:** Google Material 3 Expressive, Google Sans Flex variable font, and Apple iOS Liquid Glass design aesthetics.
- **Lyrics Providers:** [LRCLIB](https://lrclib.net), SyncLRC / LRC.red, and Kugou KRC.
- **Community UX Inspiration:** Community features inspired by **Morphe YT Music (v9.50.51+)**, **southstar21-patches**, **M3-Redesign**, and **PatchLab**.
- **Architect & Maintainer:** Built and maintained by Ishan ([`@Ishan____404`](https://github.com/Specttre404) / `Specttre404`).

---

## 📄 License

LastXWave is distributed under the terms of the **GNU General Public License v3.0 (GPL-3.0)**.
See the [`LICENSE`](LICENSE) file for full details.

<div align="center">
  <sub>Copyright © 2026 Ishan (@Ishan____404) · LastXWave Project</sub>
</div>
