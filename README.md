# NFC Toggler

Android app that automatically toggles NFC off when a specific Bluetooth device connects, and back on when it disconnects.

Built to solve a specific problem: the wireless car charger doesn't charge the phone when NFC is enabled.

## How it works

1. Pick a paired Bluetooth device (e.g. your car speaker)
2. Enable the automation
3. When the phone connects to that device → NFC turns off
4. When it disconnects → NFC turns back on

A foreground service with a persistent notification keeps it running in the background. Survives reboots.

## Requirements

- Android 13+ (Pixel 7 Pro or similar)
- One-time ADB command to grant NFC toggle permission (see setup below)
- Not a Play Store app — sideload only

## Setup

### Build

```
./gradlew assembleDebug
```

APK will be at `app/build/outputs/apk/debug/app-debug.apk`.

Requires Java 17 and Android SDK with platform 34.

### Install

```
adb install app/build/outputs/apk/debug/app-debug.apk
```

### Grant NFC toggle permission (one-time)

Android doesn't let regular apps toggle NFC. This ADB command grants the necessary permission — it persists across reboots and app updates:

```
adb shell pm grant com.mcandea.nfctoggler android.permission.WRITE_SECURE_SETTINGS
```

### First launch

Open the app and grant the Bluetooth ("Nearby devices") and Notification permissions when prompted. Select your target device from the dropdown and flip the toggle.

## Technical details

- NFC toggling uses `NfcAdapter.enable()` / `disable()` via reflection (hidden APIs, requires `WRITE_SECURE_SETTINGS`)
- Bluetooth monitoring uses `ACL_CONNECTED` / `ACL_DISCONNECTED` broadcasts
- Foreground service type: `connectedDevice`
- Preserves NFC state — if NFC was already off before connecting, it won't force it on when disconnecting
- State machine to ignore duplicate Bluetooth events

## Limitations

- Hidden NFC APIs could break in future Android versions
- Aggressive battery optimization may kill the service — exempt the app in battery settings if needed
