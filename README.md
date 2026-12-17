# GlobalMarket Pro

<p align="center">
  <img src="app/src/main/res/drawable/playstore_feature_banner_1790614204610.jpg" alt="GlobalMarket Pro Feature Banner" width="100%" />
</p>

<p align="center">
  <strong>Global Multi-Currency Sales Terminal, Inventory POS, Payout Ledger &amp; Stripe Payment Simulator for Android</strong>
</p>

<p align="center">
  <a href="https://github.com/jpaul8282/GlobalMarket-Prov2"><img src="https://img.shields.io/badge/Repository-GlobalMarket--Prov2-111827?style=for-the-badge&logo=github&logoColor=white" alt="GitHub Repository" /></a>
  <img src="https://img.shields.io/badge/Kotlin-2.4.21-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin 2.4.21" />
  <img src="https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white" alt="Jetpack Compose Material 3" />
  <img src="https://img.shields.io/badge/Target%20SDK-Android%2016%20(API%2036)-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="Target SDK API 36" />
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-MIT-F59E0B?style=for-the-badge" alt="MIT License" /></a>
</p>

---

## Table of Contents

- [Overview](#overview)
- [Core Capabilities](#core-capabilities)
- [Repository Structure](#repository-structure)
- [Technologies & Dependencies](#technologies--dependencies)
- [Prerequisites](#prerequisites)
- [Installation & Setup](#installation--setup)
- [Environment Configuration](#environment-configuration)
  - [1. `.env` & Secrets Configuration](#1-env--secrets-configuration)
  - [2. Firebase & Google Sign-In Setup](#2-firebase--google-sign-in-setup)
  - [3. APK / AAB Signing Configuration](#3-apk--aab-signing-configuration)
  - [4. Permissions & Network Security](#4-permissions--network-security)
- [Running, Building & Testing](#running-building--testing)
- [Additional Documentation](#additional-documentation)
- [License](#license)

---

## Overview

**GlobalMarket Pro** (`com.aistudio.globalmarketpro.mfxvqz`, namespace `com.example`, version `13.0`) is a Jetpack Compose Android application built around an MVVM architecture with Room local persistence and Firebase Cloud Firestore synchronization. It provides international merchants with a unified Point-of-Sale (POS) terminal, multi-currency payment simulation, Stripe PaymentSheet and payout workflows, camera-based barcode scanning, inventory management, owner payout tracking, and marketing campaign deep-link tools.

- **Source Repository**: [`https://github.com/jpaul8282/GlobalMarket-Prov2.git`](https://github.com/jpaul8282/GlobalMarket-Prov2.git)
- **Min SDK / Target SDK**: API 24 (Android 7.0) / API 36 (Android 16)
- **Maintainer**: Jurgen-Paul Westerveld (`westerveldjp@gmail.com`)

---

## Core Capabilities

| Module | Description | Primary Files |
|---|---|---|
| **Multi-Currency POS & FX Engine** | Supports **136 Stripe ISO-4217 currencies** with live USD FX lookup (`api.exchangerate-api.com`), offline fallback rates, and instant localization across **5 languages** (`English`, `Español`, `Français`, `Deutsch`, `中文`). | `CurrencyRepository.kt`, `ExchangeRateService.kt`, `StripeCurrencyCatalog.kt`, `RealTimeCurrencyConversionTool.kt` |
| **Stripe PaymentSheet & Terminal** | Native Stripe Android SDK `PaymentSheet` configuration with regional customer presets, PaymentIntent creation, simulated 3DS/SCA flows, and localized payment rails (`Card`, `SEPA`, `iDEAL`, `Konbini`, etc.). | `StripeTerminalCheckoutModal.kt`, `StripePaymentSheetConfigFactory.kt`, `StripeTerminalPaymentProcessor.kt`, `LocalizedPaymentSimulator.kt` |
| **Owner Payouts & Stripe Treasury** | Supports Bank Wire (SWIFT / SEPA Target2), PayPal, and Stripe Payouts (`standard` / `instant`), balance inspection, external account selection, payout cancellation, trend charts, and CSV/JSON/text exports. | `OwnerPayoutSectionView.kt`, `StripeDashboardScreen.kt`, `StripeLivePayoutCard.kt`, `PayoutDisbursementModal.kt`, `PayoutHistoryScreen.kt`, `StripePayoutService.kt` |
| **Barcode Scanner & Inventory** | Real-time camera scanning via CameraX + ML Kit Barcode Scanning, QR code generation with ZXing, product catalog management, stock decrements, and low-stock indicators. | `BarcodeScannerView.kt`, `QrCodeGenerator.kt`, `QrPaymentDialog.kt`, `InventoryProductEntity.kt`, `SalesTerminalDao.kt` |
| **Local Persistence (Room)** | Versioned SQLite storage (`version = 7`) across 8 entities covering transactions, audit logs, scanned items, POS inventory, terminal sales, and payout wire history. | `AppDatabase.kt`, `TransactionRepository.kt`, `*Entity.kt`, `*Dao.kt` |
| **Google Sign-In & Cloud Firestore Sync** | Passwordless Google authentication via Jetpack Credential Manager (`GetSignInWithGoogleOption`) synced to owner-scoped Firestore collections (`/users/{userId}/...`) protected by zero-trust security rules. | `AuthScreen.kt`, `FirestoreRepository.kt`, `firestore.rules`, `firebase-blueprint.json` |
| **Marketing Hub, Deep Links & Analytics** | Storefront web checkout modal, partner onboarding, promo link sharing, 30-day sales charts, CSV ledger export, and `glaba.pro` / `glaba://` deep-link routing. | `MainActivity.kt`, `GlabaWebCheckoutModal.kt`, `GlabaPartnerJoinModal.kt`, `SalesVolume30DayChart.kt`, `SalesCsvExporter.kt`, `SecurityThreatDefenseCenter.kt` |

---

## Repository Structure

```text
GlobalMarket-Prov2/
├── .env.example                           # Environment variable template read by Secrets Gradle Plugin
├── .gitignore                             # Git ignore rules (.env, build artifacts, caches)
├── build.gradle.kts                       # Root Gradle plugin declarations (apply false)
├── settings.gradle.kts                    # Project name ("GlobalMarket Pro") & repository setup
├── gradle.properties                      # JVM heap, parallel build, caching & KSP/Kotlin options
├── gradlew                                # Gradle Wrapper launch script (uses Gradle 9.3.1)
├── debug.keystore.base64                  # Base64-encoded shared debug keystore for local dev
├── metadata.json                          # AI Studio platform app name & capability metadata
├── firebase.json                          # Firebase rules target & local emulator host/port config
├── firebase-blueprint.json                # Schema definition for Firestore collections
├── firestore.rules                        # Owner-scoped zero-trust Firestore security rules
├── firestore.test.js                      # Node.js security rules test suite (@firebase/rules-unit-testing)
├── README.md                              # Project overview & setup documentation
├── SECURITY.md / CHANGELOG.md / LICENSE   # Security disclosure policy, changelog & MIT license
├── gradle/
│   ├── libs.versions.toml                 # Centralized Gradle Version Catalog (SDKs, libs, plugins)
│   └── wrapper/gradle-wrapper.properties  # Pinned Gradle 9.3.1 distribution URL
├── docs/                                  # Supplemental architecture, testing, security & store docs
│   ├── ARCHITECTURE.md
│   ├── TESTING.md
│   ├── SECURITY_CRYPTO.md
│   ├── PLAYSTORE_LISTING.md
│   └── PRIVACY_POLICY.md
└── app/
    ├── build.gradle.kts                   # Android app config, signing, Secrets & dependencies
    ├── google-services.json               # Firebase Android & OAuth client configuration
    ├── proguard-rules.pro                 # R8/ProGuard rules
    └── src/
        ├── main/
        │   ├── AndroidManifest.xml        # Permissions, deep links, backup & security config
        │   ├── res/
        │   │   ├── drawable/              # Launcher layers & Play Store showcase graphics
        │   │   ├── mipmap-*/              # Adaptive & legacy launcher icons
        │   │   ├── values/                # strings.xml, colors.xml, themes.xml
        │   │   └── xml/                   # network_security_config.xml, backup_rules.xml, file_paths.xml
        │   └── java/com/example/
        │       ├── MainActivity.kt        # Edge-to-edge entry point, deep links & Firebase Auth bootstrap
        │       ├── data/                  # Repositories, Room DB (8 entities/DAOs), Retrofit APIs & Stripe SDK helpers
        │       ├── ui/                    # Jetpack Compose screens, modals, charts & GlobalMarketViewModel
        │       ├── ui/theme/              # Material 3 Color.kt, Theme.kt & Type.kt
        │       └── util/                  # CurrencyUtils, QR generator, trend aggregators & CSV/Payout exporters
        ├── test/java/com/example/         # 19 JVM, Robolectric, Room DAO & Roborazzi UI test suites
        └── androidTest/java/com/example/  # Instrumented test template
```

### Key Package Highlights (`app/src/main/java/com/example/`)

- **`data/`** (28 files):
  - `AppDatabase.kt`, `TransactionRepository.kt`: Room database (`globalmarket_database`, schema v7) unifying `TransactionEntity`, `TransactionLogEntity`, `ScannedProductEntity`, `TransactionHistoryEntity`, `InventoryProductEntity`, `TerminalTransactionLogEntity`, `SalesTransactionEntity`, and `PayoutWireEntity`.
  - `FirestoreRepository.kt`: Real-time Firestore listener streams and CRUD operations for `users/{userId}`, `payout_settings`, `payouts`, and `transaction_logs`.
  - `StripePayoutService.kt`, `StripePaymentSheetConfigFactory.kt`, `StripeTerminalPaymentProcessor.kt`, `StripeCurrencyCatalog.kt`, `PaymentHandler.kt`: Stripe PaymentSheet configuration, PaymentIntent/Payout Retrofit clients, and 136-currency catalog.
  - `ExchangeRateService.kt`, `CurrencyRepository.kt`, `SecurityThreatModels.kt`: Live FX API client (`ExchangeRateClient`) and threat defense models.
- **`ui/`** (26 files + `theme/`):
  - `GlobalMarketViewModel.kt`: Central MVVM state container managing `StateFlow` streams across checkout, scanner, payouts, analytics, auth sync, and localization.
  - `AuthScreen.kt`: Google Sign-In UI and Jetpack `CredentialManager` helpers (`attemptAutoSignIn`, `signOutUser`).
  - `StripeDashboardScreen.kt`, `StripeLivePayoutCard.kt`, `StripeTerminalCheckoutModal.kt`, `StripePaymentSheetSection.kt`, `OwnerPayoutSectionView.kt`, `OwnerPayoutLiveView.kt`, `PayoutDisbursementModal.kt`, `PayoutHistoryScreen.kt`.
  - `BarcodeScannerView.kt`, `TransactionSummaryScreen.kt`, `TransactionDrillDownView.kt`, `SalesVolume30DayChart.kt`, `PayoutDailyTrendsChart.kt`, `SecurityThreatDefenseCenter.kt`.
- **`util/`** (6 files):
  - `CurrencyUtils.kt`, `QrCodeGenerator.kt`, `SalesCsvExporter.kt`, `PayoutHistoryExporter.kt`, `SalesVolumeAggregator.kt`, `PayoutTrendAggregator.kt`.

---

## Technologies & Dependencies

All dependency versions are managed centrally in `gradle/libs.versions.toml`:

| Category | Technologies & Versions |
|---|---|
| **Build Toolchain** | Gradle **9.3.1**, Android Gradle Plugin (AGP) **9.1.1**, Kotlin **2.4.21**, KSP **2.3.14**, Secrets Gradle Plugin **2.0.1**, Google Services Plugin **4.5.0**, Java **11** bytecode target |
| **UI & Lifecycle** | Jetpack Compose (BOM **2024.09.00**), Material Design 3, Material Icons Extended, Activity Compose **1.10.1**, Lifecycle Runtime / ViewModel / Runtime Compose **2.8.7**, Edge-to-Edge (`enableEdgeToEdge()`) |
| **Concurrency** | Kotlin Coroutines Core & Android **1.10.2**, `StateFlow`, `collectAsStateWithLifecycle()` |
| **Local Database** | AndroidX Room (`room-runtime`, `room-ktx`, KSP `room-compiler`) **2.7.0** |
| **Cloud & Auth** | Firebase BoM **34.15.0** (`firebase-firestore`, `firebase-auth`), AndroidX Credentials **1.5.0**, Google Identity (`googleid`) **1.1.1** |
| **Payments** | Stripe Android SDK (`com.stripe:stripe-android`) **23.26.0** |
| **Networking & JSON** | Retrofit **2.12.0**, Converter Moshi **2.12.0**, Moshi Kotlin & KSP Codegen **1.15.2**, OkHttp **4.10.0** + Logging Interceptor |
| **Camera & Barcodes** | CameraX (`camera-core`, `camera-camera2`, `camera-lifecycle`, `camera-view`) **1.5.0**, ML Kit Barcode Scanning **17.3.0**, ZXing Core **3.5.3** |
| **Testing** | JUnit **4.13.2**, Robolectric **4.16.1**, Roborazzi **1.59.0**, Compose UI Test JUnit4, Coroutines Test **1.10.2**, `@firebase/rules-unit-testing` |

---

## Prerequisites

1. **Android Studio**: Ladybug (2024.2.1) or newer (with Android SDK Command-line Tools).
2. **JDK**: **JDK 17 or JDK 21** installed and configured as your Gradle JDK (required by AGP 9.1.1 / Gradle 9.3.1; source/target compatibility is set to Java 11).
3. **Android SDK**:
   - `compileSdk`: **36** (Android 16)
   - `targetSdk`: **36**
   - `minSdk`: **24**
4. **Optional Tooling**:
   - **Node.js (v18+)** and **Firebase CLI** (`npm install -g firebase-tools`) to run local Firestore Security Rules tests (`firestore.test.js`).

---

## Installation & Setup

1. **Clone the repository**
   ```bash
   git clone https://github.com/jpaul8282/GlobalMarket-Prov2.git
   cd GlobalMarket-Prov2
   ```

2. **Prepare the local debug keystore (if not present)**
   The repository includes `debug.keystore.base64`. If `debug.keystore` does not already exist in the project root, decode it before building debug variants:
   ```bash
   base64 -d debug.keystore.base64 > debug.keystore
   ```

3. **Create `.env` from `.env.example`**
   ```bash
   cp .env.example .env
   ```
   Fill in your keys (details below). Never commit `.env` to version control (it is listed in `.gitignore`).

4. **Sync & index in Android Studio (optional)**
   Open the cloned directory in Android Studio and let Gradle sync using `gradle/wrapper/gradle-wrapper.properties` (Gradle `9.3.1`).

---

## Environment Configuration

### 1. `.env` & Secrets Configuration

`app/build.gradle.kts` uses the **Google Secrets Gradle Plugin** (`propertiesFileName = ".env"`, `defaultPropertiesFileName = ".env.example"`) to inject values into `BuildConfig` at compile time:

| Variable | Required For | Notes |
|---|---|---|
| `GEMINI_API_KEY` | Optional Gemini API placeholder | Included in `.env.example`; replace `MY_GEMINI_API_KEY` if enabling Gemini calls. |
| `STRIPE_PUBLISHABLE_KEY` | Stripe PaymentSheet & Terminal SDK (`pk_test_...` / `pk_live_...`) | Configures `PaymentConfiguration` on the client. |
| `STRIPE_SECRET_KEY` | Live Stripe Payouts & PaymentIntent calls in sandbox/dev (`sk_test_...` / `rk_...`) | Read via `BuildConfig.STRIPE_SECRET_KEY` in `StripePayoutService.kt`. |
| `STRIPE_CONNECTED_ACCOUNT_ID` | Optional Stripe Connect header (`acct_...`) | Passed in the `Stripe-Account` header when configured. |

Example `.env` for local sandbox development:

```dotenv
GEMINI_API_KEY=your_gemini_api_key
STRIPE_PUBLISHABLE_KEY=pk_test_your_publishable_key
STRIPE_SECRET_KEY=sk_test_your_test_secret_key
STRIPE_CONNECTED_ACCOUNT_ID=acct_optional_connect_id
```

> **Production Security Note:** Never ship a live `sk_live_*` Stripe secret key inside an Android APK/AAB. The imported repository reads `BuildConfig.STRIPE_SECRET_KEY` directly in `StripePayoutService.kt` for local sandbox/test prototyping; before production release, move secret-key API calls (creating `PaymentIntent`s, reading balances, and creating/canceling payouts) behind an authenticated backend server.

> **AI Studio Users:** Configure these keys in the **Secrets panel** in Google AI Studio rather than `local.properties` (do not create `local.properties` inside cloud containers where `ANDROID_SDK_ROOT` is pre-configured).

---

### 2. Firebase & Google Sign-In Setup

Firebase configuration is wired via `app/google-services.json` and `com.google.gms.google-services`:

- **Firebase Project ID**: `gen-lang-client-0100302620`
- **Firestore Database ID**: `ai-studio-android-globalma-349b7302-3ed8-4165-8bc5-231665b622fb` (configured in `firebase.json`)
- **Authentication**: Google Sign-In via Jetpack `CredentialManager` (`GetSignInWithGoogleOption` / `GetGoogleIdOption`).

If you connect your own Firebase project or sign with a new local keystore:

1. Obtain your debug/release SHA-1 and SHA-256 fingerprints:
   ```bash
   keytool -list -v -keystore debug.keystore -alias androiddebugkey -storepass android -keypass android
   ```
2. In the **Firebase Console**:
   - Enable **Authentication → Google** sign-in provider.
   - Register your Android app (`com.aistudio.globalmarketpro.mfxvqz`) and add the SHA-1/SHA-256 certificate hashes.
   - Download the updated `google-services.json` into `app/google-services.json`.
   - Provision Cloud Firestore and deploy `firestore.rules`:
     ```bash
     firebase deploy --only firestore:rules
     ```

---

### 3. APK / AAB Signing Configuration

`app/build.gradle.kts` defines two signing configurations:

- **`debugConfig`** (for `debug` builds): Uses `${rootDir}/debug.keystore` (`storePassword` / `keyPassword`: `android`, `keyAlias`: `androiddebugkey`).
- **`release`** (for `release` builds): Checks `KEYSTORE_PATH` (defaulting to `${rootDir}/my-upload-key.jks`), `STORE_PASSWORD`, `KEY_PASSWORD`, and `keyAlias = "upload"`.

To sign a release build with your upload keystore:

```bash
export KEYSTORE_PATH=/absolute/path/to/my-upload-key.jks
export STORE_PASSWORD=your_store_password
export KEY_PASSWORD=your_key_password
./gradlew :app:bundleRelease
```

---

### 4. Permissions & Network Security

- **Manifest Permissions** (`app/src/main/AndroidManifest.xml`):
  - `android.permission.INTERNET` & `android.permission.ACCESS_NETWORK_STATE` (install-time network access for FX rates, Stripe, and Firebase).
  - `android.permission.CAMERA` (`android:required="false"`, requested at runtime inside `BarcodeScannerView.kt`).
- **MITM Protection** (`app/src/main/res/xml/network_security_config.xml`):
  - Enforces `<base-config cleartextTrafficPermitted="false">` using system trust anchors so cleartext HTTP outbound calls are blocked at the socket layer.
- **Deep Links**:
  - `MainActivity` handles `https://glaba.pro`, `http://glaba.pro`, and `glaba://` URIs for storefront checkout and partner referral flows.

---

## Running, Building & Testing

### Build APKs & App Bundles

```bash
# Build Debug APK
./gradlew :app:assembleDebug

# Install Debug APK onto a connected device or emulator
./gradlew :app:installDebug

# Build Release APK / Android App Bundle (AAB)
./gradlew :app:assembleRelease
./gradlew :app:bundleRelease
```

### Run Automated Tests (JVM / Robolectric)

The test suite in `app/src/test/java/com/example/` includes **19 test files** covering Room DAOs, Stripe PaymentSheet configuration, live payout API flows, currency catalogs, CSV/payout exporters, charts, and Google Auth/Firestore sync:

```bash
# Run all local JVM & Robolectric unit tests
./gradlew :app:testDebugUnitTest
```

### Run Roborazzi Visual Regression Tests

```bash
# Verify UI screenshots against recorded baselines
./gradlew :app:verifyRoborazziDebug

# Re-record screenshot baselines after intentional UI changes
./gradlew :app:recordRoborazziDebug
```

### Run Static Analysis (Android Lint)

```bash
./gradlew :app:lintDebug
```

### Run Firestore Security Rules Tests (Local Emulator)

Make sure `@firebase/rules-unit-testing` is installed locally and run `firestore.test.js` against the Firestore emulator configured on `127.0.0.1:8085`:

```bash
npm install --no-save @firebase/rules-unit-testing firebase
firebase emulators:exec --only firestore "node --test firestore.test.js"
```

---

## Additional Documentation

| Document | Purpose |
|---|---|
| [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md) | MVVM data flow, Clean Minimalism theme & Room schema patterns |
| [`docs/TESTING.md`](docs/TESTING.md) | Automated testing, Roborazzi visual checks & static analysis guidelines |
| [`docs/SECURITY_CRYPTO.md`](docs/SECURITY_CRYPTO.md) | Transport security, cryptographic usage & export compliance |
| [`SECURITY.md`](SECURITY.md) | Supported versions, vulnerability reporting SLAs & MITM controls |
| [`docs/PLAYSTORE_LISTING.md`](docs/PLAYSTORE_LISTING.md) | Google Play Store metadata & graphic asset overview |
| [`docs/PRIVACY_POLICY.md`](docs/PRIVACY_POLICY.md) | Application privacy policy |
| [`CHANGELOG.md`](CHANGELOG.md) | Version changelog |
| [`CONTRIBUTING.md`](CONTRIBUTING.md) | Contribution & pull-request guidelines |

---

## License

This project is licensed under the **MIT License** — see [`LICENSE`](LICENSE) for details.
