# Android API and protocol references

- Android `BluetoothHeadset` API: https://developer.android.com/reference/android/bluetooth/BluetoothHeadset
  - `ACTION_VENDOR_SPECIFIC_HEADSET_EVENT`
  - `EXTRA_VENDOR_SPECIFIC_HEADSET_EVENT_CMD`
  - `EXTRA_VENDOR_SPECIFIC_HEADSET_EVENT_CMD_TYPE`
  - `EXTRA_VENDOR_SPECIFIC_HEADSET_EVENT_ARGS`
  - `VENDOR_SPECIFIC_HEADSET_EVENT_COMPANY_ID_CATEGORY`
- AOSP `BluetoothHeadset.java`: https://android.googlesource.com/platform/packages/modules/Bluetooth/+/refs/heads/main/framework/java/android/bluetooth/BluetoothHeadset.java
  - The event action and extras are public API; the `+IPHONEACCEV` symbolic constant is marked hidden.
- AOSP `RemoteDevices.java`: https://android.googlesource.com/platform/packages/modules/Bluetooth/+/refs/heads/main/android/app/src/com/android/bluetooth/btservice/RemoteDevices.java
  - Parses `+IPHONEACCEV` and converts the indicator using `(indicatorValue + 1) * 10`.
- Android Bluetooth runtime permissions: https://developer.android.com/develop/connectivity/bluetooth/bt-permissions
- Bluetooth Assigned Numbers: https://www.bluetooth.com/specifications/assigned-numbers/

- Android `BluetoothHeadset` API reference: https://developer.android.com/reference/android/bluetooth/BluetoothHeadset
  - Documents `ACTION_VENDOR_SPECIFIC_HEADSET_EVENT`, its four extras, AT command types, company-id category and the `BLUETOOTH_CONNECT` permission on Android 12+.
- Android Bluetooth permissions guide: https://developer.android.com/develop/connectivity/bluetooth/bt-permissions
- Android 35 SDK source snapshot for `BluetoothHeadset.java`: https://android.googlesource.com/platform/prebuilts/fullsdk/sources/+/refs/heads/androidx-constraintlayout-release/android-35/android/bluetooth/BluetoothHeadset.java
- Bluetooth SIG Assigned Numbers: https://www.bluetooth.com/specifications/assigned-numbers/
  - Apple company identifier: `0x004C` (76), used for the HFP extension category.
  - Bluetrum company identifier: `0x0642`, seen in the remote HCI information.
- 1HORA official AUT212 compliance page: https://1hora.com/es/pages/aut212-pagina-de-cumplimiento-resolucion-737-subtel
- Bluetrum AB5716D product page: https://service.bluetrum.com/product/showproduct.php?id=701

The implementation deliberately avoids hidden APIs such as `BluetoothDevice.getBatteryLevel()`, which AOSP marks `@SystemApi/@hide`.
