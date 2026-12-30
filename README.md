<div align="center">

  <picture>
    <source media="(prefers-color-scheme: dark)" srcset=".github/assets/hero-dark.svg">
    <img src=".github/assets/hero-light.svg" alt="LastXWave v2.8 — Antigravity × Updated Harmonious Prism × Canary Stack" width="100%">
  </picture>

  <br /><br />

  <p align="center">
    <img src="https://img.shields.io/badge/Release-v2.8-00B8D4?style=flat-square" alt="LastXWave v2.8">
    &nbsp;
    <img src="https://img.shields.io/badge/Track-Canary%20%7C%20Nightly%20%7C%20Dev-6D28D9?style=flat-square" alt="Canary Nightly Dev Track">
    &nbsp;
    <img src="https://img.shields.io/badge/Voice-100%25%20AlgoSpeak-059669?style=flat-square" alt="100% AlgoSpeak-Only">
    &nbsp;
    <img src="https://img.shields.io/badge/Optics-Harmonious%20Prism-0EA5E9?style=flat-square" alt="Updated Harmonious Prism">
    &nbsp;
    <img src="https://img.shields.io/badge/Engineered%20With-Antigravity-111827?style=flat-square" alt="Antigravity">
  </p>

  <p align="center">
    <img src="https://img.shields.io/badge/Kotlin-2.5.20--Beta1-7F52FF?style=flat-square&logo=kotlin&logoColor=white" alt="Kotlin 2.5.20-Beta1">
    &nbsp;
    <img src="https://img.shields.io/badge/AGP-9.7.0--alpha02-3DDC84?style=flat-square&logo=android&logoColor=white" alt="AGP 9.7.0-alpha02">
    &nbsp;
    <img src="https://img.shields.io/badge/Haze-2.3.0-0284C7?style=flat-square" alt="Haze 2.3.0">
    &nbsp;
    <img src="https://img.shields.io/badge/Media3-1.12.0--rc02-EA4335?style=flat-square" alt="Media3 1.12.0-rc02">
    &nbsp;
    <img src="https://img.shields.io/badge/Room%203-3.1.0--rc01-2563EB?style=flat-square&logo=android&logoColor=white" alt="Room 3.1.0-rc01">
    &nbsp;
    <img src="https://img.shields.io/badge/16%20KB%20ELF-0x4000-0F766E?style=flat-square&logo=linux&logoColor=white" alt="16 KB ELF Aligned">
  </p>

  <br />

  <a href="https://specttre404.github.io/LastXWave/"><b>Live Showcase (specttre404.github.io/LastXWave)</b></a> &nbsp;·&nbsp;
  <a href="#-how-to-install"><b>Install</b></a> &nbsp;·&nbsp;
  <a href="#canary--nightly--dev-stack-receipts"><b>Canary Rig</b></a> &nbsp;·&nbsp;
  <a href="#updated-harmonious-prism--antigravity-optics"><b>Prism Optics</b></a> &nbsp;·&nbsp;
  <a href="#v28-rig-capabilities"><b>Capabilities</b></a> &nbsp;·&nbsp;
  <a href="#curated-android-daily-drivers-recommended-by-ishan"><b>Daily Drivers</b></a> &nbsp;·&nbsp;
  <a href="#verify-sha-256--signature"><b>Verify</b></a> &nbsp;·&nbsp;
  <a href="#credits--open-source-receipts"><b>Credits</b></a>

  <br /><br />

</div>

> [!IMPORTANT]
> **LastXWave `v2.8` — Built with Antigravity on Canary / Nightly / Dev Toolchains**  
> A gatekeep-free, touch-grass offline-first Android sound rig locked to **Android 15 through Android 18 & Android Canary (`minSdk = 35`, `compileSdk = 37.2`, `targetSdk = 37`, `arm64-v8a`)**. Zero snoops, un-alived trackers, zero cloud AI SDKs, zero plain-English toggle — every switch, meter, crate, and toast runs fluent **AlgoSpeak**. Cooked with lock-free **C++20 Oboe 1.11.2 DSP**, **16-band Parametric EQ**, **static `libFLAC 1.5.0`**, **Haze 2.3.0 Updated Harmonious Prism optics**, **AES-256-GCM `.lxw` vault backups**, and **Sovereign Offline Kill-Switch**. Verified by **361 passing unit & architectural guardrail tests**.

