# Changelog

All notable changes to the **LastXWave** project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.0.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

---

## [v2026.12] - 2026-03-31

### Added
- **Native Power Tweaks Pack (Morphe 9.50.51, southstar21 & PatchLab inspired):**
  - **Start Page Selector:** Custom initial tab (`Feed`, `Discover`, `Playlists`, `Downloads`).
  - **Floating Dock Customization:** Optional 4th `Downloads` nav tab, `Icon-Only Dock` mode (`54.dp` compact capsule), and gliding glass tab morphs.
  - **Privacy Link Sanitizer:** Automatic query parameter stripping (`?si=`, `utm_*`, `fbclid=`, `igshid=`) on Share actions.
  - **Permanent Repeat Mode:** Option to persist Repeat Off / All / One setting across cold app restarts.
  - **List Cover Sizing:** Customizable track row thumbnail size (`Compact 48dp`, `Standard 56dp`, `Large 68dp`).
  - **Player & Interface Tweaks:** Disable Dynamic Player Color (force obsidian `#07090F` / AMOLED `#000000`), Icon-Only Player Buttons, Disable Artwork Swipe-to-Skip, and Force Portrait orientation lock.
- **Hi-Res FLAC Streaming Telemetry & Provider Diagnostics:**
  - `StreamAudioTier` model (`HI_RES_192`, `HI_RES_96`, `LOSSLESS_CD`, `HIGH_BITRATE`, `STANDARD`).
  - Measured resolution latency and exposed `providerHealth` flow (`HEALTHY`, `DEGRADED`, `FALLBACK`).
- **Redesigned Full Player Layout:**
  - `PlayerEditorialTopBar`, `PlayerTrackMetadataRow`, `ExpressiveTransportDeck`, and single-row `PlayerFloatingActionCapsule`.
- **Accessibility Systems:**
  - `LocalReduceTransparency` (bypasses glass refraction for opaque M3 containers), `LocalHighContrast` (WCAG AAA borders), and `LocalReducedMotion` (bypasses spring bounce & freezes wave oscillation).
- **Unit Test Suite:**
  - 45 passed unit tests covering `HiResAudioTelemetryTest`, `PowerTweaksHelperTest`, `FusionDesignEngineTest`, `Phase2AudioEngineTest`, and `Phase5EcosystemTest`.

### Changed
- **Unified Fusion Design Engine (iOS 27.3 RC × Android 18 M3 Expressive):**
  - Single-pass AGSL optical glass refraction in `LiquidGlassEngine.kt` with continuous `0.14f..0.86f` Clarity slider and live 120Hz preview stage.
  - Replaced rigid height constraints with `heightIn` for Android 18 Beta 1 non-clipping text containers.
- **Settings UX/UI Redesign:**
  - Cleaned all section headers to solid M3 Expressive typography (**ZERO gradient text**).
  - Redesigned 4 tabs (`General`, `Audio`, `Appearance`, `System`) using `ExpressiveTonalCard` containers.
  - Relocated Equalizer and Studio Master Clarity into `Audio`.

### Fixed
- **Dark Mode Mini-Player & Dock Contrast:** Fixed dark text rendering on dark glass by wrapping dock content in `CompositionLocalProvider(LocalContentColor)` and assigning explicit `#0E1424` / `#FFFFFF` adaptive backgrounds to `ExpressiveMiniPlayer`.
- **Liquid Glass Double-Fill Bug:** Removed double-stacked `.canvasLiquidGlassChrome(...)` call on container fills, restoring crystal-clear optical glass transparency.
- **Seekbar Style Rendering:** Fixed `SeekbarStyle.fromId(...)` mapping for all 7 styles, renaming `WAVY_FLUID` display string to `"Android 18 Wavy Fluid"`, and fixing `NUVIA_WAVEFORM` acoustic bars and `PRISM_SPECTRUM` 3-color gradient.

---

## [v2026.11] - 2026-03-30

### Added
- Native C++20 DSP Suite with 31-band Equalizer, Studio Master Clarity, 3-band Multiband Compressor (MBC), Crossfeed, Stereo Balance, Mono Downmix, Hearing Guard, AutoEQ parser, and Liveprog script engine.
- Direct USB DAC bit-perfect routing with live 60ms Peak L/R dBFS, Short-Term LUFS, and Stereo Correlation meters in `SignalPathDialog`.
- On-Device Smart DJ Automix with duration OOM guards, MediaTek SoC tempo clamps, and gapless crossfading.
- SAF M3U8 & Exportify CSV playlist export and Room DB import.
- Local `.mp4` animated canvas backdrop resolver.
- Jetpack Glance Home Widget & Quick Settings "Identify Song" Tile Service.

---

## [v2026.10] - 2026-03-25

### Added
- Initial Release of LastXWave fork with pre-warmed ExoPlayer media engine, 4 GB configurable media cache budget, and basic M3 theme styling.
