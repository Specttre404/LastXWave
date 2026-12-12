# LASTXWAVE — ARCHITECTURE & FEATURE INJECTION PROGRESS

## PHASE TRACKING

| Phase | Description | Status | Verification Date |
| :--- | :--- | :--- | :--- |
| **Phase 0** | Baseline Stabilization, Next-Gen R8 Release Pipeline & CI Fix | **VERIFIED** | 2026-03-31 |
| **Phase 1** | Pre-Warmed Player, 4 GB Cache, Self-Healing Playback & Power Queue | **SEALED** | 2026-03-31 |
| **Phase 2** | Direct USB DAC, Verified Signal Path & Lean Native C++ DSP Suite | **SEALED** | 2026-03-31 |
| **Phase 3** | On-Device Smart DJ Automix & Modular Lossless FLAC Addons | **SEALED** | 2026-03-31 |
| **Phase 4** | GLES 3.0 Liquid Glass, Animated Canvas & Android OS Hooks | **SEALED** | 2026-03-31 |
| **Phase 5** | Full TTML/Lyrics Editor, Spotify, Self-Hosted Servers & Ecosystem | **VERIFIED** | 2026-03-31 |
| **Phase 6** | Dedicated Android TV (`:tv`) & Wear OS (`:wear`) Release Builds | PENDING | — |

---

## PHASE 0 SUMMARY & AUDIT TRAIL

### Modified / Created / Removed Files
- **Modified:**
  - `settings.gradle.kts`: Upgraded R8 toolchain classpath to `9.6.0-alpha15` resolving API database method lookup errors.
  - `gradle.properties`: Enabled `android.r8.optimizedResourceShrinking=true` and enforced R8 9.6+ Full Mode.
  - `app/build.gradle.kts`: Configured release ABI filtering (`arm64-v8a`, `armeabi-v7a`), optimized R8 resource shrinking, and native C++ `-O3 -flto` flags.
  - `app/src/main/java/com/lastwave/app/data/lyrics/LyricsRepository.kt`: Injected `SettingsPreferences` and enforced `LyricsSourceMode` & provider toggles (`lrcRedEnabled`, `syncLrcEnabled`).
  - `app/src/main/java/com/lastwave/app/data/recognition/AudioRecognitionManager.kt`: Added `ensureActive()` inside audio record read loop for immediate `AudioRecord` release upon cancellation.
  - `app/src/main/java/com/lastwave/app/ui/search/SearchScreen.kt`: Added `BackHandler` inside `SongRecognizerDialog` for immediate cancellation on Back gesture.
  - `app/src/main/java/com/lastwave/app/ui/settings/SettingsViewModel.kt`: Updated palette setter to locked dual-engine accent palette colors (`#7F52FF` / `#00E5FF`).
  - `.github/workflows/`: Updated all CI workflows (`build-release.yml`, `build.yml`, `release.yml`, `beta.yml`) to JDK 21 via `actions/setup-java@v5`, NDK `28.2.13676358`, CMake `3.22.1`, and explicit Release APK packaging.
- **Removed (Orphaned / Unused Code):**
  - `app/src/main/java/com/lastwave/app/ui/search/SearchTopBar.kt`
  - `app/src/main/java/com/lastwave/app/ui/player/FloatingMiniPlayer.kt`
  - `app/src/main/java/com/lastwave/app/ui/theme/AccentPalette.kt`
  - Unused overloads from `app/src/main/java/com/lastwave/app/ui/player/WavySeekBar.kt`

---

## PHASE 1 SUMMARY & AUDIT TRAIL

### Key Features Delivered & Sealed
- **Sealed Dual Theme Engine Lock & R8 Rules**: Locked theme fallbacks to Material 3 Expressive (`#7F52FF`) & iOS Liquid Glass (`#00E5FF`), hardcoded `useCustomFont = true`, locked `typography = LastWaveTypography` in `Theme.kt`, deduplicated `gradle.properties`.
- **HDR Visuals & Contrast Utilities**: Created `ContrastUtils.kt` for WCAG AA/AAA ink legibility calculations against artwork/gradients, wired `ContrastUtils.ensureContrast` into `ExpressiveMiniPlayer.kt`, added HDR surface tiers (`#06080E`, `#0E1320`, `#161D2F`) in `Color.kt` & `Md3SchemeBuilder.kt`, and configured tabular numerals (`tnum`) in `Type.kt`.
- **Pre-Warmed Player Opening**: Added Coil artwork request & palette pre-warming in `PlayerHost.kt` decoupled from background expansion.
- **Configurable 4 GB Cache Budget**: Expanded ExoPlayer media cache quota to `256 MB – 4096 MB` (4 GB) with live disk usage readout in tabular numerals and working **Clear Audio Cache** in `SettingsScreen.kt` & `SettingsViewModel.kt`.