| Spec | Receipt |
| :--- | :--- |
| **Platform Floor** | Android 15 through Android 18 & Android Canary (`API 35–38+`, `arm64-v8a`) |
| **Native Alignment** | `16 KB` ELF page-aligned (`0x4000`) on `lastwave_audio`, `soxr`, and `quickjs` |
| **Binary Profile** | Single-DEX R8 Full Mode APK (`~21 MB`), APK Signature v2 + v3 (`CN=Android Debug` rejected) |
| **Audio Path** | C++20 lock-free DSP (`Oboe 1.11.2`, `libsoxr 0.1.3`, `libFLAC 1.5.0`, `TagLib 2.3.2`) |
| **Privacy Posture** | `0` trackers, `0` analytics beacons, `0` cloud AI SDKs, Tink AEAD-256 + DoH/Proxy + Kill-Switch |
| **Voice & Optics** | **100% AlgoSpeak-Only** + **Updated Harmonious Prism × Antigravity** (frame-1 `SafeColorSpaceGradients`) |
| **Test Gate** | **361 / 361** passing JUnit / Robolectric / Guardrail tests across `75` suites (`0` skipped) |

---

## Canary / Nightly / Dev Stack Receipts

No stale LTS pinning. Every layer ships directly from bleeding-edge **Canary / Nightly / Dev** channels — pulled verbatim from `gradle/libs.versions.toml`, `app/build.gradle.kts`, and `app/src/main/cpp/CMakeLists.txt`:

| Layer | Component | Exact Version | Channel |
| :--- | :--- | :--- | :--- |
| **Build Engine** | Gradle Wrapper | `9.10.0-milestone-3` | Milestone / Canary |
| **Build Plugin** | Android Gradle Plugin (AGP) | `9.7.0-alpha02` | Alpha / Canary |
| **Language** | Kotlin + Compose Compiler | `2.5.20-Beta1` (`JVM 21`) | Beta / Dev |
| **Annotation Proc** | KSP | `2.3.16` | Dev |
| **Platform SDK** | `compileSdk` / `targetSdk` / `minSdk` | `37.2` / `37` / `35` | Android 15–18 & Canary |
| **UI Core** | Compose BOM | `2026.12.01` (`alpha`) | Canary |
| **UI / Anim / Found.** | `ui` / `animation` / `foundation` / `activity-compose` | `1.14.0-alpha03` | Alpha |
| **Design System** | Material 3 Expressive | `1.6.0-alpha03` | Alpha |
| **Navigation** | Navigation 3 (`runtime` + `ui`) | `1.3.0-alpha07` | Alpha |
| **Glass Optics** | Haze (`haze` + `haze-glass`) | `2.3.0` | Current |
| **Playback** | AndroidX Media3 (`exoplayer`, `hls`, `dash`) | `1.12.0-rc02` | RC |
| **Database** | Room 3 + Bundled SQLite | `3.1.0-rc01` / `2.8.0-rc01` | RC |
| **Lifecycle** | `lifecycle-*` + `viewmodel-nav3` | `2.12.0-rc01` | RC |
| **DataStore** | `datastore-preferences` | `1.4.0-alpha01` | Alpha |
| **Networking** | OkHttp / Ktor / Coil 3 | `5.5.1` / `3.6.3` / `3.7.0` | Current / ECH |
| **Crypto** | Google Tink (`tink-android`) | `1.24.0` | Current |
| **Native Toolchain** | Android NDK / CMake / C++ Standard | `31.0.16996043` / `4.1.2` / `C++20` | Canary |
| **Native Audio** | Oboe / `libFLAC` / `TagLib` / `libsoxr` / `utfcpp` | `1.11.2` / `1.5.0` / `2.3.2` / `0.1.3` / `v4.0.6` | SHA-256 Pinned |

---

## 100% AlgoSpeak-Only Native Voice

Zero corporate filler. Zero plain-English fallback toggle. Every button, toggle, meter, crate, and toast speaks fluent, readable **AlgoSpeak**:

