# Implementación del módulo de batería

## Principio

La app usa únicamente APIs públicas de Android: observa el perfil HFP ya conectado y el broadcast público de eventos AT específicos del fabricante. No lee HCI en tiempo de ejecución, no usa reflexión ni APIs ocultas, no escanea BLE, no pide ubicación y no envía comandos al auricular.

## Componentes

| Archivo | Responsabilidad |
|---|---|
| `bluetooth/Aut212BluetoothMonitor.kt` | Singleton de proceso con conteo de clientes; abre el proxy `BluetoothHeadset`, registra receptores dinámicos protegidos, filtra `1HORA-AUT212`, `+IPHONEACCEV` y tipo SET; publica `status` y `events`. |
| `battery/IphoneAccevBatteryParser.kt` | Parser puro del array de argumentos; convierte 0..9 a 10..100 % como AOSP. |
| `OneHoraApplication.kt` | Recolector único del proceso: consume `monitor.events` y alimenta al repositorio (lecturas y desconexión). |
| `battery/BatteryRepository.kt` | Punto único de escritura de lecturas; expone sesiones, estimación y estado del seguimiento. Recupera sesiones activas de un proceso anterior. |
| `battery/BatteryAutonomyTracker.kt` | Muestras locales (máx. 500, 30 días) y cálculo de estimación y tendencia. |
| `battery/BatterySession.kt` | Modelo de sesión, reglas de integridad y confianza. |
| `battery/SessionLedger.kt` | Máquina de estados de sesiones con persistencia. |
| `battery/SessionCodec.kt` | Códec de líneas versionado y persistencia en `SharedPreferences`. |
| `battery/BatteryTrackingService.kt` | Foreground service opcional; solo gestiona ciclo de vida, notificación y estado del seguimiento. |

## Flujo de una lectura

```text
AUT212
  -> HFP / RFCOMM  AT+IPHONEACCEV=1,1,N
  -> stack Bluetooth de Android
  -> broadcast ACTION_VENDOR_SPECIFIC_HEADSET_EVENT (categoría Apple 76)
  -> Aut212BluetoothMonitor (singleton, receptores únicos)
  -> Aut212Event.BatteryReading
  -> OneHoraApplication (collector único)
  -> BatteryRepository.recordBattery
       -> BatteryAutonomyTracker (muestras y estimación)
       -> SessionLedger.recordReading (sesión activa)
  -> StateFlow -> UI (Dispositivo / Historial / Sistema)
```

`BatteryRepository.recordBattery` también puede recibir lecturas aunque no haya sesión activa: la estimación básica funciona sin sesión. Las desconexiones (`DeviceDisconnected`) y el fin de la monitorización sin servicio (`MONITORING_PAUSED`) marcan interrupción en la sesión activa si existe. Un ascenso de porcentaje se interpreta como carga (`CHARGING_DETECTED`).

## Monitor compartido y conteo de clientes

Antes existían instancias separadas en la actividad y en el servicio, con receptores y proxies duplicados. Ahora `Aut212BluetoothMonitor.shared(context)` es único por proceso:

- `start()` incrementa `activeClients`; solo registra receptores y abre el proxy al pasar de 0 a 1.
- `stop()` decrementa; solo cierra receptores y proxy al llegar a 0.
- La UI lo inicia en `ON_START` y lo detiene en `ON_STOP`; el servicio incrementa al iniciarse y decrementa en `onDestroy`.
- Si la UI se detiene pero el servicio sigue activo, el monitor permanece activo y no se marca interrupción. Si no queda ningún cliente, se marca `MONITORING_PAUSED` salvo cambio de configuración (rotación).
- Si Android mata el proceso con una sesión abierta, la siguiente arranque la recupera como `INTERRUPTED` con motivo `PROCESS_RESTART` y solo cuenta el tiempo hasta la última muestra observada.

## Servicio de seguimiento continuo

- Permiso de tipo: `FOREGROUND_SERVICE_CONNECTED_DEVICE` declarado en el manifiesto; el servicio es `exported="false"`.
- Véase también `FOREGROUND_SERVICE` y `POST_NOTIFICATIONS`.
- En Android 13+ la UI solicita `POST_NOTIFICATIONS` antes de iniciar el seguimiento; si se deniega, no se inicia y se informa. En Android 14/15 se usa `startForeground(id, notification, FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE)`.
- La notificación usa un icono vectorial blanco propio (`res/drawable/ic_stat_tracking.xml`), canal de baja importancia, texto en español, intención de contenido para abrir `MainActivity` y acción «Detener» que envía `ACTION_STOP`.
- Al recibir `ACTION_STOP` se limpia la intención deseada, se llama a `stopSelf()` y en `onDestroy` se detiene el cliente del monitor y se marca `SERVICE_STOPPED` si no queda ningún otro cliente.
- `BatteryTrackingService.start(context)` captura excepciones al iniciar el foreground service y revierte el estado lógico si falla. `startForeground` también se protege y detiene el servicio de forma segura si Android lo rechaza.
- El estado visible (`TrackingStatus.desired/running`) se publica mediante `StateFlow`; la UI muestra «ACTIVO», «INICIANDO» o «PAUSADO» según el estado real, no un booleano local optimista.

## Permisos y manifiesto

- `BLUETOOTH` y `BLUETOOTH_ADMIN` con `maxSdkVersion="30"`.
- `BLUETOOTH_CONNECT` para Android 12+.
- `POST_NOTIFICATIONS` para Android 13+.
- `FOREGROUND_SERVICE` y `FOREGROUND_SERVICE_CONNECTED_DEVICE`.
- `MODIFY_AUDIO_SETTINGS` para el ecualizador local.
- Sin `BLUETOOTH_SCAN`, sin ubicación, sin `INTERNET`, sin `RECORD_AUDIO`.
- `allowBackup="false"`, reglas de extracción de datos y copia completa que excluyen todos los dominios de la app, `usesCleartextTraffic="false"`.

## Evidencia y límites

- `AT+IPHONEACCEV=1,1,9` → 100 % y `=1,1,8` → 90 % (derecho solo; Ajustes Samsung mostraba 90 %).
- El mensaje no incluye lado; la UI habla de batería del auricular conectado y exige modo explícito para sesiones.
- La recepción del broadcast por una app de terceros en One UI sigue pendiente de prueba en dispositivo real; esta implementación no lo presenta como validado.
- Si la app arranca cuando Android ya recibió el evento inicial, la UI puede quedar «esperando lectura» hasta el siguiente informe; no se usa el método oculto `getBatteryLevel()`.

## Validación pendiente en Galaxy S24 FE

1. Instalar APK, conceder Bluetooth y notificaciones.
2. Conectar los AUT212 y reconectar o reiniciar los auriculares si no llega lectura.
3. Comparar el porcentaje con Ajustes Bluetooth de Samsung.
4. Activar el seguimiento, pasar a otra app 30 minutos o más y comprobar si se registran lecturas y la notificación permanece.
5. Detener desde la notificación y desde la app; verificar que desaparece la notificación y que la UI refleja «PAUSADO».
6. Repetir con Bluetooth apagado y con auriculares desconectados: no debe inventar porcentajes.
