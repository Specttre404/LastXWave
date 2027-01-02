<div align="center">

  <picture>
    <source media="(prefers-color-scheme: dark)" srcset=".github/assets/hero-dark.svg">
    <img src=".github/assets/hero-light.svg" alt="LastXWave v2.8 — Antigravity × 9-OS Harmonious Prism × Canary Stack" width="100%">
  </picture>

  <br /><br />

  <p align="center">
    <img src="https://img.shields.io/badge/Release-v2.8-00B8D4?style=flat-square" alt="LastXWave v2.8">
    &nbsp;
    <img src="https://img.shields.io/badge/Track-Canary%20%7C%20Nightly%20%7C%20Dev-6D28D9?style=flat-square" alt="Canary Nightly Dev Track">
    &nbsp;
    <img src="https://img.shields.io/badge/Optics-9--OS%20Harmonious%20Prism-0EA5E9?style=flat-square" alt="9-OS Harmonious Prism">
    &nbsp;
    <img src="https://img.shields.io/badge/Voice-100%25%20AlgoSpeak-059669?style=flat-square" alt="100% AlgoSpeak-Only">
    &nbsp;
    <img src="https://img.shields.io/badge/Engineered%20With-Antigravity-111827?style=flat-square" alt="Antigravity">
  </p>

  <p align="center">
    <img src="https://img.shields.io/badge/Gradle-9.10--Nightly-02303A?style=flat-square&logo=gradle&logoColor=white" alt="Gradle 9.10 Nightly">
    &nbsp;
    <img src="https://img.shields.io/badge/AGP-9.7.0--alpha03-3DDC84?style=flat-square&logo=android&logoColor=white" alt="AGP 9.7.0-alpha03">
    &nbsp;
    <img src="https://img.shields.io/badge/Kotlin-2.5.20--Beta1-7F52FF?style=flat-square&logo=kotlin&logoColor=white" alt="Kotlin 2.5.20-Beta1">
    &nbsp;
    <img src="https://img.shields.io/badge/Themes-Prism%20Light%20%7C%20Dark%20%2B%20Venom-0284C7?style=flat-square" alt="Prism Light and Dark with Venom">
    &nbsp;
    <img src="https://img.shields.io/badge/Media3-1.12.0--rc02-EA4335?style=flat-square" alt="Media3 1.12.0-rc02">
    &nbsp;
    <img src="https://img.shields.io/badge/16%20KB%20ELF-0x4000-0F766E?style=flat-square&logo=linux&logoColor=white" alt="16 KB ELF Aligned">
  </p>

  <p align="center">
    <a href="https://lastxwave.en.uptodown.com/android"><img src="https://img.shields.io/badge/Published%20on-Uptodown-00AAD5?style=flat-square" alt="Published on Uptodown"></a>
    &nbsp;
    <a href="https://rookieenough.github.io/Orion-Data/app/?id=lastxwave"><img src="https://img.shields.io/badge/Published%20on-Orion%20Store-111827?style=flat-square" alt="Published on Orion Store"></a>
    &nbsp;
    <a href="https://github.com/Specttre404/LastXWave/releases/latest"><img src="https://img.shields.io/badge/Direct%20APK-GitHub%20Releases-2dd4ea?style=flat-square" alt="GitHub Releases"></a>
  </p>

  <br />

  <a href="https://specttre404.github.io/LastXWave/"><b>Live Showcase (specttre404.github.io/LastXWave)</b></a> &nbsp;·&nbsp;
  <a href="#-how-to-install"><b>How to Install</b></a> &nbsp;·&nbsp;
  <a href="#v28-vs-legacy-v1xv24-comparison"><b>v2.8 vs Legacy</b></a> &nbsp;·&nbsp;
  <a href="#3-era-signal-log-lastwavex--ananta-dhvani--lastxwave"><b>Signal Log</b></a> &nbsp;·&nbsp;
  <a href="#9-os-harmonious-prism-dna-2220141198655--100"><b>9-OS Prism DNA</b></a> &nbsp;·&nbsp;
  <a href="#canary--nightly--dev-stack-receipts"><b>Canary Stack</b></a> &nbsp;·&nbsp;
  <a href="#curated-android-daily-drivers-recommended-by-ishan"><b>Daily Drivers</b></a> &nbsp;·&nbsp;
  <a href="#credits--open-source-receipts"><b>Credits</b></a>

  <br /><br />

</div>

> [!NOTE]
> **Package Identity Migration (`com.specttre404.lastxwave`):** LastXWave now ships under the clean package ID `com.specttre404.lastxwave`. Export playlists / EQ JSON (or an encrypted `.lxw` vault) before upgrading over older package builds, since Android treats the new package ID as a fresh install.

> [!IMPORTANT]
> **About LastXWave `v2.8` — Built with Antigravity (Not Another Music Wrapper)**  
> LastXWave is a gatekeep-free, touch-grass offline-first sound rig engineered purely for **Android 15 through Android 18 & Android Canary (`minSdk = 35`, `arm64-v8a`, `16 KB` ELF `0x4000`)**. Zero trackers, un-alived snoops, zero cloud AI SDKs, zero plain-English toggle — every switch, meter, crate, and toast speaks fluent **AlgoSpeak**. Powered by lock-free **C++20 `Oboe 1.11.2` DSP**, **16-band Parametric EQ + AutoEQ `.txt`**, **static `libFLAC 1.5.0`**, **re-engineered 9-OS Harmonious Prism optics (`22/20/14/11/9/8/6/5/5 = 100%`)**, custom Harmonious Prism transport icons across all 5 playback surfaces, all 6 repaired Lyrics motion modes, reworked 5-stop UI Density Scale, **AES-256-GCM `.lxw` vault backups**, and a **Sovereign Offline Kill-Switch**. Verified by **376 / 376** passing unit & architectural guardrail tests (`0` skipped).

<!-- PRESSKIT_GALLERY_START -->
---

<!-- DIST_CHANNELS_README_START -->
## Official Distribution Channels

