# Security Policy & Privacy Architecture

## 🛡️ Supported Versions

LastXWave is maintained as a single-branch production repository (`main`). Security updates and architectural hardening patches land directly on `main` and are published via GitHub Releases.

| Version Line | Supported | Status & Guidance |
| :--- | :---: | :--- |
| **`v2.0.x` (v2.0 / v2.0.1)** | :white_check_mark: Yes | **Active Canary & Production Release Line** (16 KB ELF Page-Aligned, Ktor 3, Room 3) |
| `< v1.8.0` / `v1.7.0` | :x: No | End of Life (Please upgrade to `v2.0` or newer) |

---

## 🔒 Privacy & Security Architecture

LastXWave is engineered with a **Strict Local-First Privacy Architecture**:

1. **Zero Telemetry / Zero Trackers:** LastXWave contains zero third-party analytics libraries, tracking pixels, crash reporters, or advertising SDKs.
2. **Local Encrypted Vault (Tink AEAD-256):** All optional user API credentials (Gemini, OpenAI, Claude, Ollama) are encrypted on-device using Google Tink AEAD-256 encryption.
3. **`PrivacyAndAdShield` Enforcement:** Built-in OkHttp & Coil 3 HTTP/3 network interceptors block ad & tracking domains locally and strip URL tracking parameters (`?si=`, `utm_*`, `fbclid=`).
4. **Local Data Isolation:** All user data (Room 3 SQLite database, DataStore preferences, playlists, EQ presets, search history) resides exclusively on your device.
5. **Crash Log Secret Redaction:** All diagnostic export routines pass through `PrivacyAndAdShield.redactSensitiveData` before display or file output.
6. **Supply-Chain Integrity:** Release APK binaries are generated automatically via GitHub Actions CI under JDK 21 and NDK 31, accompanied by SLSA Build Provenance attestations and CycloneDX Software Bill of Materials (`bom.json`).

---

## 📮 Reporting a Vulnerability

If you discover a security vulnerability or privacy concern in LastXWave, please report it responsibly:

1. **Do NOT open a public GitHub issue** for undisclosed security vulnerabilities.
2. Submit a private report via **GitHub Private Vulnerability Reporting**: [`Specttre404/LastXWave/security/advisories/new`](https://github.com/Specttre404/LastXWave/security/advisories/new).
3. Include clear steps to reproduce the issue, along with environment details (Android version, device model).

Reports are acknowledged within 48 hours and remediated promptly.
