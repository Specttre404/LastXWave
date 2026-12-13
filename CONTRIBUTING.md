# Contributing to LastXWave

Thank you for your interest in contributing to **LastXWave**! We welcome bug reports, feature suggestions, documentation improvements, and pull requests.

---

## 📜 Development Guidelines & Code Standards

To maintain LastXWave's performance, code quality, and privacy standards, all contributions must adhere to the following principles:

1. **Local-First & Privacy First:** Zero trackers, zero analytics, zero paid APIs, and zero mandatory cloud accounts.
2. **Android-Only Single Release APK (`:app`):** Do not add `:tv` or `:wear` modules. All code must compile cleanly under Next-Gen R8 Full Mode into a single optimized ~18 MB Release APK.
3. **Expressive Glass UI & Accessibility:**
   - Follow the **Material 3 Expressive + Selective Liquid Glass** design system.
   - Never apply container blur directly to text/icons.
   - Always honor `LocalReduceTransparency`, `LocalHighContrast`, and `LocalReducedMotion`.
   - Never use fixed rigid heights for text containers (`heightIn(min = ...)` for font-scaling safety).
4. **Truthful Audio Telemetry:** Never fake audio quality badges or placebo DSP controls.

---

## 🛠️ Setting Up the Development Environment

### Prerequisites

- **Android Studio** (2024.3+ or 2026.3+ preview)
- **JDK 21**
- **Android NDK** `28.2.13676358`
- **CMake** `3.22.1`

### Build Verification Commands

Before submitting a Pull Request, you MUST run and pass all release verification gates:

```bash
# 1. Compile Release Kotlin sources
./gradlew app:compileReleaseKotlin

# 2. Run unit test suite
./gradlew app:test

# 3. Assemble single Release APK
./gradlew app:assembleRelease
```

---

## 📝 Commit Convention

We use **Conventional Commits** for clear version history:

- `feat(audio): ...` — New audio engine or DSP feature
- `feat(ui): ...` — UI component or Expressive Glass refinement
- `fix(player): ...` — Bugfix in player or UI controls
- `refactor(settings): ...` — Code refactoring or restructuring
- `docs(repo): ...` — Documentation or asset updates
- `test(playback): ...` — Unit test additions or updates

---

## 📮 Submitting Pull Requests

1. Fork the repository and create your feature branch (`git checkout -b feature/my-cool-feature`).
2. Ensure all unit tests pass (`./gradlew app:test`).
3. Ensure `./gradlew app:assembleRelease` compiles cleanly.
4. Push to your branch and open a Pull Request against `main`.
5. Clearly describe the changes, motivation, and verification steps in the PR template.
