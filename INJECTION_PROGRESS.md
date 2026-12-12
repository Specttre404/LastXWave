# LASTXWAVE — ARCHITECTURE & FEATURE INJECTION PROGRESS

## PHASE TRACKING

| Phase | Description | Status | Verification Date |
| :--- | :--- | :--- | :--- |
| **Phase 0** | Baseline Stabilization, Next-Gen R8 Release Pipeline & CI Fix | **VERIFIED** | 2026-03-31 |
| **Phase 1** | Pre-Warmed Player, 4 GB Cache, Self-Healing Playback & Power Queue | **VERIFIED** | 2026-03-31 |
| **Phase 2** | Direct USB DAC, Verified Signal Path & Lean Native C++ DSP Suite | PENDING | — |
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

### Key Features Delivered
- **Sealed Dual Theme Engine Lock & R8 Rules**: Tightened R8 rules, locked fallback themes to Material 3 Expressive (`#7F52FF`) & iOS Liquid Glass (`#00E5FF`), deduplicated `gradle.properties`.
- **HDR Visuals & Contrast Utilities**: Created `ContrastUtils.kt` for WCAG AA/AAA ink legibility calculations against artwork/gradients, added HDR surface tiers (`#06080E`, `#0E1320`, `#161D2F`), and configured tabular numerals (`tnum`) in `Type.kt`.
- **120Hz Spring Motion**: Created `rememberIsScreenOn()` helper in `ExpressiveMotion.kt` to pause heavy visualizer calculations when screen turns off.
- **Pre-Warmed Player Opening**: Added asynchronous Coil artwork request & palette pre-warming in `PlayerHost.kt` when `trackKey` changes.
- **Configurable 4 GB Cache Budget**: Expanded ExoPlayer media cache quota to `256 MB – 4096 MB` (4 GB) with live disk usage readout and one-tap cache purging.
- **Power Queue & Playback Controls**: Added `insertAfterLatest`, `setRepeatN`, `setLoopA`, `setLoopB`, `clearABLoop`, and `setSoftwareVolume` controls to `MusicPlayer.kt`.

### Verification Results
- `app:compileReleaseKotlin`: **SUCCESS**
- `app:test`: **SUCCESS (24 passed)**
- `app:assembleRelease`: **SUCCESS (Binary Size: 17.02 MB)**
