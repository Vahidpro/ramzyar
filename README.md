<div align="center">

# رمزیار — Ramzyar

**Smart, Lightweight, 100% Offline Android OTP & Dynamic Bank Password (رمز پویا) Overlay**

[![Android CI](https://github.com/Vahidpro/ramzyar/actions/workflows/ci.yml/badge.svg)](https://github.com/Vahidpro/ramzyar/actions/workflows/ci.yml)
[![Release APK](https://github.com/Vahidpro/ramzyar/actions/workflows/release.yml/badge.svg)](https://github.com/Vahidpro/ramzyar/releases/latest)
[![API](https://img.shields.io/badge/API-26%2B%20(Android%208--15)-0E7C66?style=flat&logo=android&logoColor=white)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.1.0-7F52FF?style=flat&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Offline](https://img.shields.io/badge/Privacy-100%25%20Offline%20%7C%20No%20Internet-10B981?style=flat)](app/src/main/AndroidManifest.xml)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)

<br />

**[Download Latest APK](https://github.com/Vahidpro/ramzyar/releases/latest)** · **[Features](#-features)** · **[Screenshots](#-screenshots)** · **[Architecture](#-architecture)** · **[Build](#-building-locally)**

</div>

---

## Why Ramzyar?

When paying online or signing into an app, dynamic bank passwords (**رمز پویا**) and SMS OTPs often arrive in notifications that cannot be copied—forcing you to leave your payment page, open Messages, memorize or select the code, and jump back.

**Ramzyar** detects incoming OTP SMS messages instantly on-device, displays a sleek **floating Material 3 card** right over your current screen with the bank name, transaction amount, countdown timer, and a **one-tap Copy button**, then disappears cleanly—without ever stealing keyboard focus or touching the internet.

---

## Screenshots

<table>
  <tr>
    <td align="center" width="20%">
      <img src="docs/screenshots/overlay-mellat-fa.png" alt="Floating Overlay - Bank Mellat" width="210" />
      <br /><sub><b>Floating Overlay (Mellat)</b></sub>
    </td>
    <td align="center" width="20%">
      <img src="docs/screenshots/overlay-blubank-dark.png" alt="Floating Overlay - BluBank Dark" width="210" />
      <br /><sub><b>Dark Overlay (BluBank)</b></sub>
    </td>
    <td align="center" width="20%">
      <img src="docs/screenshots/home-light.png" alt="Home Screen Light" width="210" />
      <br /><sub><b>Home (Light)</b></sub>
    </td>
    <td align="center" width="20%">
      <img src="docs/screenshots/settings-dark-fa.png" alt="Settings Dark" width="210" />
      <br /><sub><b>Settings (Dark)</b></sub>
    </td>
    <td align="center" width="20%">
      <img src="docs/screenshots/notification-fallback-fa.png" alt="Notification Fallback" width="210" />
      <br /><sub><b>Notification Fallback</b></sub>
    </td>
  </tr>
</table>

---

## Features

- **Instant Floating Overlay Card (Android 15 Safe)**
  - Uses `WindowContext` + `WindowManager` (`TYPE_APPLICATION_OVERLAY` with `FLAG_NOT_FOCUSABLE`)—zero background `ForegroundServiceStartNotAllowedException` crashes on Android 14/15 and never interrupts your keyboard.
  - Spring entrance animation, upward or horizontal swipe-to-dismiss, live countdown progress bar, haptic copy feedback, and smooth auto-dismiss after copying.
  - Automatic **Heads-up Notification fallback** with a direct **Copy Code** action button whenever overlay permission is disabled.

- **Bilingual Smart OTP Parsing Engine (`:core:parser`)**
  - Recognizes **63+ Iranian banks, neobanks, local platforms, and global services** (Mellat, Melli, Saman, Pasargad, BluBank, Tejarat, Saderat, Sepah, Keshavarzi, Resalat, Shahr, Ayandeh, Wepod, Digikala, Snapp, Divar, Bale, Nobitex, Google, Telegram, GitHub, WhatsApp, WebOTP, etc.) including Iranian card BIN fallback.
  - Extracts **transaction amounts** (`مبلغ: ۲۵۰,۰۰۰ ریال`) alongside dynamic bank passwords so you can verify the payment amount at a glance.
  - Filters out false positives: bank debit/credit receipts without OTP keywords, promotional SMSs, card numbers, IBANs, dates, timestamps, phone numbers, and tracking codes.
  - Extensible priority-ordered `OtpParserRule` pipeline ready for custom user rules.

- **100% Offline & Privacy-First**
  - Requests **zero `INTERNET` permission**—verified automatically in CI against the merged release manifest.
  - Marks copied codes with `ClipDescription.EXTRA_IS_SENSITIVE` (Android 13+) so OTPs never leak into system clipboard previews.
  - Safe **auto-clear clipboard**: clears the clipboard after a configurable timeout only if it still holds the copied OTP.
  - Local Room history with configurable auto-purge TTL (**Off / 15m / 1h / 24h**) and instant Clear All.

- **Refined Persian-First Material 3 Design**
  - Bundled **Estedad** typography (`Regular`, `Medium`, `SemiBold`, `Bold`), Light & Dark themes, and optional **Material You Dynamic Color** (Android 12+).
  - **Full Persian digits everywhere** in Persian mode (`۴۸۲ ۹۱۶`, `۲۵۰,۰۰۰ ریال`, `۵۸ ثانیه`) while always copying clean ASCII digits (`482916`) to the clipboard for universal payment gateway compatibility.
  - Live **Persian (RTL) ↔ English (LTR)** language switching and a built-in **SMS Parser & Overlay Simulator** inside Settings.

---

## Architecture

Ramzyar follows **Clean Architecture + MVVM** across 5 lightweight Gradle modules with strict dependency boundaries:

```mermaid
flowchart TD
    SMS["SmsOtpReceiver\n(Multi-part PDU)"] --> SRC["OtpSource Abstraction\n(Extensible for Notifications)"]
    INBOX["SmsInboxScanner\n(Last 10 min)"] --> SRC
    SIM["In-App Simulator"] --> SRC

    SRC --> PARSER[":core:parser (Pure Kotlin JVM)\nDigitNormalizer → FalsePositiveFilter →\nOtpParserRule Pipeline → ServiceCatalog"]
    PARSER --> COORD["OtpPresentationCoordinator"]

    COORD --> DB[":core:data\nRoom (TTL Auto-Purge) + DataStore"]
    COORD --> CLIP["ClipboardManagerHelper\n(EXTRA_IS_SENSITIVE + Safe Auto-Clear)"]
    COORD --> OVERLAY["OverlayWindowController\n(WindowContext Compose Overlay)"]
    OVERLAY -. fallback .-> NOTIF["OtpNotificationManager\n(Heads-up + Direct Copy Action)"]
```

| Module | Type | Responsibility |
|---|---|---|
| `:core:model` | Pure Kotlin JVM | Immutable domain models (`OtpMessage`, `ServiceInfo`, `AppSettings`) & digit localization |
| `:core:parser` | Pure Kotlin JVM | Bilingual OTP extraction rules, 63-service catalog, false-positive filters, amount extractor (35 unit tests) |
| `:core:data` | Android Library | Room DB with TTL purge & deduplication, DataStore settings, secure clipboard, SMS inbox scanner, Hilt DI |
| `:core:designsystem` | Android Library | Material 3 Light/Dark/Dynamic theme, Estedad typography, reusable OTP & status components |
| `:app` | Android Application | SMS receiver, Android 15-safe Compose overlay, notification fallback, Home, Settings & Simulator UI |

---

## Automated Releases & Download

Every semantic version tag (`v*.*.*`) automatically runs all unit tests, audits the merged manifest for zero `INTERNET` permission, builds a minified R8 APK, generates a SHA-256 checksum, and publishes a GitHub Release via [`.github/workflows/release.yml`](.github/workflows/release.yml).

Download the latest APK directly from **[GitHub Releases](https://github.com/Vahidpro/ramzyar/releases/latest)**.

### Configuring Permanent Release Signing (Optional)

By default, release builds sign with a fallback key so automated APKs are immediately installable. To sign releases with your permanent keystore, add these 4 repository secrets under **Settings → Secrets and variables → Actions**:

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

# Run all unit tests (:core:parser + :core:data)
./gradlew :core:parser:test :core:data:testDebugUnitTest

# Build debug APK
./gradlew :app:assembleDebug

# Build minified release APK (R8 + resource shrinking)
./gradlew :app:assembleRelease
```

---

## Tech Stack

- **Language:** Kotlin 2.1 + Coroutines & Flow
- **UI:** Jetpack Compose + Material 3 + Estedad Font + Navigation Compose
- **DI:** Hilt (KSP)
- **Persistence:** Room + Preferences DataStore
- **CI/CD:** GitHub Actions (CI Tests, Offline Privacy Audit, Automated Release APKs)

---

## License

Released under the [MIT License](LICENSE).