- **Settings & Safety:** `Ghosted Snoops`, `Slop Quarantine`, `Sovereign Offline Kill-Switch`, `Biometric Vault Lock`, `Incognito Ghost`
- **Audio & Late Night:** `2 AM Night Rig`, `Honest Bit-Perfect Signal-Path Rig`, `Vinyl Varispeed Lock`, `Snooze Timer` + `Sleep Cut Wheel`
- **Visuals & Sharing:** `Drop Card Studio`, `4-Icon Drip`, `Chroma Intensity`, `Glass Tint Balance`, `Unspun Lossless Vault`
- **Actions:** `Lock In`, `Bail`, `Stash`, `Drop`, `Pick Multi`, `Nuke`

---

## Updated Harmonious Prism × Antigravity Optics

- **Optical Layer Math:** Repaired **Haze 2.3.0** sibling-backdrop refraction (`28 dp → 6 dp` blur mapped cleanly to **Glass Clarity**), live **Chroma Intensity** HSL scaling, **Glass Tint Balance**, **Translucent Material Styles**, and toggleable **Specular Reflections** (razor-thin 1px rims + diagonal caustic glint).
- **Frame-1 ColorSpace Safety:** `SafeColorSpaceGradients` harmonizes every gradient stop before Skia/Android `Shader` construction — zero mixed `ExtendedSrgb` / `Srgb` frame-1 crashes.
- **Outward Light↔Dark Venom Symbiote:** Liquid theme morph erupts outward from your tap origin — full credit to **Vishal Kaithoju (`vishalx0707/symbiote`, MIT)**.
- **4-Icon Drip & Stage Mode:** 4 launcher aliases (`Default`, `Stealth`, `Cyber`, `Venom`), custom HSL/Hex accent wheel, Font Family switcher, and edge-to-edge **OLED Stage Visualizer** with 45s burn-in pixel shift.
- **Zero Empty Spaces & Adaptive Foldables:** Resilient multi-tier Start Feed fallback (`cache → Room → Downloads → Device Vault`), `NavigationRail` (`>= 600dp`), **Foldable Two-Pane Full Player** (`>= 720dp`: 48% art/transport + 52% live Lyrics/Queue), and native snap-fling **`PrismWheelPicker`** dials.

---

## v2.8 Rig Capabilities

### C++20 Lock-Free Pro-Audio DSP
- **16-Band Parametric EQ + AutoEQ `.txt` Importer** (lock-free atomic double-buffered biquads)
- **Partitioned FFT Convolution Reverb** + `libsoxr` WAV IR resampling, 5 room presets, pre-delay wheel (`0–100 ms`), wet/dry blend
- **Dual-Path Spatial & Output Conditioning:** Stereo Balance, Mono Sum, Channel Swap, Phase Invert, Tube Warmth, Sub-Bass Harmonics, **2 AM Night Rig** compressor
- **Vinyl Varispeed Lock**, **Crossfade Curves** + Album Gapless Guard, **Micro-Fade** play/pause/seek, **Per-Track Start/End Trim** (LRU-500)
- **Honest Bit-Perfect Signal-Path Rig**, **Song DNA**, **Prahar** mood routing, **Camelot** harmonic tags, **Pioneer Rekordbox XML** export, **Live Remix** & **Lossless Ringtone Studio** (`libFLAC 1.5.0` + 320 kbps AAC `.m4a` + full-song RMS scan)

### Exclusive Drop Cards, Lyrics & System Mastery
- **Track Share Drop Card Studio** + fixed software `ARGB_8888` **Lyric Card** (`9:16` / `1:1` / `4:5`, deterministic 36-bar waveform strip, Brand Stamp toggle)
- **LRCLIB Top-5 Swapper**, **Dual-Language `.lrc`**, per-track sync offset, `.lrc`/`.ttml` picker & editor, mixed RTL/LTR rendering
- **1-Tap System Media Output Switcher**, **3 Quick Settings Tiles**, **4 Dynamic App Shortcuts**, **BT/Wired Media-Button Remapper**
- **Mix Bookmarks**, **Infinite Radio** + **Reboot Queue Persistence**, **Offline Pulse Recap & Heatmap Card**

