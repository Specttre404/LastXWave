# Security Policy & Algo-Proof Privacy Rig

## 🛡️ Supported Versions

LastXWave ships from one clean branch (`main`). Hardening patches and vibe-checked fixes land straight on `main` and drop via GitHub Releases.

| Version Line | Supported | Status & Guidance |
| :--- | :---: | :--- |
| **`v2.7.x`** | :white_check_mark: Yes | **Active Canary & Production Release Line** (Android 15 through Android 18 & Canary `minSdk = 35`, 16 KB ELF Page-Aligned, Ktor 3, Room 3, Haze 2.3.0, `libFLAC 1.5.0`, Native Biometric Vault, DoH/Proxy, Zero Snoops) |
| **`v2.5.x`** | :white_check_mark: Yes | Previous Release Line — upgrade to `v2.7.x` for BiometricPrompt vault lock, Ghost Mode, DoH/proxy & Slop Quarantine |
| `< v2.5.0` | :x: No | End of Life — upgrade to `v2.7.x` so you stay algo-proof |

---

## 🔒 Zero-Snoop, Touch-Grass Privacy Architecture

LastXWave is cooked with a **touch-grass local-first privacy rig** — zero fluff, zero shady beacons:

1. **Un-Alived Trackers & Zero Snoops:** Zero analytics SDKs, zero tracking pixels, zero crash-beacon phones-home, and zero ad networks.
2. **Local Encrypted Vault (Tink AEAD-256):** Optional BYOK keys stay locked on-device with Tink AEAD-256 encryption — never leaves your phone.
3. **`PrivacyAndAdShield` Firewall:** Built-in OkHttp & Coil 3 HTTP/3 interceptors ghost ad/snoop domains and scrub tracking junk (`?si=`, `utm_*`, `fbclid=`).
4. **Pure On-Device Isolation:** Crates, Room 3 database, EQ curves, search logs, and DataStore prefs stay strictly local — touch-grass offline by default.
5. **Secret-Scrubbed Crash Exports:** Diagnostic logs run through `PrivacyAndAdShield.redactSensitiveData` before display or sharing.
6. **Verified Supply Chain:** Release builds run through GitHub Actions CI under JDK 21 & NDK 31 with SLSA Provenance attestations and CycloneDX SBOM (`bom.json`).

---

## 📮 Reporting a Vulnerability

Spotted a bug or privacy leak? Help us ghost it safely:

1. **Do NOT drop an undisclosed exploit in a public GitHub issue.**
2. Send a private report through **GitHub Private Vulnerability Reporting**: [`Specttre404/LastXWave/security/advisories/new`](https://github.com/Specttre404/LastXWave/security/advisories/new).
3. Include clear repro steps, Android version, and device model.

We acknowledge reports within 48 hours and ship clean fixes fast.
