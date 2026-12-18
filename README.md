<div align="center">

# 🎵 RVX Spotify

<img src="https://img.shields.io/badge/Spotify-1DB954?style=for-the-badge&logo=spotify&logoColor=white" alt="Spotify" />
<img src="https://img.shields.io/badge/Xposed-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="Xposed" />
<img src="https://img.shields.io/badge/Kotlin-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin" />
<img src="https://img.shields.io/badge/Java-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white" alt="Java" />

<br>

[![GitHub release](https://img.shields.io/github/v/release/akuncadangan130409-cyber/spo?style=flat-square&color=1DB954&label=Latest%20Release)](https://github.com/akuncadangan130409-cyber/spo/releases/latest)
[![GitHub downloads](https://img.shields.io/github/downloads/akuncadangan130409-cyber/spo/total?style=flat-square&color=blue&label=Downloads)](https://github.com/akuncadangan130409-cyber/spo/releases)
[![License: GPL v3](https://img.shields.io/badge/License-GPLv3-blue.svg?style=flat-square)](https://www.gnu.org/licenses/gpl-3.0)
[![GitHub stars](https://img.shields.io/github/stars/akuncadangan130409-cyber/spo?style=flat-square&color=yellow)](https://github.com/akuncadangan130409-cyber/spo/stargazers)

**An experimental Xposed/LSPosed module that changes selected Spotify client behavior.**

*It does not grant a Spotify subscription or guarantee that Spotify services will accept the modified client state.*

<br>

[📥 Download Latest](#-download) • [✨ Features](#-features) • [📦 Installation](#-installation) • [🔧 Domain Discovery](#-dns-domain-discovery-mode) • [❓ FAQ](#-faq)

</div>

---

## 📌 About

> [!IMPORTANT]
> - This is **NOT** an official ReVanced project — do not ask ReVanced developers for help.
> - **Root access** (Magisk/KernelSU) with **LSPosed** is strictly **required**.

This is a fork of the original [chsbuffer/ReVancedXposed_Spotify](https://github.com/chsbuffer/ReVancedXposed_Spotify), which was archived and is now read-only.

**Current scope:**
- Experimental client-side product-state and UI overrides
- Best-effort suppression of selected ad surfaces and hosts
- Removal of `si` and `utm_source` parameters from selected shared links
- Spotify internals and fingerprints can change without notice; compatibility is not guaranteed

All credit for the original implementation goes to the original author and contributors. This fork remains licensed under **GPL-3.0**.

---

## ✨ Features

| Feature | Status | Description |
|---------|--------|-------------|
| 🧪 **Client behavior overrides** | Experimental | Changes selected local account attributes and UI behavior; server-side entitlement is unchanged |
| 🧪 **Ad suppression** | Best effort | Hooks selected Spotify models, ad UI classes, and a short list of ad-named hosts; not exhaustive |
| 🔗 **Share links** | Limited | Removes only `si` and `utm_source` from selected share paths |
| 🧪 **Widget integration** | Experimental | Hooks Spotify's app-widget permission check; device and launcher behavior may vary |

### Ad suppression limitations

This module uses version-sensitive Spotify hooks and a short list of ad-named hosts. The host list is not a verified inventory, and Spotify can serve ads through endpoints that also carry other traffic. Blocking may be incomplete or may affect Spotify features. The module cannot promise an ad-free experience.

The premium-related code changes values returned to local Spotify code. It does not create a paid entitlement, and this repository has no access to Spotify's server-side decisions. Spotify may reject requests, change behavior, or invalidate a session. There is no session-protection or logout-prevention feature.

---

## 📥 Download

| Build | Link |
|-------|------|
| **Latest Release** | [![Download](https://img.shields.io/github/v/release/akuncadangan130409-cyber/spo?style=for-the-badge&color=1DB954&label=Download)](https://github.com/akuncadangan130409-cyber/spo/releases/latest) |

> [!NOTE]
> Releases now use a stable package ID and repository signing key so later signed releases can update the same installation. APKs signed with another key cannot update it. Builds made before the stable ID was introduced install as separate apps.

---

## 📦 Installation

### Prerequisites
- Rooted Android device (Magisk or KernelSU)
- [LSPosed](https://github.com/LSPosed/LSPosed) framework installed
- Spotify app installed from Play Store or APK

### Steps
1. Download the latest release APK from [Releases](https://github.com/akuncadangan130409-cyber/spo/releases/latest)
2. Install the APK on your device
3. Open **LSPosed Manager** → **Modules**
4. Enable **RVX Spotify** and select **Spotify** as the target app
5. Force stop Spotify and reopen it
6. Test the module on your device; hook compatibility depends on the Spotify version 🎵

---

## 🔧 DNS Domain Discovery Mode

Spotify may change their ad-serving domains over time. The module includes a built-in **Domain Discovery Mode** to help you find new domains:

<details>
<summary><b>📖 Click to expand — How to discover new ad domains</b></summary>

<br>

1. Open `InterceptAds.kt` and set:
   ```kotlin
   private const val DNS_DISCOVERY_MODE = true
   ```
2. Rebuild and install:
   ```bash
   ./gradlew :app:assembleUniversalRelease
   ```
3. Play Spotify for a few minutes
4. Capture the domain log:
   ```bash
   adb logcat -s AD_DIAG | grep "DNS_LOG"
   ```
5. Review the output:
   ```
   DNS_LOG: ✓ ALLOWED  api-partner.spotify.com
   DNS_LOG: ★ BLOCKED  ads.spotify.com → 127.0.0.1
   DNS_LOG: ✓ PATH_ALLOWED  regional-spclient.spotify.com/v1/playlist
   ```
6. Verify each host is dedicated to ad delivery; names such as analytics, logging, crash reporting, and general Spotify media hosts can carry unrelated traffic.
7. Only add a host after confirming its effect on a test device and update the limitation notes if the block affects non-ad features.
8. Set `DNS_DISCOVERY_MODE = false` and rebuild for daily use

**💡 Tip:** Save to file for easier review:
```bash
adb logcat -s AD_DIAG | grep "DNS_LOG" > ~/spotify_domains.txt
```

</details>

---

## 🛡️ Currently Blocked Domains

<details>
<summary><b>Current best-effort host list</b></summary>

<br>

The list is intentionally limited to hosts whose names identify ad delivery. Their current use is not guaranteed, and each may stop working or affect unrelated features.

| Host | Intended category |
|------|-------------------|
| `ads.spotify.com` | Spotify ads |
| `adstats.spotify.com` | Spotify ad statistics |
| `adeventtracker.spotify.com` | Spotify ad events |
| `sponsored-recommendations.spotify.com` | Sponsored recommendations |
| `pagead2.googlesyndication.com` | Google ads |
| `bs.serving-sys.com` | Third-party ad serving |
| `bounceexchange.com` | Third-party ad serving |

</details>

---

## ❓ FAQ

<details>
<summary><b>Will this get my account banned?</b></summary>

> No. The module changes values returned to Spotify's local client code. It cannot guarantee whether later client requests reflect those values, and it cannot predict Spotify's account or service decisions. Use at your own risk.
</details>

<details>
<summary><b>Why not just set ads=FALSE?</b></summary>

> This module does not claim to set an `ads` attribute or prevent forced logouts. Spotify controls server-side entitlements and session validity.
</details>

<details>
<summary><b>Ads are showing again after a Spotify update?</b></summary>

> Spotify may introduce new ad-serving domains. Use the built-in [Domain Discovery Mode](#-dns-domain-discovery-mode) to identify and block them.
</details>

<details>
<summary><b>Does this work without root?</b></summary>

> No. This is an Xposed/LSPosed module and requires root access (Magisk or KernelSU).
</details>

---

## 🏗️ Building from Source

```bash
# Clone the repository
git clone https://github.com/akuncadangan130409-cyber/spo.git
cd spo

# Build release APK locally (uses the debug signing key unless signing env vars are set)
./gradlew :app:assembleUniversalRelease

# Output: app/build/outputs/apk/universal/release/
# GitHub releases use the repository's private PKCS#12 signing key.
```

---

## ⭐ Credits

| Project | Contribution |
|---------|-------------|
| [chsbuffer/ReVancedXposed_Spotify](https://github.com/chsbuffer/ReVancedXposed_Spotify) | Original implementation — all foundational credit |
| [DexKit](https://luckypray.org/DexKit/en/) | High-performance dex runtime parsing library |
| [ReVanced](https://revanced.app) | Continuing the legacy of Vanced |
| [AdGuard DNS](https://adguard-dns.io) | Inspiration for DNS-level ad blocking approach |

---

<div align="center">

**If this module helps you, consider giving it a ⭐**

[![Star History Chart](https://api.star-history.com/svg?repos=akuncadangan130409-cyber/spo&type=Date)](https://star-history.com/#akuncadangan130409-cyber/spo&Date)

</div>
