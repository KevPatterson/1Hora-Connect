# Mapa GATT y diagnóstico BLE

## Evidencia de hardware disponible

No se identificó ninguna conexión ATT/GATT utilizable ni intercambio de servicios o características del AUT212 en las capturas HCI disponibles antes de implementar el inspector.

| Elemento | Estado de evidencia previa |
|---|---|
| Anuncio BLE del AUT212 en las condiciones probadas | No observado |
| Conexión LE al AUT212 en las capturas anteriores | No establecida |
| Servicios ATT/GATT del AUT212 | Sin mapa confirmado |
| UUID de características propietarios | Desconocidos |
| Características propietarias escribibles | Ninguna verificada |
| Batería del estuche por BLE | No demostrada |

Es un resultado limitado por las capturas y condiciones utilizadas. No demuestra que los auriculares nunca utilicen BLE ni que carezcan de implementación GATT en otro emparejamiento, firmware o estado del estuche.

## Inspector incorporado en 1Hora Connect

Se ha añadido un inspector GATT de diagnóstico, invocado explícitamente desde la sección **Sistema**. Su implementación está en:

- `bluetooth/Aut212GattInspector.kt`
- `bluetooth/GattDiagnosticsFormatter.kt`
- `ui/SystemScreen.kt`

### Comportamiento

1. El usuario conecta los AUT212 por Bluetooth desde Android.
2. El monitor HFP identifica temporalmente el objeto `BluetoothDevice` del AUT212.
3. Al pulsar «Inspeccionar servicios BLE/GATT», la app abre una conexión GATT con transporte LE a ese mismo objeto.
4. Enumera los servicios y características disponibles.
5. Solo intenta una lectura si encuentra la característica estándar **Battery Level** (`0x2A19`) dentro de **Battery Service** (`0x180F`) y la propiedad READ está presente.
6. No escribe características, no activa notificaciones, no envía comandos propietarios y no inicia OTA.
7. Cierra la conexión GATT al finalizar, al cancelar, al fallar o al expirar el timeout.

El inspector no realiza un escaneo BLE de dispositivos cercanos, no solicita ubicación y no persiste direcciones MAC. Utiliza `BLUETOOTH_CONNECT`, ya declarado por la aplicación.

### Interpretación de Battery Level

La característica estándar devuelve un entero unsigned de 8 bits en el rango 0–100. Una lectura válida se presenta como un resultado GATT observado, separado de HFP.

**No se atribuye el valor a izquierda, derecha o estuche.** Encontrar un Battery Service no demuestra por sí solo qué batería representa, ni que haya una característica independiente por componente.

### Estado actual y validación pendiente

La implementación está incorporada en código, pero todavía no existe una captura física del inspector ejecutándose contra los AUT212. Por tanto:

- No se afirma que el AUT212 exponga Battery Service.
- No se afirma que exponga Battery Level.
- No se afirma que exista un servicio BLE propietario.
- La tabla real de servicios/UUID debe completarse únicamente con resultados reproducibles del Samsung Galaxy S24 FE y los AUT212.

## Seguridad

No realice escrituras de características, bucles de descubrimiento contra dispositivos no relacionados ni intentos de OTA basados en UUID adivinados. El inspector actual es de lectura y limitado a un dispositivo ya reconocido por HFP.
