# Contributing to LastXWave

Welcome aboard! Skip the fluff — we love PRs, glitch reports, DSP tweaks, and fresh vibe ideas for **LastXWave**.

---

## House Rules & Code Standards

Every PR must keep LastXWave **algo-proof, touch-grass offline, and zero-snoop**:

1. **Zero Snoops & Touch-Grass Offline:** Un-alived trackers, zero analytics, zero paid APIs, and zero mandatory cloud logins.
2. **Android-Only Single APK (`:app`):** Zero `:tv` or `:wear` bloat. Everything compiles cleanly under R8 Full Mode (`arm64-v8a`, `minSdk = 35`, `compileSdk = 37.2`, Android 15 through Android 18 & Canary, Java 21).
3. **9-OS Glass-Drip & Accessibility:**
   - Stick to **Material 3 Expressive + Selective Liquid Glass**.
   - Never blur text or icons directly.
   - Always honor `LocalReduceTransparency`, `LocalHighContrast`, and `LocalReducedMotion`.
   - Use `heightIn(min = ...)` so font scaling never clips.
4. **No-Cap Audio Telemetry:** Zero fake badges or placebo DSP knobs.

---

## Dev Rig Setup

- **Android Studio** (Canary / 2026.3+)
- **JDK 21**
- **Android NDK** `31.0.16996043`
- **CMake** `4.1.2`

### Verification Gates

```bash
# 1. Native C++20 + libFLAC build
./gradlew app:externalNativeBuildDebug

# 2. Release Kotlin compile
./gradlew app:compileReleaseKotlin

# 3. Full unit & guardrail suite
./gradlew app:testDebugUnitTest --rerun-tasks
```

---

## Commit Style

Keep commits crisp with **Conventional Commits**:

- `feat(audio): ...` — New DSP or acoustic upgrades
- `feat(ui): ...` — Glass-drip / M3 Expressive polish
- `fix(player): ...` — Squashed playback or UI glitches
- `refactor(settings): ...` — Cleaner plumbing
- `docs(repo): ...` — AlgoSpeak docs & repo assets
- `test(playback): ...` — Guardrail & unit test locks
