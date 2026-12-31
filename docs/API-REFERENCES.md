# Referencias de API de Android y protocolos

- API `BluetoothHeadset` de Android: https://developer.android.com/reference/android/bluetooth/BluetoothHeadset
  - `ACTION_VENDOR_SPECIFIC_HEADSET_EVENT`
  - `EXTRA_VENDOR_SPECIFIC_HEADSET_EVENT_CMD`
  - `EXTRA_VENDOR_SPECIFIC_HEADSET_EVENT_CMD_TYPE`
  - `EXTRA_VENDOR_SPECIFIC_HEADSET_EVENT_ARGS`
  - `VENDOR_SPECIFIC_HEADSET_EVENT_COMPANY_ID_CATEGORY`
  - Documenta la acción, sus cuatro extras, los tipos de comando AT, la categoría de company-id y el permiso `BLUETOOTH_CONNECT` en Android 12 o superior.
- Código AOSP `BluetoothHeadset.java`: https://android.googlesource.com/platform/packages/modules/Bluetooth/+/refs/heads/main/framework/java/android/bluetooth/BluetoothHeadset.java
  - La acción y los extras del evento son API pública; la constante simbólica `+IPHONEACCEV` está marcada como oculta.
- Código AOSP `RemoteDevices.java`: https://android.googlesource.com/platform/packages/modules/Bluetooth/+/refs/heads/main/android/app/src/com/android/bluetooth/btservice/RemoteDevices.java
  - Analiza `+IPHONEACCEV` y convierte el indicador mediante `(indicatorValue + 1) * 10`.
- Permisos Bluetooth en tiempo de ejecución: https://developer.android.com/develop/connectivity/bluetooth/bt-permissions
- Bluetooth SIG — Assigned Numbers: https://www.bluetooth.com/specifications/assigned-numbers/
  - Identificador de compañía Apple: `0x004C` (76), usado para la categoría de la extensión HFP.
  - Identificador de compañía Bluetrum: `0x0642`, visto en la información HCI remota.
- Instantánea del código fuente del SDK 35 para `BluetoothHeadset.java`: https://android.googlesource.com/platform/prebuilts/fullsdk/sources/+/refs/heads/androidx-constraintlayout-release/android-35/android/bluetooth/BluetoothHeadset.java
- API de servicio en primer plano y tipos: https://developer.android.com/develop/background-work/services/fgs/service-types
  - Tipo `connectedDevice`; en Android 14+ requiere `FOREGROUND_SERVICE_CONNECTED_DEVICE` y un permiso de prerrequisito como `BLUETOOTH_CONNECT`.
- Notificaciones en Android 13+: https://developer.android.com/develop/ui/views/notifications/notification-permission
- Ecualizador de audio de Android: https://developer.android.com/reference/android/media/audiofx/Equalizer
- Página oficial de cumplimiento AUT212 de 1HORA: https://1hora.com/es/pages/aut212-pagina-de-cumplimiento-resolucion-737-subtel
- Página oficial de Bluetrum AB5716D: https://service.bluetrum.com/product/showproduct.php?id=701

La implementación evita deliberadamente APIs ocultas como `BluetoothDevice.getBatteryLevel()`, que AOSP marca como `@SystemApi/@hide`.
