# Security Policy & Algo-Proof Privacy Rig

## Supported Versions

LastXWave runs straight from `main` on Canary / Nightly / Dev toolchains, built with **Antigravity**. Hardening patches land directly on `main` and ship through GitHub Releases with APK Signature v2 + v3 (`CN=Android Debug` hard-rejected by CI).

| Version Line | Supported | Status & Guidance |
| :--- | :---: | :--- |
| **`v2.8.x`** | Yes | **Active Canary & Production Release Line** — Android 15 through Android 18 & Android Canary (`minSdk = 35`, `compileSdk = 37.2`, `16 KB` ELF `0x4000`, `SafeColorSpaceGradients`, AES-256-GCM `.lxw` vault, Sovereign Offline Kill-Switch, DoH/Proxy, `BiometricPrompt` lock) |
| **`v2.7.x`** | Partial | Upgrade to `v2.8.x` for ColorSpace crash rescue, R8 Full Mode keep hardening, `.lxw` encrypted backup vault, and Sovereign Offline Kill-Switch |
| `< v2.7.0` | No | End of Life — jump to `v2.8.x` to stay algo-proof |

---

## Zero-Snoop, Touch-Grass Privacy Posture

1. **Un-Alived Trackers:** Zero analytics SDKs, zero ad beacons, zero crash-telemetry phones-home, zero cloud AI SDKs.
2. **Sovereign Offline Kill-Switch:** Flipping the switch blocks outbound OkHttp, Ktor, Coil, InnerTube, LRCLIB, and Cover Art requests synchronously inside `SovereignOfflineInterceptor`.
3. **Encrypted Vaults (Tink AEAD-256 + AES-256-GCM `.lxw`):** BYOK keys and DataStore secrets stay wrapped in Tink AEAD-256 on-device; full backups export through passphrase-derived AES-256-GCM `.lxw` archives.
4. **Native Android 15 `BiometricPrompt` Lock:** Locks app launch, pinned crates, and API keys without third-party auth SDKs.
5. **Network Shield & Secret Redaction:** `PrivacyAndAdShield` ghosts ad/snoop hosts, scrubs tracking params (`?si=`, `utm_*`, `fbclid=`, `gclid=`), runs pure-OkHttp RFC 8484 DoH & HTTP/SOCKS5 proxies, and scrubs secrets before diagnostic exports.
6. **Verified Supply Chain:** GitHub Actions CI builds under JDK 21 & NDK `31.0.16996043`, rejects `CN=Android Debug`, outputs CycloneDX SBOM (`bom.json`), and attaches SLSA Build Provenance attestations.

---

## Reporting a Vulnerability

Spotted a leak or exploit? Do not post it publicly:

1. Submit privately via **GitHub Private Vulnerability Reporting**: [`Specttre404/LastXWave/security/advisories/new`](https://github.com/Specttre404/LastXWave/security/advisories/new).
2. Include repro steps, Android build (Android 15–18 / Canary), and device model.
3. Maintainer response target: within 48 hours.
