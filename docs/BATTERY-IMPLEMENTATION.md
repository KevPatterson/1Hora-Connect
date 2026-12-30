# Battery module implementation

## Design

The module uses Android's public Bluetooth HFP broadcast rather than reading HCI snoop logs at runtime.

1. Request `BLUETOOTH_CONNECT` on Android 12+.
2. Open the public `BluetoothHeadset` profile proxy to inspect already-connected headset devices.
3. Register a protected dynamic receiver for headset connection-state changes.
4. Register another protected dynamic receiver for `ACTION_VENDOR_SPECIFIC_HEADSET_EVENT`, filtered to Apple's company-id category (76).
5. Accept only the AUT212 device name, `+IPHONEACCEV`, and SET command type.
6. Parse indicator type 1 and convert raw value 0..9 to 10..100 percent using AOSP's mapping.

## Evidence now available from the AUT212

The parser mapping has been cross-checked against two raw accessory reports:
- `AT+IPHONEACCEV=1,1,9` → AOSP displays 100%.
- `AT+IPHONEACCEV=1,1,8` → AOSP displays 90%; the user observed 90% for the right earbud alone in Samsung Bluetooth Settings during that capture.

The second capture's BTSnoop ACL direction flag is 1 (controller-to-host), and Apple's accessory specification identifies the headset as the initiator of `+IPHONEACCEV`. The message is therefore sent by the earbud to the phone.

The HFP payload does not include a left/right label. The UI should represent the one AUT212 endpoint currently connected, and should not synthesize simultaneous left/right values.

## Autonomy and endurance analytics

See [BATTERY-AUTONOMY.md](BATTERY-AUTONOMY.md) for the new local sample tracker and evidence-based remaining-runtime estimate. The first implementation stores HFP percentage/timestamp samples locally and refuses to estimate until it observes a measurable drop over at least 15 minutes. The current monitor only runs while the app activity is active, so it does not claim continuous or complete-session autonomy. Battery wear is not directly measurable from the observed HFP protocol; a future endurance trend requires comparable complete sessions and must not be labelled electrochemical SOH.

## Privacy and security

- The app does not scan nearby devices and does not request location.
- The app does not store or display Bluetooth MAC addresses.
- Dynamic receivers are exported because Bluetooth broadcasts may originate from the separate privileged Bluetooth app UID; registration also requires the sender to hold `BLUETOOTH_CONNECT`.
- The app validates the command, category, device name and payload shape. A device name is not cryptographic authentication.
- Do not accept battery events from unknown devices in future multi-device UI without a user-approved selection flow.

## Lifecycle

The first implementation monitors only while the app screen is active. Android may stop or defer background work; a future always-on feature would need a carefully justified foreground-service design and notification.

If the app starts after the earbuds have connected and Android has already received the initial battery event, the UI may remain at "waiting for HFP battery event" until another event arrives. The monitor must not call hidden `BluetoothDevice.getBatteryLevel()`; AOSP marks that method `@SystemApi/@hide`.

## Device-side validation required

On the Samsung Galaxy S24 FE / One UI:
1. Pair and connect the AUT212 through Android Settings.
2. Open 1Hora Connect and grant Nearby devices / Bluetooth permission.
3. Disconnect and reconnect the AUT212 while the app is open, or power-cycle the earbuds.
4. Confirm the UI shows the connected state and then a battery percentage.
5. Compare the displayed percentage with Samsung Settings.
6. Repeat with only the left earbud and only the right earbud.

A successful HCI capture does not prove that a third-party app receives this broadcast. Runtime validation on Samsung firmware is still required before claiming the feature works on that device.
