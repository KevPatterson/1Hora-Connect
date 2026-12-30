# Bluetooth protocol observations

## Profiles and transports

The supplied captures show Bluetooth Classic (BR/EDR) activity with these standard profile protocols:

| PSM | Protocol | Role |
|---|---|---|
| `0x0001` | SDP | Service discovery |
| `0x0003` | RFCOMM | HFP control channel |
| `0x0017` | AVCTP | AVRCP media control |
| `0x0019` | AVDTP | A2DP audio negotiation |

Observed A2DP codec: AAC. Observed HFP wideband speech codec: mSBC. These are capture observations, not a claim that every phone/session will negotiate the same codecs.

## HFP battery command

The supplied captures contain:

```text
AT+IPHONEACCEV=1,1,9  # capturas anteriores: 100 %
AT+IPHONEACCEV=1,1,8  # nueva prueba derecho: 90 %
```

Interpretation:

1. `1`: number of indicator key/value pairs.
2. `1`: Apple accessory battery indicator type.
3. `8` or `9`: raw battery indicator value (`8` was captured at 90% on the right-only test; `9` was captured at 100% in earlier tests).

AOSP's parser accepts raw values from 0 through 9 and converts them using:

```text
percent = (rawValue + 1) * 10
```

Thus 0 → 10%, 1 → 20%, …, 8 → 90%, 9 → 100%. Both 9 and 8 have now been observed in AUT212 captures; the 8 was captured with only the right earbud outside the case and matched the 90% shown in Samsung Settings. This is the mapping implemented in `IphoneAccevBatteryParser`.

## Capture direction and accessory origin

In the 90% right-only capture, the ACL record containing `AT+IPHONEACCEV=1,1,8` has BTSnoop `flags = 1`. For HCI ACL records, this means a packet received by the host from the controller (controller → host); Android's BTSnoop writer sets the flag from `is_received`.

Apple's accessory guidelines identify the headset accessory as the initiator of `AT+IPHONEACCEV`. Together, the capture direction and protocol definition establish that the AUT212 sent the battery report to the phone.

References:
- https://android.googlesource.com/platform/system/bt/+/sdk-release/hci/src/btsnoop.cc
- https://www.bluetooth.com/wp-content/uploads/attachments/BluetoothDesignGuidelines.pdf

## Public Android event

Android exposes `BluetoothHeadset.ACTION_VENDOR_SPECIFIC_HEADSET_EVENT` and public extras for the remote `BluetoothDevice`, command name, command type and argument array. The command name `+IPHONEACCEV` itself is marked hidden in AOSP source, so this app uses the observed command string rather than referencing a hidden SDK constant.

The command is Apple-defined and the HFP vendor-event category uses Apple's Bluetooth company identifier (76). This is distinct from the HCI company identifier 0x0642 observed for the remote Bluetrum device.

The app filters for:
- Action: `BluetoothHeadset.ACTION_VENDOR_SPECIFIC_HEADSET_EVENT`
- Category: `BluetoothHeadset.VENDOR_SPECIFIC_HEADSET_EVENT_COMPANY_ID_CATEGORY + ".76"`
- Command: `+IPHONEACCEV`
- Type: `BluetoothHeadset.AT_CMD_TYPE_SET`
- Battery indicator type: `1`

The payload parser expects Android's HFP argument array: `[count, indicatorType, indicatorValue, ...]`.

## AVRCP controls

| Pass Through operation | Opcode | Meaning |
|---|---:|---|
| PLAY | `0x44` | Start/resume playback |
| PAUSE | `0x46` | Pause playback |
| FORWARD | `0x4B` | Next track |
| BACKWARD | `0x4C` | Previous track |

The current app release documents these observations; mapping touch gestures to configuration actions is not implemented yet.