### Offline Crates, Vault Security & Power Tweaks
- **Smart Dynamic Rule Crates** (`Smart Crate`), local **`.cue` FLAC Parser**, **Keyless Hi-Res Cover Art Picker** + **`TagLib 2.3.2` Tag Editor**
- **Universal Crate Export** (`.m3u8` / `.xspf` / `.csv`) via Android SAF, **Library Hygiene Cleaner**, **Download Queue Policy** (Wi-Fi-only, `<15%` battery pause, `1..4` concurrency, reorder) & Wi-Fi/Cellular quality split
- **Anti-AI Protection & Power Tweaks:** **6-category SponsorBlock** + live fluff time-saved, **Ghosted Snoops** ring log, **Slop Quarantine** with 1-tap un-ghost, **Anti-AI Shield**
- **Sovereign Privacy:** Android 15 **`BiometricPrompt`** vault lock, **Incognito Ghost** mode, pure-OkHttp **RFC 8484 DoH & HTTP/SOCKS5 Proxy**, **Tink AEAD-256** DataStore, **Passphrase-Encrypted AES-256-GCM `.lxw` Backups**, **Sovereign Offline Kill-Switch**, **ListenBrainz** free scrobbling & Audio Twins

---

## 📲 How to Install

1. Open [**GitHub Releases**](https://github.com/Specttre404/LastXWave/releases/latest) and grab **`LastWave-v2.8-universal.apk`** (`arm64-v8a`, Android 15–18 & Canary).
2. Open the APK using Android's **Package installer** and approve install from your browser/file manager if prompted.
3. Verify the `SHA-256` hash and signing certificate below before launching.
4. Need to report a glitch or pitch a tweak? Hit **Settings → About → Request a Feature** or open an issue directly on GitHub.

### Verify SHA-256 & Signature

```powershell
# Windows PowerShell
Get-FileHash .\LastWave-v2.8-universal.apk -Algorithm SHA256
```

```bash
# Linux
sha256sum LastWave-v2.8-universal.apk

# macOS
shasum -a 256 LastWave-v2.8-universal.apk

# APK Signature v2/v3 (CI hard-rejects CN=Android Debug)
apksigner verify --verbose --print-certs LastWave-v2.8-universal.apk
```

---

## Curated Android Daily Drivers (Recommended by Ishan)

Apps that actually earn home-screen space on Android 15–18 & Canary — pulled straight from Ishan's daily rotation:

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
- **Helium Browser (Unofficial Android Fork — Gecko Engine)** — Zero-snoop Gecko fork in active dev.

---

## Credits & Open-Source Receipts

Maintained by [**Ishan (@Specttre404)**](https://github.com/Specttre404) (X: [**@Ishan____404**](https://x.com/Ishan____404)) · Built with **Antigravity**.

- **Upstream Foundation:** [**LastWave-Native** (`Clash-Projects/LastWave-Native`)](https://github.com/Clash-Projects/LastWave-Native)
- **Outward Light↔Dark Venom Symbiote:** **Vishal Kaithoju (`vishalx0707/symbiote`, MIT)**
- **Open-Source Music Clients & UX References:** `BitChord`, `ArchiveTune`, `Metrolist` (`MetrolistGroup/Metrolist` & `innertubex`), `Vivi` / ViVi Music, `OuterTune` / `InnerTune`, `MeeTube`, `Cider`, `Nuvia`, `Morphe` (`MorpheApp/morphe-patches`), `southstar21`, `PatchLab`
- **Audio & Native Core:** `Google Oboe`, `AndroidX Media3`, `Jellyfin media3-ffmpeg-decoder`, `libsoxr`, `libFLAC`, `TagLib`, `utfcpp`, `AutoEq`
- **Extraction, Lyrics, Anti-Slop & Foundations:** `TeamNewPipe/NewPipeExtractor`, `LRCLIB`, `SyncLRC`, `SponsorBlock`, `CennoxX/spotify-ai-blocker`, `Override92/AiSList`, `MochaRealm/accompanist`, `Chris Banes (Haze)`, `dokar3 (quickjs-kt)`, `JetBrains (Kotlin & Ktor)`, `Coil 3`, `Square (OkHttp & LeakCanary)`, `Google Tink`

---

## Security & Legal

- Read [`SECURITY.md`](SECURITY.md) for SLSA Build Provenance, CycloneDX SBOM (`bom.json`), and private disclosure steps.
- Independent open-source build under GPL-3.0 (`LICENSE`). Not affiliated with or endorsed by Google LLC, YouTube, Spotify, Apple, Nothing, vivo, OPPO, Xiaomi, Samsung, or Huawei.

<div align="center">
  <sub>© 2026 Ishan (@Specttre404) · LastXWave v2.8 · Built with Antigravity</sub>
</div>
