# SG Football — Deployment Guide

## Prerequisites
- Firebase project `gen-lang-client-0131560575` provisioned with named Firestore DB (`ai-studio-android-sgfootba-e07448e6-908e-4f66-8cd1-435e836ca8d4`).
- `app/google-services.json` present for Android build (Firebase Auth, Firestore, FCM, AI Logic).
- Signing configs and `debug.keystore` preserved untouched in `app/build.gradle.kts`.

## Deploying Firestore Security Rules
Rules are deployed directly via AI Studio's Firebase rules deployment (`fax.DeployRules`), which resolves the named database automatically from `app/src/main/res/values/firebase_applet_config.xml`.

## Building Android APK / AAB
1. Sync/push the latest project changes to GitHub (via the AI Studio GitHub action) whenever rebuilding APKs via GitHub Actions so the APK matches the simulator.
2. Run local unit tests: `./gradlew :app:testDebugUnitTest --no-daemon`.
3. Build release/debug APK using the project's Gradle configuration (never create `local.properties`).

## Deploying Web / iPhone Safari PWA (`web-pwa/`)
1. Host the `web-pwa/` folder over **HTTPS**.
2. Confirm `web-pwa/firebase-config.js` points to the same Firebase project and named Firestore DB.
3. Verify `manifest.webmanifest` and `sw.js` (`sg-football-pwa-v7`) serve cleanly so existing devices automatically refresh stale cached shells.
4. For FCM push delivery on external Android builds or Web Push, ensure Firebase Cloud Messaging is enabled in Firebase Console and a backend trigger/Cloud Function sends push payloads to tokens saved in `users/{uid}/fcmTokens`.
