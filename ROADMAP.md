# LastXWave Roadmap & Architectural Goals

This document outlines the development direction, upcoming features, and permanent non-goals for **LastXWave**.

---

## 🟢 Shipped & Sealed Features

- [x] **Hi-Res FLAC & Lossless Streaming:** 24-bit/192kHz & 24-bit/96kHz FLAC tier resolution with live provider health diagnostics.
- [x] **Native C++20 DSP Suite:** 31-Band EQ + Preamp, Studio Master Clarity, 3-Band MBC, Crossfeed, Balance, Mono, Hearing Guard, AutoEQ, Liveprog.
- [x] **Direct USB DAC Routing:** OpenSL ES / AAudio bit-perfect sink routing + live 60ms Peak L/R dBFS, LUFS, and Stereo Correlation meters.
- [x] **Expressive Glass Design Engine:** Unified iOS 27.3 RC optical refraction × Android 18 M3 Expressive spatial springs & morphing shapes.
- [x] **Full Player Redesign:** Editorial top bar, asymmetric metadata, morphing transport deck, and single-row floating action capsule.
- [x] **Native Power Tweaks Pack:** Start Page picker, 4th Downloads dock tab, Icon-Only Floating Dock, Privacy Link Sanitizer, Permanent Repeat, List Cover Sizing, Disable Dynamic Player Color, and Force Portrait lock.
- [x] **SAF M3U8 & CSV Transfer:** 100% local-first Exportify CSV and M3U8 playlist export/import into Room DB.
- [x] **Local `.mp4` Canvas Backdrop:** Zero-dependency `TextureView` loop player for local sidecar animated covers.
- [x] **Glance AppWidget & QS Tile:** Reactive home widget and Quick Settings Song Recognition tile.

---

## 🟡 Active Polish & Short-Term Target Features

- [ ] **Parametric EQ Visualizer:** 5-band or 10-band interactive parametric curve editor with frequency response graph rendering.
- [ ] **Offline ReplayGain Album Scanner:** Background audio thread scanner estimating and embedding EBU R128 / ReplayGain tags for local tracks.
- [ ] **Enhanced TTML Word-Sync Editor:** Visual tap-to-timestamp editor for TTML syllable alignment and duet role markers.
- [ ] **Curated Electronic & DJ Radio Archives:** Integrated streaming browser for NTS Radio 1 & 2, WFMU, dublab, and MixesDB tracklists.
- [ ] **Adaptive Desktop & Tablet Windowing:** Expanded two-pane responsive layouts for Android 18 desktop mode and tablet foldables.

---

## 🔵 Long-Term Explorations

- [ ] **Hardware Bluetooth Codec Telemetry:** Low-level JNI querying for active LDAC, aptX HD, and aptX Lossless encoder parameters.
- [ ] **Native C++ Spectral Roll-off Graph:** Real-time FFT spectrum visualizer displaying high-frequency cutoffs to flag lossy transcodes visually.

---

## 🛑 Permanent Non-Goals (Strictly Enforced)

- ❌ **NO Cloud Accounts or Mandatory User Registration:** LastXWave will always operate local-first without requiring cloud logins or telemetry.
- ❌ **NO Paid APIs, Subscriptions, or In-App Purchases:** 100% free and open-source software under GPL-3.0.
- ❌ **NO Analytics, Ad Networks, or User Trackers:** Zero third-party tracking pixels or telemetry libraries.
- ❌ **NO `:tv` or `:wear` Module Bloat:** The repository is strictly locked to **`:app` (1 single Android Release APK)**.
