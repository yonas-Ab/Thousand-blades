# KiloBlade

An offline-first Android app simulating **1,000 neon cyberpunk holo-blades** controlled in real time by on-device **MediaPipe hand tracking** and multi-touch fallback, with automatic **dual-screen TV casting** (`DisplayManager` + `Presentation`).

## Key Features

- **100% Offline Hand Tracking**: Bundles `app/src/main/assets/hand_landmarker.task` directly in the APK with `noCompress += "task"` and GPU/CPU automatic fallback.
- **Full-Screen Solo Control**: When not connected to a TV, hand tracking runs **headlessly in the background** by default so the entire screen stays pure glowing blades. Toggle the PiP camera preview, bottom formation bar, hand anchor nodes, and FPS telemetry anytime from the top bar or Settings.
- **Dual-Screen TV Casting**: Connect via Wireless Display (Miracast / Smart View), HDMI, or USB-C to automatically project the clean blade arena onto your TV while your phone transforms into a live camera tracking deck + touch aim pad.
- **7 Morphable Structures + Finger-Gun Aim**: Lotus Halo, Aegis Dome, Blade Vortex, Spear Volley, Razor Wall, Energy Spheres (twin spheres with two hands), Colossal Greatsword (all 1,000 micro-blades fused), and Finger-Gun pointing with thumb-flick barrages.

## Building on GitHub Actions

This repository includes `.github/workflows/android-build.yml` and all required Gradle wrapper/version catalog files (`gradlew`, `gradle/wrapper/*`, `gradle/libs.versions.toml`, `build.gradle.kts`, `settings.gradle.kts`, `gradle.properties`).

1. Push to `main` (or run **Actions -> Android Build (KiloBlade) -> Run workflow**).
2. Download **`KiloBlade-debug-apk`** from the workflow run artifacts.
3. No extra GitHub secrets are required for debug builds (`debug.keystore.base64` is decoded automatically, with a `keytool` fallback).

### Optional Signed Release Build

To build a signed release APK from **Actions -> Run workflow**, add these repository secrets:
- `KEYSTORE_BASE64` — base64-encoded contents of your upload `.jks` keystore (`alias: upload`)
- `STORE_PASSWORD`
- `KEY_PASSWORD`

## Building Locally

```bash
chmod +x gradlew
./gradlew :app:assembleDebug
```

Requirements: **JDK 17+**, Android SDK, and `debug.keystore` (generated automatically if you decode `debug.keystore.base64`).
