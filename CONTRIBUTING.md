# Contributing to LastXWave

Keep PRs tight, algo-proof, and honest — built with **Antigravity** on **Canary / Nightly / Dev** Android toolchains.

---

## Non-Negotiable Rules

1. **Zero Snoops, Touch-Grass Offline:** Un-alived trackers, zero analytics, zero cloud AI SDKs, zero mandatory logins.
2. **Single `:app` APK (`arm64-v8a`):** Android 15 through Android 18 & Android Canary (`minSdk = 35`, `compileSdk = 37.2`, `targetSdk = 37`, Java 21, `16 KB` ELF `0x4000`).
3. **100% AlgoSpeak-Only Voice:** Every new label, chip, toast, dialog, and empty state must speak crisp, readable AlgoSpeak — zero corporate filler, zero Standard English toggle.
4. **Updated Harmonious Prism & Graphics Safety:**
   - Use `safeLinearGradient` / `safeVerticalGradient` / `safeRadialGradient` and `.toClampedSrgb()` from `SafeColorSpaceGradients.kt` (never mix `ExtendedSrgb` and `Srgb` stops).
   - Offscreen PNG exports must force `allowHardware(false)` and software `ARGB_8888`.
   - Sheets with text fields require `.imePadding()` and `.navigationBarsPadding()`.
   - Preserve opaque `.background(` screen floors so Nav 3 transitions never ghost.
   - Honor `LocalReduceTransparency`, `LocalHighContrast`, and `LocalReducedMotion`.
5. **No-Cap Audio Engineering:** C++20 audio callbacks stay lock-free with zero heap allocations and 0 compiler warnings.

---

## Dev Rig

- **Android Studio** Canary / 2026.3+
- **JDK** `21` · **Gradle** `9.10.0-milestone-3` · **AGP** `9.7.0-alpha02`
- **NDK** `31.0.16996043` · **CMake** `4.1.2`

### Required Verification Gates (No Local APK Needed for PR Checks)

```bash
./gradlew app:checkReleaseAarMetadata
./gradlew app:externalNativeBuildDebug
./gradlew app:compileReleaseKotlin
./gradlew app:testDebugUnitTest --rerun-tasks
```

---

## Commit Format

Use Conventional Commits: `feat(audio):`, `feat(ui):`, `fix(player):`, `refactor(settings):`, `docs(repo):`, `test(guardrails):`.
