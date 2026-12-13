# Security Policy & Privacy Architecture

## 🛡️ Supported Versions

LastXWave is maintained as a single-branch production project (`main`). Security fixes and patches are released directly via GitHub Releases.

| Version | Supported |
| :--- | :--- |
| `v2026.12` (Latest Release) | :white_check_mark: Yes |
| `< v2026.11` | :x: No (Please upgrade to latest) |

---

## 🔒 Privacy & Security Architecture

LastXWave is engineered with a **Strict Local-First Privacy Architecture**:

1. **Zero Telemetry / Zero Trackers:** LastXWave contains zero third-party analytics libraries, tracking pixels, crash reporters, or advertising SDKs.
2. **Local Data Isolation:** All user data (Room database, DataStore preferences, playlists, EQ presets, search history) is stored exclusively on your device.
3. **Privacy Link Sanitization:** Shared links (`?si=`, `utm_*`, `fbclid=`) can be stripped automatically before leaving your device.
4. **Transparent Open-Source Builds:** All Release APK binaries are built directly from open-source code via GitHub Actions CI.

---

## 📮 Reporting a Vulnerability

If you discover a security vulnerability or potential privacy issue in LastXWave, please report it responsibly:

1. **Do NOT open a public GitHub issue** for undisclosed security vulnerabilities.
2. Submit a private report via **GitHub Private Vulnerability Reporting** on the repository page: [`Specttre404/AnantaDhvani/security/advisories`](https://github.com/Specttre404/AnantaDhvani/security/advisories).
3. Include detailed steps to reproduce the issue, along with relevant environment details (Android version, device model).

We will acknowledge receipt of your report within 48 hours and work on a fix promptly.