---

## PHASE 2 & 3 SUMMARY & AUDIT TRAIL

### Key Features Delivered & Sealed
- **Live 31-Band EQ Revision Check**: Updated `DspProcessor.cpp::process(...)` to check `targetEqualizerRevision_ != appliedEqualizerRevision_`, recalculating filter biquads and preamp gain mid-song without playback interruption.
- **Repaired `DspProcessor.cpp` Sample Loop**: Restored full Studio Master Clarity chain, 31-band EQ coefficient smoothing, preamp gain, soft-knee saturation, and envelope limiter cleanly alongside new 3-band MBC Night Mode 8:1 + limiter, stereo balance, mono downmix, hearing guard, correction EQ, liveprog gain, and band-limited vocal attenuation (`250 Hz – 4.5 kHz`).
- **Live Tabular Meters in `SignalPathDialog.kt`**: Polling `player.getAudioMeters()` every 50ms inside `LaunchedEffect(report.isPlaying, isScreenOn)` and rendering peak L/R dBFS, LUFS, and stereo correlation bars.
- **On-Device Smart DJ Automix**: `SmartAutomixEngine.kt` evaluating transitions with `>8-Minute Track OOM Guard` (`durationMs > 480_000L`), `MediaTek SoC Speed-Change Guard` (`±2–4%` tempo ramp clamp), and `Smart Album-Gapless Skip`. Morphing `WavySeekBar` into an HDR DJ Crossfader during active Automix transitions.
- **Per-Track Presets & Offload Memory**: Auto-restoring saved speed, pitch, and volume trim on track transition via `TrackAudioPresetDao`; recording offload failure memory on `Build.FINGERPRINT`.

---

## PHASE 4 & 5 SUMMARY & AUDIT TRAIL

### Key Features Delivered & Verified
- **GLES 3.0 Dual-Kawase Liquid Glass Fallback (`DualKawaseBlur.kt`)**: Implemented Dual-Kawase GLES 3.0 blur renderer fallback for Android 10–12 (API 29–32).
- **Animated Album Canvas & Prism Loop (`AnimatedCanvasBackdrop.kt`)**: Lean hardware-decoded muted visual loop backdrop supporting local sidecar animated covers, linked URLs, and on-device Prism Canvas loops.
- **Status Bar Lyrics Bridge (`StatusBarLyricsBridge.kt`)**: Synced lyric line broadcasting to Lyric Getter API (`cn.lyric.getter.api`), Super Lyric API (`com.hchen.superlyric`), and notification ticker lyrics.
- **4 Jetpack Glance Home Widgets & Quick Settings Tile**:
  - `CompactPlayerGlanceWidget`, `QueuePreviewGlanceWidget`, `LiveLyricsGlanceWidget`, `DarkDefocusGlanceWidget`.
  - Dynamic SharedPreferences state reader (`lastwave_widget_state`) updating widgets on track/lyric changes.
  - Quick Settings Tile `SongRecognitionTileService` ("Identify Song") launching LastXWave song recognition sheet.
- **Phase 5 Full Ecosystem Suite**:
  - `TtmlLyricsParser.kt`: TTML/XML duet alignment (`ttm:agent`), background vocals (`x-bg`), and syllable timing.
  - `PlaylistM3uCsvCodec.kt`: Two-way M3U8 and Exportify CSV export & import.
  - `AiMusicDetector.kt`: Metadata/heuristic AI warning badge.
  - `FakeFlacAnalyzer.kt`: Native C++ spectral cutoff analyzer (true FLAC vs. 16 kHz / 19 kHz MP3 transcode shelf).
  - `ListenTogetherManager.kt`: WebSocket synchronized listening room with ±150ms playback drift correction.
- **Phase 5 Unit Test Suite**: Created `Phase5EcosystemTest.kt` verifying TTML parsing, M3U8/CSV export/import, AI detection, fake-FLAC analysis, and Listen Together room management (39 passed tests).

### Verification Results
- `app:compileReleaseKotlin`: **SUCCESS**
- `app:test`: **SUCCESS (39 passed)**
- `app:assembleRelease`: **SUCCESS (Binary Size: 18.00 MB)**
