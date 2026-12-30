# 1Hora Connect

Android companion app for the 1Hora AUT212 earbuds.

## Implemented in this branch

- Kotlin + Jetpack Compose Android project scaffold.
- HFP profile connection monitoring through the public Android Bluetooth API.
- HFP battery event receiver for the Apple-defined `+IPHONEACCEV` command observed in the AUT212 HCI captures.
- Payload parser using AOSP's conversion: raw indicator 0..9 maps to 10..100%.
- Unit tests for valid, malformed and boundary battery payloads.
- Documentation of observed BR/EDR profiles, AVRCP key codes, battery protocol and current reverse-engineering limits.

## Validation status

The captures prove that the AUT212 sends `+IPHONEACCEV=1,1,<value>` over HFP. The app listens for Android's public `BluetoothHeadset.ACTION_VENDOR_SPECIFIC_HEADSET_EVENT` broadcast. **Reception of this broadcast by a third-party app must still be tested on the Samsung Galaxy S24 FE / One UI.** The implementation uses public SDK APIs, but the full Android build has not yet been run in this environment. Samsung may also change broadcast delivery behavior.

The app does not read raw HCI traffic, use hidden Bluetooth APIs, scan BLE, or send undocumented commands to the earbuds. No GATT service/characteristic map was identified in the supplied captures. Left/right behavior is based on the user's single-earbud tests and Samsung Bluetooth Settings; the HFP event itself has no left/right field.

## Build

Requirements:
- JDK 17
- Android SDK Platform 35
- Android Gradle Plugin 8.7.3 / Gradle 8.9

Open the repository root in Android Studio and sync the Gradle project. On Windows, install JDK 17 and Android SDK Platform 35 (Android Studio > SDK Manager), then run from the repository root:

```powershell
.\scripts\build-debug.ps1
```

The script downloads Gradle 8.9 into the user's local tools cache, builds the debug APK and runs the unit tests. To run the tasks manually with Gradle 8.9 installed, use `gradle assembleDebug testDebugUnitTest`.

The APK is generated at `app/build/outputs/apk/debug/app-debug.apk`.

## Permissions

Only `BLUETOOTH_CONNECT` is requested at runtime on Android 12+. The app does not request nearby-device scanning or location permission because it does not scan for devices. It observes an already-paired/connected HFP headset while the app screen is active.

## Documentation

Start with the [documentation index](docs/README.md) for the complete investigation history, design rationale, capture procedure, architecture and test plan.

- [Research log](docs/RESEARCH-LOG.md)
- [Premium product experience](docs/PRODUCT-EXPERIENCE.md)
- [Sony Sound Connect reference](docs/REFERENCE-APP.md)
- [Hardware findings](docs/HARDWARE.md)
- [Bluetooth protocol](docs/BLUETOOTH-PROTOCOL.md)
- [Battery implementation](docs/BATTERY-IMPLEMENTATION.md)
- [GATT findings](docs/GATT-MAP.md)
- [Android API references](docs/API-REFERENCES.md)
- [Implementation plan](docs/IMPLEMENTATION-PLAN.md)
- [Reverse-engineering method](docs/REVERSE-ENGINEERING.md)
- [Capture procedure](docs/CAPTURE-PROCEDURE.md)
- [Known limitations](docs/KNOWN-LIMITATIONS.md)
