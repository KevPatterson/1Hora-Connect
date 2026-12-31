# Observaciones del protocolo Bluetooth

## Perfiles y transportes

Las capturas disponibles muestran actividad de Bluetooth Classic (BR/EDR) con estos protocolos estándar:

| PSM | Protocolo | Uso |
|---|---|---|
| `0x0001` | SDP | Descubrimiento de servicios |
| `0x0003` | RFCOMM | Canal de control HFP |
| `0x0017` | AVCTP | Control multimedia AVRCP |
| `0x0019` | AVDTP | Negociación de audio A2DP |

Códec A2DP observado: AAC. Códec de voz de banda ancha HFP observado: mSBC. Son observaciones de captura, no una afirmación de que todos los teléfonos o sesiones negocien los mismos códecs.

## Comando de batería HFP

Las capturas contienen:

```text
AT+IPHONEACCEV=1,1,9  # capturas anteriores: 100 %
AT+IPHONEACCEV=1,1,8  # prueba nueva con el auricular derecho: 90 %
```

Interpretación:

1. `1`: número de pares indicador/valor.
2. `1`: tipo de indicador de batería de accesorio Apple.
3. `8` o `9`: valor bruto del indicador (`8` se capturó con 90 % en la prueba solo-derecho; `9` se capturó con 100 % en pruebas anteriores).

El analizador de AOSP acepta valores brutos de 0 a 9 y los convierte mediante:

```text
percent = (rawValue + 1) * 10
```

Por tanto, 0 → 10 %, 1 → 20 %, …, 8 → 90 %, 9 → 100 %. Tanto 9 como 8 se han observado ya en capturas del AUT212; el 8 se capturó con solo el auricular derecho fuera del estuche y coincidió con el 90 % que mostraban los ajustes de Samsung. Esta es la conversión implementada en `IphoneAccevBatteryParser`.

## Dirección de captura y origen del comando

En la captura con 90 % solo-derecho, el registro ACL que contiene `AT+IPHONEACCEV=1,1,8` tiene BTSnoop `flags = 1`. En registros HCI ACL esto significa paquete recibido por el host desde el controlador (controlador → host); el escritor BTSnoop de Android establece el flag a partir de `is_received`.

Las guías de accesorios de Apple identifican al accesorio (los auriculares) como iniciador de `AT+IPHONEACCEV`. La dirección de captura y la definición del protocolo establecen que el AUT212 envió el informe de batería al teléfono.

Referencias:
- https://android.googlesource.com/platform/system/bt/+/sdk-release/hci/src/btsnoop.cc
- https://www.bluetooth.com/wp-content/uploads/attachments/BluetoothDesignGuidelines.pdf

## Evento público de Android

Android expone `BluetoothHeadset.ACTION_VENDOR_SPECIFIC_HEADSET_EVENT` y extras públicos para el `BluetoothDevice` remoto, nombre de comando, tipo de comando y matriz de argumentos. El nombre `+IPHONEACCEV` está marcado como oculto en el código de AOSP, así que la app usa la cadena observada en lugar de una constante oculta del SDK.

El comando está definido por Apple y la categoría del evento vendor-specific usa el identificador de compañía Bluetooth de Apple (76). Es distinto del identificador de compañía HCI `0x0642` observado en el dispositivo Bluetrum remoto.

La app filtra por:
- Acción: `BluetoothHeadset.ACTION_VENDOR_SPECIFIC_HEADSET_EVENT`
- Categoría: `BluetoothHeadset.VENDOR_SPECIFIC_HEADSET_EVENT_COMPANY_ID_CATEGORY + ".76"`
- Comando: `+IPHONEACCEV`
- Tipo: `BluetoothHeadset.AT_CMD_TYPE_SET`
- Tipo de indicador de batería: `1`

El analizador espera la matriz de argumentos HFP de Android: `[count, indicatorType, indicatorValue, ...]`.

## Controles AVRCP

| Operación Pass Through | Opcode | Significado |
|---|---:|---|
| PLAY | `0x44` | Iniciar o reanudar reproducción |
| PAUSE | `0x46` | Pausar reproducción |
| FORWARD | `0x4B` | Siguiente pista |
| BACKWARD | `0x4C` | Pista anterior |

La app actual muestra estas observaciones en la sección Dispositivo y en Sistema; la reasignación de gestos táctiles a acciones de configuración no está implementada porque no se ha descubierto un comando compatible en el dispositivo.