[![Published on Uptodown](https://img.shields.io/badge/Published%20on-Uptodown-00AAD5?style=for-the-badge)](https://lastxwave.en.uptodown.com/android)
[![Published on Orion Store](https://img.shields.io/badge/Published%20on-Orion%20Store-111827?style=for-the-badge)](https://rookieenough.github.io/Orion-Data/app/?id=lastxwave)
[![GitHub Releases](https://img.shields.io/badge/Direct%20APK-GitHub%20Releases-2dd4ea?style=for-the-badge)](https://github.com/Specttre404/LastXWave/releases/latest)

| Channel | Status | Distribution Model |
| :--- | :--- | :--- |
| **[Uptodown](https://lastxwave.en.uptodown.com/android)** | **Published** | Official Android listing (`com.specttre404.lastxwave`) with security scan receipts & version archive |
| **[Orion Store](https://rookieenough.github.io/Orion-Data/app/?id=lastxwave)** | **Published** | Serverless FOSS Android store pulling signed releases directly from GitHub with local APK verification |
| **[GitHub Releases](https://github.com/Specttre404/LastXWave/releases/latest)** | **Primary** | Direct `4096-bit` RSA signed `arm64-v8a` APK + SHA-256 verification checksums |
<!-- DIST_CHANNELS_README_END -->

<!-- CORE_ARCH_README_START -->
## Core Architecture: Harmonious Prism · Canary Core · AlgoSpeak

- **Harmonious Prism 2027:** Fuses Material 3 Expressive geometry, Refined Liquid Glass optics, Expanded Dark depth, and One UI 9.5 bottom-third thumb reach into exactly two calibrated themes—**`Prism Light`** and **`Prism Dark`**. Polarity flips run through a `380ms` radial **Venom** reveal with frame-0 status/navigation bar sync, `0` tap interception, and `0%` idle GPU burn, while single-pass Trinity Blur stays strictly on detached floating chrome (`0.dp` blur on scrolling lists and lyrics).
- **Canary / Nightly / Dev Core:** Built natively on bleeding-edge primitives instead of legacy compatibility wrappers: lock-free C++20 DSP (`soxr`, `TagLib`, native FLAC/Opus/ALAC 24-bit/96kHz routing), API 33+ AGSL `RuntimeShader` in `RGBA_F16` wide gamut synced to `120Hz–240Hz+` `Choreographer` vsync, 9-OS canary UI primitives, and 100% local SQLite/Room engines (`Signal Ledger`, `Taste Matrix`, `Flow Tuner`, `PrismCardForge`) with zero developer servers and zero tracking.
- **AlgoSpeak:** LastXWave's strict zero-slop interface language treats every badge, sheet, toast, and doc line like hardware telemetry rather than marketing hype. Output pills report verifiable live signal routing (`FLAC · 24-bit · 96kHz · -14.1 LUFS`, honest `BIT-PERFECT` vs. `RESAMPLED (48kHz)` from `AudioTrack`) and local recommendation math (`Affinity + Recency - SkipPenalty`), enforced by automated `SLOP_HITS=0` audits across source code, `docs/index.html`, and `website/index.html`.
<!-- CORE_ARCH_README_END -->

## Live Real-Silicon Captures

<div align="center">
  <table>
    <tr>
      <td align="center" width="50%">
        <img src="docs/assets/screenshots/feed-light-crystal.jpg" alt="LastXWave Light surface Feed and Haze 2.3.0 Glass Mini Player" width="270" />
        <br />
        <sub><b>Tinted Light Feed &amp; Glass Mini Player</b><br />Algo-proof picks · Fresh sonic drops · Haze 2.3.0 blur · custom <code>ic_prism_*</code> icons</sub>
      </td>
      <td align="center" width="50%">
        <img src="docs/assets/screenshots/player-oled-dsp.jpg" alt="LastXWave Obsidian OLED Full Player and C++20 Direct Live DSP Telemetry" width="270" />
        <br />
        <sub><b>Obsidian <code>#000000</code> OLED &amp; C++20 Live DSP</b><br /><code>C++20 DIRECT · OPUS · 143 kbps · Shield: 2</code> · live telemetry &amp; 9-OS seekbars</sub>
      </td>
    </tr>
  </table>

  <p>
    <b>Harmonious Prism 2027 Showcase:</b>
    4-Hub Settings (General / Audio / Appearance / System), unified 5-state Surface Tone with 180ms cross-fade, non-X Acoustic Prism crest, and 1-to-1 App Icon Drip.
    <br />
    <a href="https://specttre404.github.io/LastXWave/"><b>Open Live Showcase &nearr;</b></a>
  </p>
</div>
<!-- PRESSKIT_GALLERY_END -->

---

<!-- DIST_CHANNELS_README_START -->
## Official Distribution Channels

[![Published on Uptodown](https://img.shields.io/badge/Published%20on-Uptodown-00AAD5?style=for-the-badge)](https://lastxwave.en.uptodown.com/android)
[![Published on Orion Store](https://img.shields.io/badge/Published%20on-Orion%20Store-111827?style=for-the-badge)](https://rookieenough.github.io/Orion-Data/app/?id=lastxwave)
[![GitHub Releases](https://img.shields.io/badge/Direct%20APK-GitHub%20Releases-2dd4ea?style=for-the-badge)](https://github.com/Specttre404/LastXWave/releases/latest)

| Channel | Status | Distribution Model |
| :--- | :--- | :--- |
| **[Uptodown](https://lastxwave.en.uptodown.com/android)** | **Published** | Official Android listing (`com.specttre404.lastxwave`) with security scan receipts & version archive |
| **[Orion Store](https://rookieenough.github.io/Orion-Data/app/?id=lastxwave)** | **Published** | Serverless FOSS Android store pulling signed releases directly from GitHub with local APK verification |
| **[GitHub Releases](https://github.com/Specttre404/LastXWave/releases/latest)** | **Primary** | Direct `4096-bit` RSA signed `arm64-v8a` APK + SHA-256 verification checksums |
<!-- DIST_CHANNELS_README_END -->

<!-- CORE_ARCH_README_START -->
## Core Architecture: Harmonious Prism · Canary Core · AlgoSpeak

- **Harmonious Prism 2027:** Fuses Material 3 Expressive geometry, Refined Liquid Glass optics, Expanded Dark depth, and One UI 9.5 bottom-third thumb reach into exactly two calibrated themes—**`Prism Light`** and **`Prism Dark`**. Polarity flips run through a `380ms` radial **Venom** reveal with frame-0 status/navigation bar sync, `0` tap interception, and `0%` idle GPU burn, while single-pass Trinity Blur stays strictly on detached floating chrome (`0.dp` blur on scrolling lists and lyrics).
- **Canary / Nightly / Dev Core:** Built natively on bleeding-edge primitives instead of legacy compatibility wrappers: lock-free C++20 DSP (`soxr`, `TagLib`, native FLAC/Opus/ALAC 24-bit/96kHz routing), API 33+ AGSL `RuntimeShader` in `RGBA_F16` wide gamut synced to `120Hz–240Hz+` `Choreographer` vsync, 9-OS canary UI primitives, and 100% local SQLite/Room engines (`Signal Ledger`, `Taste Matrix`, `Flow Tuner`, `PrismCardForge`) with zero developer servers and zero tracking.
- **AlgoSpeak:** LastXWave's strict zero-slop interface language treats every badge, sheet, toast, and doc line like hardware telemetry rather than marketing hype. Output pills report verifiable live signal routing (`FLAC · 24-bit · 96kHz · -14.1 LUFS`, honest `BIT-PERFECT` vs. `RESAMPLED (48kHz)` from `AudioTrack`) and local recommendation math (`Affinity + Recency - SkipPenalty`), enforced by automated `SLOP_HITS=0` audits across source code, `docs/index.html`, and `website/index.html`.
<!-- CORE_ARCH_README_END -->

## 3-Era Signal Log (`LastWaveX` → `Ananta Dhvani` → `LastXWave`)

- **01 // `LastWaveX` *(Day-Zero Rig)*:** Dropped out of pure static at mainstream spin apps piling on snoops, ad-slop, and paywall gates while treating local vaults and scrobble logs like dead weight. Original package ID `com.specttre404.lastxwave` still runs under the hood today. Hanging `X` on the tail read like a modded fork or side-loaded reskin rather than a ground-up native client.
- **02 // `Ananta Dhvani` *(अनन्त ध्वनि — The Ethos Lock)*:** Sanskrit (*Ananta* = no ceiling, no walls; *Dhvani* = raw acoustic resonance). Cut the cord from throwaway app-store naming after commercial feeds crushed bops into low-bit background noise wrapped in snoop telemetry. Welded in the permanent rules still running the rig: stashed offline vaults over rented streams, honest bit-perfect signal over fake loudness tricks, zero snoops, zero ad-slop, zero cloud-AI bloat.
- **03 // `LastXWave` *(Post-Hiatus Hard Reset)*:** Born after stepping off the keyboard for a break and returning to find legacy patches cooked — Android 15–18 locked in `16 KB` ELF alignment, Canary/Nightly/Dev toolchains sprinted ahead, and stock `AudioEffect` wrappers hit a hard wall. Kept the *Ananta Dhvani* rules welded in while rebuilding the full stack from bare metal: lock-free C++20 DSP (`Oboe`, `libsoxr`, 16-band PEQ), 9-OS Updated Harmonious Prism optics (`22/20/14/11/9/8/6/5/5 = 100%`), **Antigravity**, and **100% AlgoSpeak** on every screen.

### Why `LastWaveX` Flipped to `LastXWave` *(Straight Receipts)*

1. **Ghosting the modded-fork suffix:** Tail `X` (`LastWaveX`) sat in the same mental bin as "TubeX"/"AppPlus"; sliding `X` dead-center (`LastXWave`) locked a standalone identity while keeping the `com.specttre404.lastxwave` bloodline visible.
2. **Matching the post-break energy:** *Ananta Dhvani* nailed the ethos, while the rebuilt rig came back heavier and louder on systems craft (Canary/Nightly/Dev, 16-band C++20 PEQ, 9-OS refractive glass, 100% AlgoSpeak).
3. **Clean cut after the hiatus:** Tagging a `minSdk 35` / C++20 / R8 Full Mode bare-metal rewrite as **LastXWave** calls out the generational reset upfront instead of burying a fresh engine under an old tag.

---

<!-- DIST_CHANNELS_README_START -->
## Official Distribution Channels

[![Published on Uptodown](https://img.shields.io/badge/Published%20on-Uptodown-00AAD5?style=for-the-badge)](https://lastxwave.en.uptodown.com/android)
[![Published on Orion Store](https://img.shields.io/badge/Published%20on-Orion%20Store-111827?style=for-the-badge)](https://rookieenough.github.io/Orion-Data/app/?id=lastxwave)
[![GitHub Releases](https://img.shields.io/badge/Direct%20APK-GitHub%20Releases-2dd4ea?style=for-the-badge)](https://github.com/Specttre404/LastXWave/releases/latest)

| Channel | Status | Distribution Model |
| :--- | :--- | :--- |
| **[Uptodown](https://lastxwave.en.uptodown.com/android)** | **Published** | Official Android listing (`com.specttre404.lastxwave`) with security scan receipts & version archive |
| **[Orion Store](https://rookieenough.github.io/Orion-Data/app/?id=lastxwave)** | **Published** | Serverless FOSS Android store pulling signed releases directly from GitHub with local APK verification |
| **[GitHub Releases](https://github.com/Specttre404/LastXWave/releases/latest)** | **Primary** | Direct `4096-bit` RSA signed `arm64-v8a` APK + SHA-256 verification checksums |
<!-- DIST_CHANNELS_README_END -->

<!-- CORE_ARCH_README_START -->
## Core Architecture: Harmonious Prism · Canary Core · AlgoSpeak

- **Harmonious Prism 2027:** Fuses Material 3 Expressive geometry, Refined Liquid Glass optics, Expanded Dark depth, and One UI 9.5 bottom-third thumb reach into exactly two calibrated themes—**`Prism Light`** and **`Prism Dark`**. Polarity flips run through a `380ms` radial **Venom** reveal with frame-0 status/navigation bar sync, `0` tap interception, and `0%` idle GPU burn, while single-pass Trinity Blur stays strictly on detached floating chrome (`0.dp` blur on scrolling lists and lyrics).
- **Canary / Nightly / Dev Core:** Built natively on bleeding-edge primitives instead of legacy compatibility wrappers: lock-free C++20 DSP (`soxr`, `TagLib`, native FLAC/Opus/ALAC 24-bit/96kHz routing), API 33+ AGSL `RuntimeShader` in `RGBA_F16` wide gamut synced to `120Hz–240Hz+` `Choreographer` vsync, 9-OS canary UI primitives, and 100% local SQLite/Room engines (`Signal Ledger`, `Taste Matrix`, `Flow Tuner`, `PrismCardForge`) with zero developer servers and zero tracking.
- **AlgoSpeak:** LastXWave's strict zero-slop interface language treats every badge, sheet, toast, and doc line like hardware telemetry rather than marketing hype. Output pills report verifiable live signal routing (`FLAC · 24-bit · 96kHz · -14.1 LUFS`, honest `BIT-PERFECT` vs. `RESAMPLED (48kHz)` from `AudioTrack`) and local recommendation math (`Affinity + Recency - SkipPenalty`), enforced by automated `SLOP_HITS=0` audits across source code, `docs/index.html`, and `website/index.html`.
<!-- CORE_ARCH_README_END -->

## 9-OS Harmonious Prism DNA (`22/20/14/11/9/8/6/5/5 = 100%`)

Re-engineered in `HarmoniousPrismDna.kt` on verified **December 30, 2026 Canary / Nightly / Dev** channels — zero filler percentages, every pillar owns real Compose/Haze/Motion math:

| Weight | OS & Canary / Dev Channel | Official UX / UI Language | Owned Subsystem in LastXWave |
| :---: | :--- | :--- | :--- |
| **`22%`** | **Android 18 Beta 2** (`API 38`) & **Canary `2612`** (`ZP11.261120.006`) | *Material 3 Expressive* | Structural/motion spine, `Spatial` vs. `Effects` springs, 35-shape morph, Nav 3 Shared-Axis, `Google Sans Flex`, API 38 output switcher & value-lock safety |
| **`20%`** | **iOS 27.4 Dev Beta 1 v2** (`24D5036l`) & **macOS Golden Gate 27.4 Beta** | *Liquid Glass* | Primary optical refraction core, `concentricCornerDp(...)` nesting, uniform contrast refraction, Clear-to-Tinted appearance slider & `1px` specular rims |
| **`14%`** | **OriginOS 7** (`Dec 2026 Wave`) | *Dynamic Translucent Material & Fluid Motion* | 3 calibrated translucent tiers (*Crystal Realistic / Prism Natural / Velvet Soft*), water-droplet merge, Light in Motion & GPU fling-freeze offload |
| **`11%`** | **One UI 9.5 Beta 3 + Hotfix** | *One UI 9 / 9.5* | Bottom-weighted ergonomics, floating tab bars, glass button outlines, 4-step opacity discipline, dark scrims & album-tinted `WavySeekBar` |
| **`9%`** | **ColorOS 17** (`Dec 29 Unified OPPO / OnePlus / realme`) | *Living Flow Design* | *Luminous Rendering* & *Laminar Flow* interruptible velocity, elastic press scale (`0.965f`) & continuous mini-to-full morph |
| **`8%`** | **Nothing OS 5.0** (`Beta Hub V2.0` + `Dec 16 5.0`) | *Lucent* + *Geist* / *Gooey* / *Micrographics* | Anti-slop counterweight (`0.75dp` hairlines, tabular monospace telemetry, micrographic Stage meters, `#000000` Stealth OLED) |
| **`6%`** | **HyperOS 4** (`Pilot/Beta 4.0.1.0.XPAINXM`) | *Effortless Aesthetics* (*Soft Light Glass*) | Breathing ambient color sensing, tap-to-glow / drag-to-flow light trails, content-adaptive transparency & variable clock typography |
| **`5%`** | **MagicOS 11** (`Open Beta Wave 3 + Global`, `12` dev) | *Liquid Glass Interface* & *Evolved Magic Capsule* | *Luminous & Hummingbird* adaptive codec/link capsule pill & crisp detached context sheets |
| **`5%`** | **HarmonyOS 7** (`7.0.0` / `Dev Beta API 26`) | *Harmony Design* | ArkGraphics 2D/3D spatial light bloom & pointer-origin caustic ripples on sliders, faders & transport controls |

---

<!-- DIST_CHANNELS_README_START -->
## Official Distribution Channels

[![Published on Uptodown](https://img.shields.io/badge/Published%20on-Uptodown-00AAD5?style=for-the-badge)](https://lastxwave.en.uptodown.com/android)
[![Published on Orion Store](https://img.shields.io/badge/Published%20on-Orion%20Store-111827?style=for-the-badge)](https://rookieenough.github.io/Orion-Data/app/?id=lastxwave)
[![GitHub Releases](https://img.shields.io/badge/Direct%20APK-GitHub%20Releases-2dd4ea?style=for-the-badge)](https://github.com/Specttre404/LastXWave/releases/latest)

| Channel | Status | Distribution Model |
| :--- | :--- | :--- |
| **[Uptodown](https://lastxwave.en.uptodown.com/android)** | **Published** | Official Android listing (`com.specttre404.lastxwave`) with security scan receipts & version archive |
| **[Orion Store](https://rookieenough.github.io/Orion-Data/app/?id=lastxwave)** | **Published** | Serverless FOSS Android store pulling signed releases directly from GitHub with local APK verification |
| **[GitHub Releases](https://github.com/Specttre404/LastXWave/releases/latest)** | **Primary** | Direct `4096-bit` RSA signed `arm64-v8a` APK + SHA-256 verification checksums |
<!-- DIST_CHANNELS_README_END -->

<!-- CORE_ARCH_README_START -->
## Core Architecture: Harmonious Prism · Canary Core · AlgoSpeak

- **Harmonious Prism 2027:** Fuses Material 3 Expressive geometry, Refined Liquid Glass optics, Expanded Dark depth, and One UI 9.5 bottom-third thumb reach into exactly two calibrated themes—**`Prism Light`** and **`Prism Dark`**. Polarity flips run through a `380ms` radial **Venom** reveal with frame-0 status/navigation bar sync, `0` tap interception, and `0%` idle GPU burn, while single-pass Trinity Blur stays strictly on detached floating chrome (`0.dp` blur on scrolling lists and lyrics).
- **Canary / Nightly / Dev Core:** Built natively on bleeding-edge primitives instead of legacy compatibility wrappers: lock-free C++20 DSP (`soxr`, `TagLib`, native FLAC/Opus/ALAC 24-bit/96kHz routing), API 33+ AGSL `RuntimeShader` in `RGBA_F16` wide gamut synced to `120Hz–240Hz+` `Choreographer` vsync, 9-OS canary UI primitives, and 100% local SQLite/Room engines (`Signal Ledger`, `Taste Matrix`, `Flow Tuner`, `PrismCardForge`) with zero developer servers and zero tracking.
- **AlgoSpeak:** LastXWave's strict zero-slop interface language treats every badge, sheet, toast, and doc line like hardware telemetry rather than marketing hype. Output pills report verifiable live signal routing (`FLAC · 24-bit · 96kHz · -14.1 LUFS`, honest `BIT-PERFECT` vs. `RESAMPLED (48kHz)` from `AudioTrack`) and local recommendation math (`Affinity + Recency - SkipPenalty`), enforced by automated `SLOP_HITS=0` audits across source code, `docs/index.html`, and `website/index.html`.
<!-- CORE_ARCH_README_END -->

## `v2.8` Highlights, Tweaks, Options & Settings Flex

- **Optics & Ergonomics Controls:** Clarity, Accent Chroma Intensity, Glass Tint Balance, 4 Translucent Tiers (*Realistic / Natural / Soft / Solid*), calibrated Specular Reflections, 18 custom `ic_prism_*` icons across all 5 playback surfaces, 1-to-1 matched 4-Icon Acoustic Drip, clean 180ms surface cross-fade, Font Switcher, **UI Density Scale (`0.86×–1.16×`)**, Obsidian `#000000` OLED.
- **C++20 Pro-Audio DSP Tweaks:** 16-Band Parametric EQ + AutoEQ `.txt`, `libsoxr` WAV IR FFT Convolution + Pre-Delay wheel picker, **2 AM Night Rig**, **Tube Warmth + Sub-Bass Harmonics**, **Vinyl Varispeed Lock**, Balance / Mono / L-R Swap / Phase Invert, Honest Bit-Perfect Signal-Path Inspector, Crossfade Curves + Album Gapless Guard, Micro-Fade, Per-Track Start/End Trim.
- **Lyrics, Drop Cards, Offline Vault & System Tweaks:** All 6 fixed Lyrics motion modes, LRCLIB Top-5 Swapper, Dual-LRC, Exclusive Personalized Track Drop Card Studio, Lyric Card Studio (`9:16`/`1:1`/`4:5`), OLED Stage Visualizer + burn-in pixel shift, Smart Dynamic Rule Crates, `.cue` FLAC parser, `TagLib 2.3.2` + Keyless Hi-Res Cover Art, `.m3u8`/`.xspf`/`.csv` export, Hygiene Cleaner, Download Queue (`1..4` concurrency + Wi-Fi/Cellular quality split + `< 15%` battery pause), 1-Tap Output Switcher, 3 QS Tiles, 4 Dynamic Shortcuts, Media-Button Remapper, Mix Bookmarks, Infinite Radio + Reboot Queue Persistence, Foldable Two-Pane Split, Offline Pulse Recap Heatmap, **AES-256-GCM `.lxw` Vault**, Android 15 `BiometricPrompt`, **Sovereign Offline Kill-Switch**, Pure-OkHttp DoH + HTTP/SOCKS5 Proxy, 6-Cat SponsorBlock, Ghosted Snoops & Slop Quarantine.

---

<!-- DIST_CHANNELS_README_START -->
## Official Distribution Channels

[![Published on Uptodown](https://img.shields.io/badge/Published%20on-Uptodown-00AAD5?style=for-the-badge)](https://lastxwave.en.uptodown.com/android)
[![Published on Orion Store](https://img.shields.io/badge/Published%20on-Orion%20Store-111827?style=for-the-badge)](https://rookieenough.github.io/Orion-Data/app/?id=lastxwave)
[![GitHub Releases](https://img.shields.io/badge/Direct%20APK-GitHub%20Releases-2dd4ea?style=for-the-badge)](https://github.com/Specttre404/LastXWave/releases/latest)

| Channel | Status | Distribution Model |
| :--- | :--- | :--- |
| **[Uptodown](https://lastxwave.en.uptodown.com/android)** | **Published** | Official Android listing (`com.specttre404.lastxwave`) with security scan receipts & version archive |
| **[Orion Store](https://rookieenough.github.io/Orion-Data/app/?id=lastxwave)** | **Published** | Serverless FOSS Android store pulling signed releases directly from GitHub with local APK verification |
| **[GitHub Releases](https://github.com/Specttre404/LastXWave/releases/latest)** | **Primary** | Direct `4096-bit` RSA signed `arm64-v8a` APK + SHA-256 verification checksums |
<!-- DIST_CHANNELS_README_END -->

<!-- CORE_ARCH_README_START -->
## Core Architecture: Harmonious Prism · Canary Core · AlgoSpeak

- **Harmonious Prism 2027:** Fuses Material 3 Expressive geometry, Refined Liquid Glass optics, Expanded Dark depth, and One UI 9.5 bottom-third thumb reach into exactly two calibrated themes—**`Prism Light`** and **`Prism Dark`**. Polarity flips run through a `380ms` radial **Venom** reveal with frame-0 status/navigation bar sync, `0` tap interception, and `0%` idle GPU burn, while single-pass Trinity Blur stays strictly on detached floating chrome (`0.dp` blur on scrolling lists and lyrics).
- **Canary / Nightly / Dev Core:** Built natively on bleeding-edge primitives instead of legacy compatibility wrappers: lock-free C++20 DSP (`soxr`, `TagLib`, native FLAC/Opus/ALAC 24-bit/96kHz routing), API 33+ AGSL `RuntimeShader` in `RGBA_F16` wide gamut synced to `120Hz–240Hz+` `Choreographer` vsync, 9-OS canary UI primitives, and 100% local SQLite/Room engines (`Signal Ledger`, `Taste Matrix`, `Flow Tuner`, `PrismCardForge`) with zero developer servers and zero tracking.
- **AlgoSpeak:** LastXWave's strict zero-slop interface language treats every badge, sheet, toast, and doc line like hardware telemetry rather than marketing hype. Output pills report verifiable live signal routing (`FLAC · 24-bit · 96kHz · -14.1 LUFS`, honest `BIT-PERFECT` vs. `RESAMPLED (48kHz)` from `AudioTrack`) and local recommendation math (`Affinity + Recency - SkipPenalty`), enforced by automated `SLOP_HITS=0` audits across source code, `docs/index.html`, and `website/index.html`.
<!-- CORE_ARCH_README_END -->

## Generational Delta: `v2.8` vs. Previous `v2.0` vs. Legacy `v1.7.0`

| Layer | Legacy `v1.7.0` | Previous `v2.0` | Current `v2.8` (**Antigravity**) |
| :--- | :--- | :--- | :--- |
| **Platform, ABI & 16 KB ELF** | `API 26–29`, multi-ABI bloat, legacy `4 KB` pages | `minSdk 29`, `arm64-v8a` transition, early V2/V3 signing | **`minSdk = 35`** (Android 15–18 & Canary), pure **`arm64-v8a`**, **`16 KB` (`0x4000`) ELF**, `~21.3 MB` Single-DEX R8 Full Mode (`0` R8 warnings) |
| **Canary / Nightly / Dev Toolchain** | Older stable LTS stack & legacy Retrofit/Glance | AGP `9.7.0-alpha01`, Gradle `9.10-M3`, Ktor `3.6.3`, Room `3.1-rc01` | Gradle **`9.10.0-20261225021112+0000`**, AGP **`9.7.0-alpha03`**, Kotlin **`2.5.20-Beta1`**, KSP **`2.3.16`**, M3 **`1.6.0-alpha03`**, Media3 **`1.12.0-rc02`**, Room 3 **`3.1.0-rc01`**, Coroutines **`1.12.0-rc01`**, Okio **`3.19.0`**, MediaRouter **`1.9.1`**, Haze **`2.3.0`** |
| **C++20 Pro-Audio DSP** | Stock ExoPlayer + legacy Android `AudioEffect` | 15-band EQ, basic spatial/pitch & early Oboe link | Lock-free **Oboe `1.11.2`**, **16-Band PEQ + AutoEQ `.txt`**, `libsoxr` FFT Convolver + Pre-Delay, **2 AM Night Rig**, **Tube Warmth + Sub-Bass Harmonics**, **Vinyl Varispeed Lock**, Balance/Mono/Swap/Phase, Honest Signal-Path Inspector, Crossfade Curves, Micro-Fade & Per-Track Trim |
| **9-OS Prism, Icons & Density** | Flat Material + stock 2014 triangle icons | Early Harmonic Glass & single density toggle | **Unified Harmonious Prism 2027 (`45/30/25` Trio)**, 4 Translucent Tiers, calibrated Specular Reflections, **18 `ic_prism_*` icons on 5 surfaces**, 1-to-1 non-X Acoustic 4-Icon Drip, clean 180ms cross-fade, **UI Density Scale (`0.86×–1.16×`)** & Font Switcher |
| **Lyrics, Drop Cards & Stage** | Static synced text & raw link share | 4 lyrics styles & basic card view | **All 6 repaired Lyrics motion modes**, LRCLIB Top-5 Swapper, Dual-LRC, software `ARGB_8888` Lyric Card (`9:16`/`1:1`/`4:5`), **Exclusive Drop Card Studio** & OLED Stage Visualizer (`45s` burn-in shift) |
| **Offline Vault & Crates** | Basic folder listing & manual cache | Downloads tab + initial `TagLib 2.0.2` bridge | **Smart Dynamic Rule Crates**, **`.cue` FLAC parser**, **`TagLib 2.3.2` + Keyless Hi-Res Cover Art**, `.m3u8`/`.xspf`/`.csv` SAF export, Hygiene Cleaner, Download Queue (`1..4` slots, Wi-Fi/Cellular split, `< 15%` battery pause) & Offline Pulse Recap Heatmap |
| **System Tiles & Foldable UX** | Single notification & phone-only UI | Basic MediaSession + initial glance/shortcut hooks | 1-Tap Output Switcher, **3 QS Tiles**, **4 Dynamic Shortcuts**, Media-Button Remapper, Mix Bookmarks, Infinite Radio + Reboot Queue Persistence, **Foldable Two-Pane Split (`>= 720dp`)** & Nav Rail |
| **Sovereign Privacy & `.lxw`** | Plaintext prefs & unencrypted JSON exports | Tink vault bootstrap & basic ad host blocklist | Android 15 **`BiometricPrompt`**, Tink AEAD + **AES-256-GCM `.lxw` Vault**, **Sovereign Offline Kill-Switch**, Pure-OkHttp DoH + HTTP/SOCKS5 Proxy, 6-Cat SponsorBlock, **Ghosted Snoops** & **Slop Quarantine** |
| **Voice, Branding & Lineage** | Plain corporate strings | Transitional LastWave branding | **100% AlgoSpeak-Only** (zero English fallback), strict **Antigravity** (`0` legacy branding / slop clichés) & **3-Era Signal Log** (`LastWaveX → Ananta Dhvani → LastXWave`) |
| **Unit & Binary Guardrails** | Manual spot checks | `~160` baseline unit checks | **`376 / 376`** executable JUnit / Robolectric / Guardrail tests (`0` skipped), `SafeColorSpaceGradients` & AlgoSpeak lint, **`0` C++ warnings**, **`0` R8 warnings**, **`PRESSKIT_BLOAT_LEAKS=0`** |

---

<!-- DIST_CHANNELS_README_START -->
## Official Distribution Channels

[![Published on Uptodown](https://img.shields.io/badge/Published%20on-Uptodown-00AAD5?style=for-the-badge)](https://lastxwave.en.uptodown.com/android)
[![Published on Orion Store](https://img.shields.io/badge/Published%20on-Orion%20Store-111827?style=for-the-badge)](https://rookieenough.github.io/Orion-Data/app/?id=lastxwave)
[![GitHub Releases](https://img.shields.io/badge/Direct%20APK-GitHub%20Releases-2dd4ea?style=for-the-badge)](https://github.com/Specttre404/LastXWave/releases/latest)

| Channel | Status | Distribution Model |
| :--- | :--- | :--- |
| **[Uptodown](https://lastxwave.en.uptodown.com/android)** | **Published** | Official Android listing (`com.specttre404.lastxwave`) with security scan receipts & version archive |
| **[Orion Store](https://rookieenough.github.io/Orion-Data/app/?id=lastxwave)** | **Published** | Serverless FOSS Android store pulling signed releases directly from GitHub with local APK verification |
| **[GitHub Releases](https://github.com/Specttre404/LastXWave/releases/latest)** | **Primary** | Direct `4096-bit` RSA signed `arm64-v8a` APK + SHA-256 verification checksums |
<!-- DIST_CHANNELS_README_END -->

<!-- CORE_ARCH_README_START -->
## Core Architecture: Harmonious Prism · Canary Core · AlgoSpeak

- **Harmonious Prism 2027:** Fuses Material 3 Expressive geometry, Refined Liquid Glass optics, Expanded Dark depth, and One UI 9.5 bottom-third thumb reach into exactly two calibrated themes—**`Prism Light`** and **`Prism Dark`**. Polarity flips run through a `380ms` radial **Venom** reveal with frame-0 status/navigation bar sync, `0` tap interception, and `0%` idle GPU burn, while single-pass Trinity Blur stays strictly on detached floating chrome (`0.dp` blur on scrolling lists and lyrics).
- **Canary / Nightly / Dev Core:** Built natively on bleeding-edge primitives instead of legacy compatibility wrappers: lock-free C++20 DSP (`soxr`, `TagLib`, native FLAC/Opus/ALAC 24-bit/96kHz routing), API 33+ AGSL `RuntimeShader` in `RGBA_F16` wide gamut synced to `120Hz–240Hz+` `Choreographer` vsync, 9-OS canary UI primitives, and 100% local SQLite/Room engines (`Signal Ledger`, `Taste Matrix`, `Flow Tuner`, `PrismCardForge`) with zero developer servers and zero tracking.
- **AlgoSpeak:** LastXWave's strict zero-slop interface language treats every badge, sheet, toast, and doc line like hardware telemetry rather than marketing hype. Output pills report verifiable live signal routing (`FLAC · 24-bit · 96kHz · -14.1 LUFS`, honest `BIT-PERFECT` vs. `RESAMPLED (48kHz)` from `AudioTrack`) and local recommendation math (`Affinity + Recency - SkipPenalty`), enforced by automated `SLOP_HITS=0` audits across source code, `docs/index.html`, and `website/index.html`.
<!-- CORE_ARCH_README_END -->

## Canary / Nightly / Dev Stack Receipts

Verified directly against `gradle/wrapper/gradle-wrapper.properties`, `gradle/libs.versions.toml`, `app/build.gradle.kts`, and `app/src/main/cpp/CMakeLists.txt`:

| Layer | Component | Exact Version | Channel |
| :--- | :--- | :--- | :--- |
| **Build Engine** | Gradle Wrapper | `9.10.0-20261225021112+0000` | Release Nightly (`HTTP 200`) |
| **Build Plugin** | AGP | `9.7.0-alpha03` | Alpha / Canary |
| **Language** | Kotlin / KSP | `2.5.20-Beta1` / `2.3.16` | Beta / Dev (`JVM 21`) |
| **Platform SDK** | `compileSdk` / `targetSdk` / `minSdk` | `37.2` / `37` / `35` | Android 15–18 & Canary |
| **UI & Design** | Compose BOM / M3 Expressive / Core | `2026.12.01` / `1.6.0-alpha03` / `1.14.0-alpha03` | Canary / Alpha |
| **Navigation & Glass** | Navigation 3 / Haze (`haze-glass`) | `1.3.0-alpha07` / `2.3.0` | Alpha / Current |
| **Playback & Routing** | Media3 / MediaRouter | `1.12.0-rc02` / `1.9.1` | RC / Current |
| **DB & Concurrency** | Room 3 / SQLite / Coroutines | `3.1.0-rc01` / `2.8.0-rc01` / `1.12.0-rc01` | RC |
| **Network & Crypto** | OkHttp / Okio / Ktor / Coil 3 / Tink | `5.5.1` / `3.19.0` / `3.6.3` / `3.7.0` / `1.24.0` | Current |
| **Native C++20** | NDK / CMake / Oboe / `libFLAC` / `TagLib` / `libsoxr` | `31.0.16996043` / `4.1.2` / `1.11.2` / `1.5.0` / `2.3.2` / `0.1.3` | SHA-256 Pinned |

---

<!-- DIST_CHANNELS_README_START -->
## Official Distribution Channels

[![Published on Uptodown](https://img.shields.io/badge/Published%20on-Uptodown-00AAD5?style=for-the-badge)](https://lastxwave.en.uptodown.com/android)
[![Published on Orion Store](https://img.shields.io/badge/Published%20on-Orion%20Store-111827?style=for-the-badge)](https://rookieenough.github.io/Orion-Data/app/?id=lastxwave)
[![GitHub Releases](https://img.shields.io/badge/Direct%20APK-GitHub%20Releases-2dd4ea?style=for-the-badge)](https://github.com/Specttre404/LastXWave/releases/latest)

| Channel | Status | Distribution Model |
| :--- | :--- | :--- |
| **[Uptodown](https://lastxwave.en.uptodown.com/android)** | **Published** | Official Android listing (`com.specttre404.lastxwave`) with security scan receipts & version archive |
| **[Orion Store](https://rookieenough.github.io/Orion-Data/app/?id=lastxwave)** | **Published** | Serverless FOSS Android store pulling signed releases directly from GitHub with local APK verification |
| **[GitHub Releases](https://github.com/Specttre404/LastXWave/releases/latest)** | **Primary** | Direct `4096-bit` RSA signed `arm64-v8a` APK + SHA-256 verification checksums |
<!-- DIST_CHANNELS_README_END -->

<!-- CORE_ARCH_README_START -->
## Core Architecture: Harmonious Prism · Canary Core · AlgoSpeak

- **Harmonious Prism 2027:** Fuses Material 3 Expressive geometry, Refined Liquid Glass optics, Expanded Dark depth, and One UI 9.5 bottom-third thumb reach into exactly two calibrated themes—**`Prism Light`** and **`Prism Dark`**. Polarity flips run through a `380ms` radial **Venom** reveal with frame-0 status/navigation bar sync, `0` tap interception, and `0%` idle GPU burn, while single-pass Trinity Blur stays strictly on detached floating chrome (`0.dp` blur on scrolling lists and lyrics).
- **Canary / Nightly / Dev Core:** Built natively on bleeding-edge primitives instead of legacy compatibility wrappers: lock-free C++20 DSP (`soxr`, `TagLib`, native FLAC/Opus/ALAC 24-bit/96kHz routing), API 33+ AGSL `RuntimeShader` in `RGBA_F16` wide gamut synced to `120Hz–240Hz+` `Choreographer` vsync, 9-OS canary UI primitives, and 100% local SQLite/Room engines (`Signal Ledger`, `Taste Matrix`, `Flow Tuner`, `PrismCardForge`) with zero developer servers and zero tracking.
- **AlgoSpeak:** LastXWave's strict zero-slop interface language treats every badge, sheet, toast, and doc line like hardware telemetry rather than marketing hype. Output pills report verifiable live signal routing (`FLAC · 24-bit · 96kHz · -14.1 LUFS`, honest `BIT-PERFECT` vs. `RESAMPLED (48kHz)` from `AudioTrack`) and local recommendation math (`Affinity + Recency - SkipPenalty`), enforced by automated `SLOP_HITS=0` audits across source code, `docs/index.html`, and `website/index.html`.
<!-- CORE_ARCH_README_END -->

## Core Suites & Sound Features

- **Acoustic & DJ Rig:** **Song DNA**, **Prahar** mood routing, **Camelot** harmonic wheel tags, **Pioneer Rekordbox XML** export, **Live Remix**, **Smart Crate**, **Lossless Ringtone Studio** (`libFLAC 1.5.0` + 320 kbps AAC `.m4a`), **ListenBrainz** Audio Twins (free, zero API key).
- **Anti-AI Protection & Power Tweaks:** 6-category SponsorBlock + live fluff saved, Ghosted Snoops ring log, Slop Quarantine with 1-tap un-ghost, Request a Feature straight to GitHub.

---

<!-- DIST_CHANNELS_README_START -->
## Official Distribution Channels

[![Published on Uptodown](https://img.shields.io/badge/Published%20on-Uptodown-00AAD5?style=for-the-badge)](https://lastxwave.en.uptodown.com/android)
[![Published on Orion Store](https://img.shields.io/badge/Published%20on-Orion%20Store-111827?style=for-the-badge)](https://rookieenough.github.io/Orion-Data/app/?id=lastxwave)
[![GitHub Releases](https://img.shields.io/badge/Direct%20APK-GitHub%20Releases-2dd4ea?style=for-the-badge)](https://github.com/Specttre404/LastXWave/releases/latest)

| Channel | Status | Distribution Model |
| :--- | :--- | :--- |
| **[Uptodown](https://lastxwave.en.uptodown.com/android)** | **Published** | Official Android listing (`com.specttre404.lastxwave`) with security scan receipts & version archive |
| **[Orion Store](https://rookieenough.github.io/Orion-Data/app/?id=lastxwave)** | **Published** | Serverless FOSS Android store pulling signed releases directly from GitHub with local APK verification |
| **[GitHub Releases](https://github.com/Specttre404/LastXWave/releases/latest)** | **Primary** | Direct `4096-bit` RSA signed `arm64-v8a` APK + SHA-256 verification checksums |
<!-- DIST_CHANNELS_README_END -->

<!-- CORE_ARCH_README_START -->
## Core Architecture: Harmonious Prism · Canary Core · AlgoSpeak

- **Harmonious Prism 2027:** Fuses Material 3 Expressive geometry, Refined Liquid Glass optics, Expanded Dark depth, and One UI 9.5 bottom-third thumb reach into exactly two calibrated themes—**`Prism Light`** and **`Prism Dark`**. Polarity flips run through a `380ms` radial **Venom** reveal with frame-0 status/navigation bar sync, `0` tap interception, and `0%` idle GPU burn, while single-pass Trinity Blur stays strictly on detached floating chrome (`0.dp` blur on scrolling lists and lyrics).
- **Canary / Nightly / Dev Core:** Built natively on bleeding-edge primitives instead of legacy compatibility wrappers: lock-free C++20 DSP (`soxr`, `TagLib`, native FLAC/Opus/ALAC 24-bit/96kHz routing), API 33+ AGSL `RuntimeShader` in `RGBA_F16` wide gamut synced to `120Hz–240Hz+` `Choreographer` vsync, 9-OS canary UI primitives, and 100% local SQLite/Room engines (`Signal Ledger`, `Taste Matrix`, `Flow Tuner`, `PrismCardForge`) with zero developer servers and zero tracking.
- **AlgoSpeak:** LastXWave's strict zero-slop interface language treats every badge, sheet, toast, and doc line like hardware telemetry rather than marketing hype. Output pills report verifiable live signal routing (`FLAC · 24-bit · 96kHz · -14.1 LUFS`, honest `BIT-PERFECT` vs. `RESAMPLED (48kHz)` from `AudioTrack`) and local recommendation math (`Affinity + Recency - SkipPenalty`), enforced by automated `SLOP_HITS=0` audits across source code, `docs/index.html`, and `website/index.html`.
<!-- CORE_ARCH_README_END -->

## 📲 How to Install

Exact release asset produced by [`.github/workflows/release.yml`](.github/workflows/release.yml): **`LastWave-v2.8-universal.apk`**.

1. **Device Check:** Android **15, 16, 17, 18, or Canary** (`minSdk = 35`), 64-bit **`arm64-v8a`** device, `~25 MB` free storage.
2. **Download Official APK:** Grab **`LastWave-v2.8-universal.apk`** from [**GitHub Releases**](https://github.com/Specttre404/LastXWave/releases/latest).
3. **Optional Cryptographic Verify:** Confirm the `SHA-256` hash AND signing certificate before installing (release CI enforces `-PrequireReleaseSigning=true` and hard-rejects `CN=Android Debug`!).
   ```powershell
   # Windows PowerShell
   Get-FileHash .\LastWave-v2.8-universal.apk -Algorithm SHA256
   ```
   ```bash
   # Linux
   sha256sum LastWave-v2.8-universal.apk

   # macOS
   shasum -a 256 LastWave-v2.8-universal.apk

   # APK Signature v2/v3 verification
   apksigner verify --verbose --print-certs LastWave-v2.8-universal.apk
   ```
4. **Sideload on Android 15–18:** Open `Settings → Apps → Special app access → Install unknown apps` for your browser or file manager, allow it, tap the APK via Android's **Package installer**, and confirm (if Play Protect prompts on non-Play FOSS builds, tap *More details → Install anyway*).
5. **Android 15+ Restricted Settings (Local Scrobbler):** If the Notification Listener toggle is greyed out after sideloading, open `Settings → Apps → LastXWave → ⋮ (top-right) → Allow restricted settings`, verify with biometrics/PIN, then toggle the Scrobbler on.
6. **Upgrade Rules (Read Carefully):**
   - **Official GitHub Release → Newer Official Release:** Installs directly in-place with zero data loss (same production keystore).
   - **Local Debug-Signed (`CN=Android Debug`) ↔ Official GitHub Release:** Different signatures require uninstalling first — export an encrypted **`.lxw` backup vault** beforehand to keep all crates, presets, and stats!
   - **Legacy `v2.4` or Earlier:** If a pinned home-screen icon shows *"App isn't installed"* after upgrading to the 4-icon `<activity-alias>` launcher architecture, remove the old shortcut and launch **LastXWave** from the app drawer.

---

<!-- DIST_CHANNELS_README_START -->
## Official Distribution Channels

[![Published on Uptodown](https://img.shields.io/badge/Published%20on-Uptodown-00AAD5?style=for-the-badge)](https://lastxwave.en.uptodown.com/android)
[![Published on Orion Store](https://img.shields.io/badge/Published%20on-Orion%20Store-111827?style=for-the-badge)](https://rookieenough.github.io/Orion-Data/app/?id=lastxwave)
[![GitHub Releases](https://img.shields.io/badge/Direct%20APK-GitHub%20Releases-2dd4ea?style=for-the-badge)](https://github.com/Specttre404/LastXWave/releases/latest)

| Channel | Status | Distribution Model |
| :--- | :--- | :--- |
| **[Uptodown](https://lastxwave.en.uptodown.com/android)** | **Published** | Official Android listing (`com.specttre404.lastxwave`) with security scan receipts & version archive |
| **[Orion Store](https://rookieenough.github.io/Orion-Data/app/?id=lastxwave)** | **Published** | Serverless FOSS Android store pulling signed releases directly from GitHub with local APK verification |
| **[GitHub Releases](https://github.com/Specttre404/LastXWave/releases/latest)** | **Primary** | Direct `4096-bit` RSA signed `arm64-v8a` APK + SHA-256 verification checksums |
<!-- DIST_CHANNELS_README_END -->

<!-- CORE_ARCH_README_START -->
## Core Architecture: Harmonious Prism · Canary Core · AlgoSpeak

- **Harmonious Prism 2027:** Fuses Material 3 Expressive geometry, Refined Liquid Glass optics, Expanded Dark depth, and One UI 9.5 bottom-third thumb reach into exactly two calibrated themes—**`Prism Light`** and **`Prism Dark`**. Polarity flips run through a `380ms` radial **Venom** reveal with frame-0 status/navigation bar sync, `0` tap interception, and `0%` idle GPU burn, while single-pass Trinity Blur stays strictly on detached floating chrome (`0.dp` blur on scrolling lists and lyrics).
- **Canary / Nightly / Dev Core:** Built natively on bleeding-edge primitives instead of legacy compatibility wrappers: lock-free C++20 DSP (`soxr`, `TagLib`, native FLAC/Opus/ALAC 24-bit/96kHz routing), API 33+ AGSL `RuntimeShader` in `RGBA_F16` wide gamut synced to `120Hz–240Hz+` `Choreographer` vsync, 9-OS canary UI primitives, and 100% local SQLite/Room engines (`Signal Ledger`, `Taste Matrix`, `Flow Tuner`, `PrismCardForge`) with zero developer servers and zero tracking.
- **AlgoSpeak:** LastXWave's strict zero-slop interface language treats every badge, sheet, toast, and doc line like hardware telemetry rather than marketing hype. Output pills report verifiable live signal routing (`FLAC · 24-bit · 96kHz · -14.1 LUFS`, honest `BIT-PERFECT` vs. `RESAMPLED (48kHz)` from `AudioTrack`) and local recommendation math (`Affinity + Recency - SkipPenalty`), enforced by automated `SLOP_HITS=0` audits across source code, `docs/index.html`, and `website/index.html`.
<!-- CORE_ARCH_README_END -->

## Curated Android Daily Drivers (Recommended by Ishan)

| App | Lane | Link & Take |
| :--- | :--- | :--- |
| **1DM+** | Downloader | [Google Play](https://play.google.com/store/apps/details?id=idm.internet.download.manager.plus&pcampaignid=web_share) — Multi-threaded downloader & torrent rig that finishes first. |
| **Brave Nightly** | Browser | [Google Play](https://play.google.com/store/apps/details?id=com.brave.browser_nightly&pcampaignid=web_share) — Nightly-track privacy browser for people who refuse stale stable builds. |
| **BetaScout** | Utilities | [GitHub](https://github.com/jrs8205/BetaScout) — Open-source Play beta channel scout. |
| **Expressive Clock** | Productivity | [GitHub](https://github.com/samuelbeckman/expressive-clock) — M3 Expressive clock, alarms & timers without bloat. |
| **Morphe Patches** | Modding | [GitHub](https://github.com/MorpheApp/morphe-patches) — Open-source Android patching suite. |
| **MeeTube** | Media | [GitHub](https://github.com/yashoncode/meetube) — Ad-free YouTube & Music client with clean glass-drip UX. |
| **mpvRx** | Video | [GitHub](https://github.com/Riteshp2001/mpvRx) — Open-source `libmpv` video player with zero junk codecs. |
| **RecorderX** | Capture | [GitHub](https://github.com/snap24/RecorderX) — Zero-snoop Liquid-Glass screen recorder. |
| **SD Maid 2/SE** | Hygiene | [GitHub](https://github.com/d4rken-org/sdmaid-se) — Surgical Android storage cleaner. |
| **TidyLink** | Productivity | [GitHub](https://github.com/punitsnaik/TidyLink) — Local-first personal link vault. |
| **XFiles** | Files | [GitHub](https://github.com/Local1stDotApp/XFiles) — Offline dual-pane M3 Expressive file manager. |
| **URLCheck** | Privacy | [GitHub](https://github.com/TrianguloY/URLCheck) — Link inspector, ClearURLs sanitizer & redirect guard. |

### More by Ishan

- [**OmniForge (`omniforge-8bf.pages.dev`)**](https://omniforge-8bf.pages.dev/) — Free, touch-grass offline browser utility workstation with 30 studios and 250+ zero-login tools.

---

<!-- DIST_CHANNELS_README_START -->
## Official Distribution Channels

[![Published on Uptodown](https://img.shields.io/badge/Published%20on-Uptodown-00AAD5?style=for-the-badge)](https://lastxwave.en.uptodown.com/android)
[![Published on Orion Store](https://img.shields.io/badge/Published%20on-Orion%20Store-111827?style=for-the-badge)](https://rookieenough.github.io/Orion-Data/app/?id=lastxwave)
[![GitHub Releases](https://img.shields.io/badge/Direct%20APK-GitHub%20Releases-2dd4ea?style=for-the-badge)](https://github.com/Specttre404/LastXWave/releases/latest)

| Channel | Status | Distribution Model |
| :--- | :--- | :--- |
| **[Uptodown](https://lastxwave.en.uptodown.com/android)** | **Published** | Official Android listing (`com.specttre404.lastxwave`) with security scan receipts & version archive |
| **[Orion Store](https://rookieenough.github.io/Orion-Data/app/?id=lastxwave)** | **Published** | Serverless FOSS Android store pulling signed releases directly from GitHub with local APK verification |
| **[GitHub Releases](https://github.com/Specttre404/LastXWave/releases/latest)** | **Primary** | Direct `4096-bit` RSA signed `arm64-v8a` APK + SHA-256 verification checksums |
<!-- DIST_CHANNELS_README_END -->

<!-- CORE_ARCH_README_START -->
## Core Architecture: Harmonious Prism · Canary Core · AlgoSpeak

- **Harmonious Prism 2027:** Fuses Material 3 Expressive geometry, Refined Liquid Glass optics, Expanded Dark depth, and One UI 9.5 bottom-third thumb reach into exactly two calibrated themes—**`Prism Light`** and **`Prism Dark`**. Polarity flips run through a `380ms` radial **Venom** reveal with frame-0 status/navigation bar sync, `0` tap interception, and `0%` idle GPU burn, while single-pass Trinity Blur stays strictly on detached floating chrome (`0.dp` blur on scrolling lists and lyrics).
- **Canary / Nightly / Dev Core:** Built natively on bleeding-edge primitives instead of legacy compatibility wrappers: lock-free C++20 DSP (`soxr`, `TagLib`, native FLAC/Opus/ALAC 24-bit/96kHz routing), API 33+ AGSL `RuntimeShader` in `RGBA_F16` wide gamut synced to `120Hz–240Hz+` `Choreographer` vsync, 9-OS canary UI primitives, and 100% local SQLite/Room engines (`Signal Ledger`, `Taste Matrix`, `Flow Tuner`, `PrismCardForge`) with zero developer servers and zero tracking.
- **AlgoSpeak:** LastXWave's strict zero-slop interface language treats every badge, sheet, toast, and doc line like hardware telemetry rather than marketing hype. Output pills report verifiable live signal routing (`FLAC · 24-bit · 96kHz · -14.1 LUFS`, honest `BIT-PERFECT` vs. `RESAMPLED (48kHz)` from `AudioTrack`) and local recommendation math (`Affinity + Recency - SkipPenalty`), enforced by automated `SLOP_HITS=0` audits across source code, `docs/index.html`, and `website/index.html`.
<!-- CORE_ARCH_README_END -->

## Credits & Open-Source Receipts

Maintained by [**Ishan (@Specttre404)**](https://github.com/Specttre404) (X: [**@Ishan____404**](https://x.com/Ishan____404)) · Built with **Antigravity**.

- **Upstream Foundation:** [**LastWave-Native** (`Clash-Projects/LastWave-Native`)](https://github.com/Clash-Projects/LastWave-Native)
- **Engineering & Architecture:** **Ishan (`@Specttre404`) · Antigravity**
- **Open-Source Music Clients & References:** `BitChord`, `ArchiveTune`, `Metrolist`, `Vivi` / ViVi Music, `OuterTune` / `InnerTune`, `MeeTube`, `Cider`, `Nuvia`, `Morphe`, `southstar21`, `PatchLab`
- **Core Stack:** `Google Oboe`, `AndroidX Media3`, `Jellyfin media3-ffmpeg-decoder`, `libsoxr`, `libFLAC`, `TagLib`, `utfcpp`, `AutoEq`, `NewPipeExtractor`, `LRCLIB`, `SyncLRC`, `SponsorBlock`, `Haze`, `quickjs-kt`, `Kotlin / Ktor`, `Coil 3`, `OkHttp / Okio`, `Google Tink`
- **Security Policy:** [`SECURITY.md`](SECURITY.md) · **Contributing:** [`CONTRIBUTING.md`](CONTRIBUTING.md) · **License:** GPL-3.0

<div align="center">
  <sub>© 2026 Ishan (@Specttre404) · LastXWave v2.8 · Built with Antigravity</sub>
</div>
