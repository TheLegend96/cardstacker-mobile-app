# CardStacker mobile app

A native Android (Jetpack Compose) card wallet designed for quick visual lookup and Picture-in-Picture (PiP) card-number entry across apps.

## Features
- **Tactile Card Stack**: Spring-animated vertical card deck with 3D flip reveal.
- **Picture-in-Picture (PiP) Reading Mode**: Float any flipped card over other apps with 2×2 chunked digits, expiry, CVV, and native PiP actions (`Hide/Show CVV`, `Copy number`, `Next card`).
- **Encrypted Local Storage**: Cards are stored locally using Android Keystore AES-GCM encryption, with optional biometric/device-PIN lock.
- **Offline Card OCR**: Scan card details on-device with ML Kit Text Recognition.

## Build & Run
```bash
./gradlew testDebugUnitTest assembleDebug
```
The debug APK is generated at `app/build/outputs/apk/debug/app-debug.apk`.
