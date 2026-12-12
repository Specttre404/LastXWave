# LASTXWAVE — ARCHITECTURE & FEATURE INJECTION PROGRESS

## PHASE TRACKING

| Phase | Description | Status | Verification Date |
| :--- | :--- | :--- | :--- |
| **Phase 0** | Baseline Stabilization, Next-Gen R8 Release Pipeline & CI Fix | **VERIFIED** | 2026-03-31 |
| **Phase 1** | Pre-Warmed Player, 4 GB Cache, Self-Healing Playback & Power Queue | **SEALED** | 2026-03-31 |
| **Phase 2** | Direct USB DAC, Verified Signal Path & Lean Native C++ DSP Suite | **VERIFIED & FULLY WIRED** | 2026-03-31 |
| **Phase 3** | On-Device Smart DJ Automix & Modular Lossless FLAC Addons | PENDING | — |
| **Phase 4** | GLES 3.0 Liquid Glass, Animated Canvas & Android OS Hooks | PENDING | — |
| **Phase 5** | Full TTML/Lyrics Editor, Spotify, Self-Hosted Servers & Ecosystem | PENDING | — |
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

### Verification Results
- `app:compileReleaseKotlin`: **SUCCESS**
- `app:test`: **SUCCESS (24 passed)**
- `app:assembleRelease`: **SUCCESS**

---

## PHASE 1 SUMMARY & AUDIT TRAIL

### Key Features Delivered & Sealed
- **Sealed Dual Theme Engine Lock & R8 Rules**: Locked theme fallbacks to Material 3 Expressive (`#7F52FF`) & iOS Liquid Glass (`#00E5FF`), hardcoded `useCustomFont = true`, locked `typography = LastWaveTypography` in `Theme.kt`, deduplicated `gradle.properties`.
- **HDR Visuals & Contrast Utilities**: Created `ContrastUtils.kt` for WCAG AA/AAA ink legibility calculations against artwork/gradients, wired `ContrastUtils.ensureContrast` into `ExpressiveMiniPlayer.kt`, added HDR surface tiers (`#06080E`, `#0E1320`, `#161D2F`) in `Color.kt` & `Md3SchemeBuilder.kt`, and configured tabular numerals (`tnum`) in `Type.kt`.
- **Pre-Warmed Player Opening**: Added Coil artwork request & palette pre-warming in `PlayerHost.kt` decoupled from background expansion.
- **Configurable 4 GB Cache Budget**: Expanded ExoPlayer media cache quota to `256 MB – 4096 MB` (4 GB) with live disk usage readout in tabular numerals and working **Clear Audio Cache** in `SettingsScreen.kt` & `SettingsViewModel.kt`.
- **Power Queue & Playback Controls**:
  - `insertAfterLatest(tracks)`: Inserts items sequentially *after* last user-inserted track in queue and ExoPlayer playlist; wired into `TrackContextMenuSheet.kt`.
  - `Repeat N Times`: Replays track from `0L` and decrements count when `repeatNRemaining > 0`; wired into `PlayerAudioControlsSheet` in `PlayerHost.kt`.
  - `startFlowEndlessQueue`: Generated from quick picks and play stats; wired to Homepage **FLOW** card in `FeedScreen.kt` & `FeedViewModel.kt`.
  - `A–B Loop Markers`: Rendered visual A/B loop markers + highlighted loop span on `WavySeekBar.kt`; wired into `PlayerAudioControlsSheet` in `PlayerHost.kt`.
  - `Independent Software Volume`: Precision software volume slider (`0%–100%`) wired to `player.setSoftwareVolume(...)`, auto-bypassed when Bit-Perfect mode is active.
  - `Speed & Pitch Controls Sheet`: Sliders for Speed (`0.5x–2.0x`) & Pitch (`-12` to `+12` semitones) + **432 Hz** & **Slowed + Reverb** quick chips in `PlayerHost.kt`.

---

## PHASE 2 SUMMARY & AUDIT TRAIL

### Key Features Delivered & Fully Wired End-to-End
- **Native C++ Audio Meters & DSP Bridge**: Added lock-free true-peak L/R dBFS, LUFS estimate, stereo phase correlation meters in `DspProcessor`, exposed via `NativeBridge.cpp` and `NativeAudioEngine.getAudioMeters()`.
- **Multi-Band Dynamics (Night Mode), Balance, Mono & Hearing Guard**: Added 3-band C++ MBC with Night Mode 8:1 + limiter, stereo balance, mono downmix, and hearing guard ceiling in `DspProcessor`.
- **AutoEQ Parser & Liveprog EEL2 Engine**: Created `AutoEqParser.kt` (Wavelet/EqualizerAPO/squig.link parser + headroom preamp) and `LiveprogScriptEngine.kt` (EEL2 script parser for Compose sliders).
- **USB Direct Driver & Hardware Volume**: Added `setUsbDacHardwareVolume` (UAC1/UAC2 `FEATURE_UNIT` `SET_CUR` transfers) to `UsbDacMonitor.kt`, wired to volume changes during USB Direct mode.
- **Verified Signal Path Inspector & Bluetooth Telemetry**: Created `SignalPathVerifier.kt` evaluate helper revoking bit-perfect badge on sample modification; wired `BluetoothCodecMonitor` into `SignalPathDialog.kt`.
- **Per-Track Audio Presets Room DB**: Created `TrackAudioPresetEntity` & `TrackAudioPresetDao` with Room DB migration 13->14 in `DatabaseModule.kt`, automatically applied on track transition in `MusicPlayer.kt`.
- **HDR Audio Lab UI & Settings**: Added `AudiophileDspLabCard` in `SettingsScreen.kt` for Bit-Perfect routing modes, AutoEQ importer, MBC presets, balance, mono downmix, hearing guard, and Liveprog loader.
- **Phase 2 Production Unit Tests**: Created `Phase2AudioEngineTest.kt` with 29 passing unit tests covering AutoEQ parsing, Liveprog EEL2 script parsing, SignalPathVerifier rules, and TrackAudioPresetEntity.

### Verification Results
- `app:compileReleaseKotlin`: **SUCCESS**
- `app:test`: **SUCCESS (29 passed)**
- `app:assembleRelease`: **SUCCESS (Binary Size: 17.06 MB)**
