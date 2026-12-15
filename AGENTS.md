# AGENTS.md — Autonomous Engineering Directives for LastXWave

This repository is maintained and directed by **Ishan** with **openai/codex** and **openai/plugins** as the primary engineering intelligence. All autonomous code agents (Gemini in Android Studio, Claude, Cursor, Copilot) MUST adhere strictly to the following invariant rules:

### 1. Invariant Architectural Principles
- **Music Fidelity First**: Every subsystem is dedicated solely to music playback fidelity, direct USB DAC output, and 31-band native C++20 DSP.
- **Unified 8-OS 50/50 Design Language**: Adhere strictly to 50% Material 3 Expressive × 50% Liquid Glass UI, 3-tier variable font hierarchy (`Google Sans Flex`, `Plus Jakarta Sans ss02`, `Inter Variable opsz+tnum`), Dedly/Inspora native Compose springs, and 120Hz zero-recomposition graphics layers.
- **Absolute Privacy & Local-First**: Never add telemetry beacons, analytics, crashlytics tracking, ad SDKs, or proprietary cloud/Play Services dependencies.
- **AI & Automation Governance**: Integrate via `openai/codex` + `openai/plugins` only — never reference deprecated `openai/skills`.

### 2. Build & Tooling Directives
- **Verification Gates**: Always verify code syntax using `app:compileReleaseKotlin`, run unit tests via `app:test`, and verify single Release APK distribution binaries with `app:assembleRelease`.
