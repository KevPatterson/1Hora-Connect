# Implementation plan

## Phase 1 — Bluetooth connection and battery (current)

- [x] Document HCI observations for HFP, AVRCP, A2DP and battery indication.
- [x] Create an Android Kotlin/Compose project scaffold.
- [x] Implement parser for HFP `+IPHONEACCEV` arguments using AOSP's conversion.
- [x] Implement public HFP profile monitoring and vendor-event receiver.
- [x] Add unit tests for valid, malformed and boundary payloads.
- [x] Add first premium UI pass with Device / Sound / System sections, original vector artwork, battery ring and diagnostics.
- [ ] Generate debug APK.
- [ ] Validate broadcast delivery on Galaxy S24 FE / One UI.
- [ ] Compare readings with Samsung Settings for left-only and right-only connections.

## Phase 2 — AVRCP and diagnostics

- [ ] Add a public media-session / media-controller diagnostics view.
- [ ] Verify which media events can be observed through supported Android APIs.
- [ ] Keep touch gesture remapping out of scope until a supported device-side command is discovered.

## Phase 3 — Audio engine

- [ ] Implement app-side EQ only after selecting the audio-session scope and documenting Android routing limitations.
- [ ] Do not claim app-side EQ changes the earbuds' internal DSP.

## Phase 4 — Proprietary protocol research

- [ ] Identify candidate BLE/GATT or vendor HFP channels from additional captures, if any.
- [ ] Record exact evidence, UUIDs, command framing and response behavior.
- [ ] No writes, firmware updates, ANC modes or gaming commands until a protocol and recovery strategy are verified.

## Battery feature acceptance criteria

- The app detects an already-connected device named `1HORA-AUT212`.
- It updates from a correctly parsed HFP battery event.
- It displays no fabricated value before receiving a valid event.
- It clears stale battery data on disconnection.
- It works on the user's Samsung device, confirmed by a real installed-app test.
