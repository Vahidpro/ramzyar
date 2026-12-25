<div align="center">

# رمزیار — Ramzyar

**Smart, Ultra-Lightweight (~2.5 MB), 100% Offline Android OTP & Dynamic Bank Password (رمز پویا) Companion**

[![Android CI](https://github.com/Vahidpro/ramzyar/actions/workflows/ci.yml/badge.svg)](https://github.com/Vahidpro/ramzyar/actions/workflows/ci.yml)
[![Release APK](https://github.com/Vahidpro/ramzyar/actions/workflows/release.yml/badge.svg)](https://github.com/Vahidpro/ramzyar/releases/latest)
[![API](https://img.shields.io/badge/API-26%2B%20(Android%208--16)-0E7C66?style=flat&logo=android&logoColor=white)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.1.0-7F52FF?style=flat&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Privacy](https://img.shields.io/badge/Privacy-100%25%20Offline%20%7C%20No%20Internet-10B981?style=flat)](app/src/main/AndroidManifest.xml)
[![Tests](https://img.shields.io/badge/Unit%20Tests-62%20Passing-0E7C66?style=flat)](core/parser/src/test)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)

<br />

**[Download Latest APK](https://github.com/Vahidpro/ramzyar/releases/latest)** · **[What's New in v1.2](#-highlights)** · **[Screenshots](#-screenshots)** · **[Architecture](#-architecture)** · **[Build](#-building-locally)**

</div>

---

## Why Ramzyar?

When paying online or logging into an app, dynamic bank passwords (**رمز پویا**) and OTP codes often arrive in notifications that cannot be copied—forcing you to leave your payment page, open Messages or a messenger app, memorize the code, and switch back.

**Ramzyar** detects incoming OTPs from **SMS and app notifications** strictly on-device, displays a compact, borderless **frosted satin-glass floating card** right over your screen with the bank brand accent, transaction amount, anti-phishing risk warning, countdown bar, and a **right-thumb one-tap Copy pill**, then vanishes cleanly—never stealing keyboard focus and never touching the internet.

---

## Screenshots

<table>
  <tr>
    <td align="center" width="20%">
      <img src="docs/screenshots/overlay-compact-dark.png" alt="Compact Frosted Floating Overlay" width="210" />
      <br /><sub><b>Compact Floating Overlay</b></sub>
    </td>
    <td align="center" width="20%">
      <img src="docs/screenshots/home-borderless.png" alt="Borderless Home & History" width="210" />
      <br /><sub><b>Home & Recent OTPs</b></sub>
    </td>
    <td align="center" width="20%">
      <img src="docs/screenshots/settings-v12.png" alt="Settings & Security Controls" width="210" />
      <br /><sub><b>Anti-Phishing & Security</b></sub>
    </td>
    <td align="center" width="20%">
      <img src="docs/screenshots/rules-manager.png" alt="Custom Rules & Sources" width="210" />
      <br /><sub><b>Rules & Sources</b></sub>
    </td>
    <td align="center" width="20%">
      <img src="docs/screenshots/simulator-dark.png" alt="Theme & Built-in SMS Simulator" width="210" />
      <br /><sub><b>Theme & SMS Simulator</b></sub>
    </td>
  </tr>
</table>

---

## Highlights

- **Compact, Borderless Frosted Floating Overlay (Android 8–16 Safe)**
  - Hosted cleanly via `WindowContext` + `TYPE_APPLICATION_OVERLAY` (`FLAG_NOT_FOCUSABLE`)—zero background `ForegroundServiceStartNotAllowedException` crashes on Android 14/15/16.
  - Ultra-compact 2-row borderless layout with bank/service brand accents, **right-side Copy pill**, spring entrance, swipe-to-dismiss, live bottom progress hairline, and configurable screen position (**Top / Center / Bottom**).
  - Automatic **Heads-up Notification fallback** with a direct **Copy Code** button and Bidi-safe LTR digit isolation whenever overlay permission is off.

- **Anti-Phishing & High-Amount Security Guard**
  - Detects Iranian money-transfer keywords (`انتقال وجه`, `کارت‌به‌کارت`, `پایا`, `ساتنا`, `پل`, `حواله`) and normalizes Rial/Toman amounts against your configurable **Toman threshold** (presets `1M / 5M / 10M / 50M` or custom amount).
  - Shows a clear amber warning banner on high-risk transactions and **automatically disables Auto-Copy** so you consciously verify the amount before copying.

- **SMS + Notification OTP Reader (`NotificationListenerService`)**
  - Reads OTPs from **SMS** and curated apps (**Telegram, WhatsApp, Bale, Eitaa, Rubika, Soroush+, iGap, Gmail, Outlook, Google/Samsung Messages RCS, Discord**)—fully customizable in the app picker.
  - Cross-source **15-second deduplication** guarantees you never get double popups when both SMS and a messaging notification fire for the same code.

- **Custom Rules & Ignored Senders**
  - Create custom OTP rules in seconds with a simple form (service name, optional sender, keyword before code, digit length) or toggle **Advanced Regex mode**.
  - Mute noisy senders with one tap directly from any history card or manage them in **Rules & Sources**.

- **Quick Settings Tiles & Ultra-Light Home Widget**
  - Two native Android **Quick Settings Tiles**: **Ramzyar Pause/Resume** and **Copy Last OTP** in one tap from the status shade.
  - Pure `RemoteViews` **4×2 Home Screen Widget** (adds ~15 KB, keeping the full Release APK at **~2.5 MB**) with one-tap copy and optional history masking.

- **100% Offline & Privacy-First**
  - Requests **zero `INTERNET`** and **zero `PACKAGE_USAGE_STATS`** permissions—verified automatically in CI against every merged release manifest.
  - Optional **Biometric / Device PIN Lock** for app history (without ever delaying incoming payment overlays) + **Code Masking (`••••••`)** with one-tap eye reveal.
  - Marks copied codes with `ClipDescription.EXTRA_IS_SENSITIVE` (Android 13+) + **safe clipboard auto-clear** (only clears if clipboard still holds the copied OTP) + **Scheduled Quiet Hours** and Room history TTL auto-purge.

- **Refined Persian-First Material 3 UI**
  - Bundled **Estedad** font (`Regular`, `Medium`, `SemiBold`, `Bold`), Light & Dark themes, Material You Dynamic Color (Android 12+), and live **Persian (RTL) ↔ English (LTR)** switching.
  - Full Persian digits everywhere in Persian UI (`۴۸۲ ۹۱۶`, `۲۵۰,۰۰۰ ریال`, `۵۸ ثانیه`) while always copying clean ASCII digits (`482916`) to the clipboard for universal payment gateway compatibility.

---

## Architecture

Ramzyar follows **Clean Architecture + MVVM** across 5 lightweight Gradle modules:

```mermaid
flowchart TD
    SMS["SmsOtpReceiver\n(Multi-part PDU)"] --> FILTER["Ignored Senders Filter"]
    NOTIF_IN["NotificationOtpListenerService\n(Telegram, Gmail, Bale, Eitaa, RCS...)"] --> FILTER
    SIM["In-App Simulator"] --> FILTER

    FILTER --> PARSER[":core:parser (Pure Kotlin JVM)\nCustom Rules (P120) → Built-in Rules (63 Services)\n→ AmountExtractor → TransactionRiskAnalyzer"]
    PARSER --> DEDUP["15s Cross-Source Deduplication"]
    DEDUP --> COORD["OtpPresentationCoordinator"]

    COORD --> DB[":core:data\nRoom v2 (History + Rules + Ignored) + DataStore"]
    COORD --> WIDGET["RamzyarWidgetProvider (RemoteViews)"]
    COORD --> CLIP["ClipboardManagerHelper\n(EXTRA_IS_SENSITIVE + Safe Auto-Clear)"]
    COORD --> OVERLAY["OverlayWindowController\n(Top / Center / Bottom Frosted Overlay)"]
    OVERLAY -. fallback .-> NOTIF["OtpNotificationManager\n(Heads-up + Direct Copy Action)"]
```

| Module | Type | Responsibility |
|---|---|---|
| `:core:model` | Pure Kotlin JVM | Immutable domain models (`OtpMessage`, `OtpRiskLevel`, `OverlayPosition`, `CustomOtpRule`, `IgnoredSender`, `AppSettings`) & digit localization |
| `:core:parser` | Pure Kotlin JVM | 63-service catalog, custom rule adapter, false-positive filter, Rial/Toman amount & transfer risk analyzer (54 unit tests) |
| `:core:data` | Android Library | Room v2 (`MIGRATION_1_2`) with TTL purge & cross-source dedup, `RuleRepository`, DataStore settings, secure clipboard, SMS inbox scanner (7 unit tests) |
| `:core:designsystem` | Android Library | Borderless Material 3 Light/Dark/Dynamic theme, Estedad typography, reusable OTP & avatar components |
| `:app` | Android Application | SMS & Notification listeners, Quick Settings tiles, Home widget, Biometric lock, Rules manager, Home/Settings UI & Simulator |

---

## Automated Releases & Download

Every semantic version tag (`v*.*.*`) automatically runs all 61 unit tests, audits the merged release manifest for zero `INTERNET` and zero `PACKAGE_USAGE_STATS` permissions, builds a minified R8 APK (~2.5 MB), generates a `SHA-256` checksum, and publishes a GitHub Release via [`.github/workflows/release.yml`](.github/workflows/release.yml).

Download the latest APK directly from **[GitHub Releases](https://github.com/Vahidpro/ramzyar/releases/latest)**.

### Configuring Permanent Release Signing (Optional)

By default, automated release builds sign with a fallback key so published APKs are immediately installable. To sign releases with your permanent keystore, add these 4 repository secrets under **Settings → Secrets and variables → Actions**:

| Secret | Description |
|---|---|
| `KEYSTORE_BASE64` | Base64-encoded `.jks` / `.keystore` file (`base64 -w0 release.jks`) |
| `KEYSTORE_PASSWORD` | Keystore password |
| `KEY_ALIAS` | Key alias inside the keystore |
| `KEY_PASSWORD` | Key password |

---

## Building Locally

**Prerequisites:** JDK 17 and Android SDK (API 35).

```bash
# Clone the repository
git clone https://github.com/Vahidpro/ramzyar.git
cd ramzyar

# Run all 61 unit tests (:core:parser + :core:data)
./gradlew :core:parser:test :core:data:testDebugUnitTest

# Build debug APK
./gradlew :app:assembleDebug

# Build minified release APK (R8 + resource shrinking)
./gradlew :app:assembleRelease
```

---

## Tech Stack

- **Language:** Kotlin 2.1 + Coroutines & Flow
- **UI:** Jetpack Compose + Material 3 + Estedad Font + Navigation Compose + RemoteViews Widget
- **Security:** AndroidX Biometric + `EXTRA_IS_SENSITIVE` Clipboard + Offline-Only Manifest
- **DI & Data:** Hilt (KSP) + Room v2 (with explicit migrations) + Preferences DataStore
- **CI/CD:** GitHub Actions (CI Tests, Offline Privacy Audit, Automated Release APKs)

---

## License

Released under the [MIT License](LICENSE).
