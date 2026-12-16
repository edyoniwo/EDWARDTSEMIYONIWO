# CampusCore — Enterprise School Management System

**Founder, Central Administrator & Lead Engineer:** EDWARD TSEMI YONIWO

CampusCore is a production-ready Android (Kotlin + Jetpack Compose + Material 3) school management platform engineered to adapt seamlessly across **phones, foldables, tablets, Chromebooks, and desktop computers**, with cross-platform REST API specs for **iOS (SwiftUI)** and Web clients.

## Core Modules
1. **Academic Operations**: Student roster management (GPA, attendance %, honors, device tagging) and live course timetable / attendance tracking.
2. **Tuition & Payment Ledger**: Institutional invoices (`PENDING`, `PARTIAL`, `PAID`, `VOID`), cryptographic HMAC-SHA256 receipt signing, and terminal state immutability enforced by Firestore Security Rules.
3. **Cross-Platform REST API Gateway**: SHA-256 scoped API key issuance (`cc_live_...`), permanent revocation, live TLS 1.3 + OIDC JWKS endpoint probe, and copy-ready cURL & iOS SwiftUI snippets.
4. **CyberShield Zero-Trust Defense**: Hardware `AndroidKeyStore` HMAC vault, `FLAG_SECURE` screen-capture lock, SQLi/NoSQL/XSS/Path Traversal firewall, anti-replay timestamp + nonce guard, token-bucket rate limiter, device integrity posture auditor, and append-only audit logs.
5. **Multi-Language AI Translator**: Powered by Firebase AI Logic (`Firebase.ai` + App Check), supporting 18+ global languages with CyberShield pre-screening and streaming translation output.

---

## Run Immediately on Your Computer

### 1. Export / Download
- **ZIP Export**: Use **Download / Export ZIP** from the AI Studio settings menu, then extract the folder on your computer.
- **GitHub Sync**: Or push directly to your GitHub repository and run `git clone <your-repo-url>`.

### 2. Prerequisites on Your Computer
- **Android Studio** (Meerkat / Ladybug or newer) with **JDK 11+** (or JDK 17/21).
- **Android SDK 36** (automatically installed or prompted by Android Studio).

### 3. Open & Run (Android Studio or CLI)
```bash
# Option A: Build Debug APK
./gradlew assembleDebug

# Option B: Run local JVM + Robolectric Unit Tests
./gradlew :app:testDebugUnitTest

# Option C: Install on a connected phone, tablet, or desktop/tablet emulator
./gradlew installDebug
```
To test **Phones, Tablets, and Desktop/Resizable windows**, create Virtual Devices in Android Studio's **Device Manager** (Phone, Pixel Tablet, and Resizable / Desktop AVD) and click **Run**.

---

## Online & Offline Operations Guide

### Online Mode (Multi-Device Cloud Sync)
- Sign in using Google Sign-In (`CredentialManager`) on your phone, tablet, or computer.
- Records sync in real time to your isolated Firebase Firestore database (`ai-studio-android-campusco-a9903e8e-f29e-4269-be51-b0fe2b3624a5`) secured by zero-trust owner rules (`firestore.rules`).

### Offline Mode (Zero-Loss Local Cache)
1. **First Sign-In Online**: Sign in once with internet active so OIDC credentials and initial campus records cache on device disk (`PersistentCacheSettings`).
2. **Go Offline**: Enable Airplane Mode or disconnect Wi-Fi. The top status pill switches automatically to **Offline Cache**.
3. **Continue Working**: Enroll students, adjust attendance, issue/settle tuition invoices, and inspect security posture offline.
4. **Automatic Re-Sync**: Reconnect to Wi-Fi/cellular—all queued mutations sync automatically across devices. *(Note: Cloud AI translation requires an active internet connection.)*

---

## Admin & Security Controls (`firestore.rules` & App Check)
- Only the signed-in Google Administrator (`request.auth.uid == userId`) can read or write records under `users/{userId}/...`.
- Settled/Voided invoices (`PAID`, `VOID`), revoked API keys (`REVOKED`), and `security_events` audit logs are locked against tampering at the database rule layer.
- For release builds, replace the `recaptcha_site_key` and `release` keystore environment variables (`KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD`) in your CI/CD or computer build environment.
