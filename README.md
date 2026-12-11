# AIKO AI – Offline Android Voice Assistant

AIKO AI is an Android-only, offline-first multilingual voice assistant built with **Kotlin**, **Jetpack Compose (Material 3)**, **Room**, **DataStore**, **Android SpeechRecognizer**, **Android TextToSpeech**, and a **Foreground Microphone Service** (`API 24`–`API 36` / Android 7.0–16).

## Key Features
- **Always-Active Voice Service**: Start with **AI ON**, keep running across apps and when the screen turns off (using a renewable `PARTIAL_WAKE_LOCK` while active), pause/resume from the persistent notification, and stop anytime with **STOP AI**.
- **Offline-First AI Brain**: Built-in neural-symbolic conversational + intent engine (`OfflineAiEngine`) with session context, user-controlled Room local memory, and a GGUF validator + optional `libllama_jni.so` hook (`LlamaCppBridge`) for local `.gguf` quantized models.
- **Multilingual Support (13+ Languages)**: Nepali, English, Hindi, Japanese, Korean, Chinese, Arabic, French, German, Spanish, Portuguese, Bengali, Urdu, plus additional downloadable packs. Each language is marked **OFFLINE READY** only when Speech Recognition (ASR), AI Brain, and Voice Synthesis (TTS) are verified present.
- **Natural Female Voice**: Female voice discovery & curated profiles, crisp high-clarity speech (`1.20x` default speed, `1.06x` pitch), natural clause pauses, live preview, and instant barge-in interruption.
- **One-Time Phone Login & Admin Panel**: Sign in once with your phone number (remembered across app launches). Admin account (`9706844883`) unlocks with a 4-digit PIN (salted PBKDF2 hash stored locally; initial PIN configured via `ADMIN_PIN` in `.env`/AI Studio Secrets) and gets Lifetime Pro access.
- **Free Tier vs Rs. 980 Pro Package**: Free users get **Time/Date**, **Flashlight ON/OFF**, and **Open Apps**. Upgrading via the built-in **QR Code (Rs. 980)** + screenshot upload / Admin approval or phone-bound offline Pro key (`AIKO-XXXX-XXXX`) unlocks full offline AI chat, always-active background listening, and all phone controls.
- **Authorized Android Phone Control**: Open installed apps, toggle flashlight, set alarms, tell time/date, voice calculator, offline notes, adjust volume, open Wi-Fi/Bluetooth/Camera/System settings, control media playback, read notifications (only with Notification Listener permission), and initiate calls with explicit user confirmation.
- **Adaptive RAM Optimization (0.5 GB – 20 GB)**: Auto-selects between **Lite**, **Low RAM**, **Standard**, **Advanced**, and **Pro** modes.
  - *Minimum practical notes*: 0.5–1.5 GB RAM runs Lite Mode (built-in engine + system TTS); external 1B–8B quantized GGUF LLMs require 3–16+ GB RAM.

## Android 7–16 Compatibility & Honest Verification Matrix
| Android Version | API Level | Code & Manifest Support | Verification Notes |
|---|---|---|---|
| Android 7.0 – 10 | 24 – 29 | `minSdk = 24`, standard `startService`, `NotificationChannel` (26+), `FOREGROUND_SERVICE` (28+) | Executed & verified in Robolectric JVM tests (`sdk = [24, 26, 28, 29]`) |
| Android 11 – 13 | 30 – 33 | `<queries>` visibility (30+), `OnDeviceSpeechRecognizer` (31+), `POST_NOTIFICATIONS` (33+) | Verified via manifest/API-level guards, unit tests & Android Lint; physical device test recommended |
| Android 14 – 16 | 34 – 36 | `targetSdk = 36`, `FOREGROUND_SERVICE_MICROPHONE`, foreground-tap start, safe post-reboot resume notification | Verified via `compileSdk = 36` build, manifest checks & Android Lint; physical device test recommended |

> **Honest Hardware Limitation Note**: Continuous screen-off listening and wake-word responsiveness depend on device-specific OEM battery savers (Xiaomi MIUI, Samsung OneUI, Oppo ColorOS, etc.). Grant **Unrestricted Battery** in Battery Optimization settings for best screen-off continuity. Real microphone capture, TTS audio output, camera flash torch, and OEM lock-screen behavior should be tested on physical devices.

## Building the APK Locally & on Public GitHub Repos
1. Ensure **JDK 17** and **Android SDK (API 36)** are installed.
2. *(Optional)* Copy `.env.example` to `.env` (gitignored) and set `ADMIN_PIN=<4-digit-pin>` if you want a pre-seeded admin PIN baked into `BuildConfig.ADMIN_PIN`; otherwise the admin can set or update the 4-digit PIN directly on first login and inside the Admin Panel.
3. If `debug.keystore` does not exist yet (since it is gitignored for security), generate a local debug keystore:
   ```bash
   keytool -genkeypair -v -keystore debug.keystore -storepass android -alias androiddebugkey -keypass android -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Android Debug,O=Android,C=US"
   ```
4. Run unit & Robolectric tests across Android 7–16:
   ```bash
   ./gradlew :app:testDebugUnitTest
   ```
5. Build the Debug APK:
   ```bash
   ./gradlew :app:assembleDebug
   ```
   Output APK: `app/build/outputs/apk/debug/app-debug.apk`
6. Build a Release APK/AAB (provide `KEYSTORE_PATH`, `STORE_PASSWORD`, and `KEY_PASSWORD` environment variables):
   ```bash
   ./gradlew :app:assembleRelease
   ```

## GitHub Actions CI/CD
The included workflow `.github/workflows/android-ci.yml` automatically generates an ephemeral CI debug keystore, runs `:app:testDebugUnitTest`, `:app:lintDebug`, and `:app:assembleDebug`, and uploads the compiled APK artifact with zero secret configuration required.
