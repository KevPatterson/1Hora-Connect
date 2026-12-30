# Arquitectura de aplicación

## Stack

- Android nativo.
- Kotlin.
- Jetpack Compose + Material 3.
- Coroutines / StateFlow para estado reactivo.
- Android Bluetooth framework (API pública).
- JUnit para pruebas unitarias del parser.

Versiones iniciales declaradas en Gradle:
- Android Gradle Plugin 8.7.3.
- Kotlin 2.0.21.
- Gradle 8.9.
- Compile/target SDK 35.
- Min SDK 26.
- JDK 17.

## Capas actuales

### Presentation — `MainActivity.kt`

Responsabilidades:
- Navegación entre Dispositivo, Sonido y Sistema.
- Representación del estado del Bluetooth y la batería.
- Solicitud de permiso `BLUETOOTH_CONNECT`.
- Diagnóstico visible y copia de datos técnicos.
- Diferenciar lecturas reales de capacidades todavía investigadas.

No debe incluir parseo de protocolo ni lógica de bajo nivel Bluetooth.

### Bluetooth — `Aut212BluetoothMonitor.kt`

Responsabilidades:
- Obtener el perfil público `BluetoothHeadset`.
- Observar cambios de conexión HFP.
- Registrar el broadcast dinámico de eventos AT específicos.
- Filtrar el dispositivo objetivo y el comando de batería.
- Publicar estado mediante `StateFlow`.

La versión inicial escucha mientras la actividad está en primer plano. Una operación persistente en segundo plano requeriría una decisión explícita de producto, foreground service y notificación.

### Battery — `IphoneAccevBatteryParser.kt`

Responsabilidades:
- Validar el payload de `+IPHONEACCEV`.
- Extraer el indicador de batería tipo 1.
- Rechazar payloads incompletos y valores fuera de rango.
- Convertir la escala bruta 0–9 a 10–100 % siguiendo AOSP.

El parser es puro y tiene pruebas unitarias independientes del teléfono.

## Flujo de batería

```text
AUT212
  -> HFP / RFCOMM
  -> +IPHONEACCEV
  -> Android Bluetooth stack
  -> ACTION_VENDOR_SPECIFIC_HEADSET_EVENT
  -> Aut212BluetoothMonitor
  -> IphoneAccevBatteryParser
  -> StateFlow<Aut212Status>
  -> Compose UI
```

La implementación de aplicación no abre un socket RFCOMM, no envía comandos AT, no lee el archivo HCI snoop y no usa reflexión o APIs ocultas.

## Próximas capas previstas

- `audio/`: procesamiento de audio local, ecualizador y presets guardados, solo tras validar compatibilidad real.
- `controls/`: modelo de controles y gestos, solo donde exista API/protocolo compatible.
- `diagnostics/`: diagnósticos reproducibles y exportación limitada a datos no sensibles.
- `firmware/`: gestión OTA futura, aislada y deshabilitada hasta contar con protocolo/firmware legítimos y recuperación.
- `data/`: preferencias, presets propios y estado persistente, si la aplicación lo necesita.

## Estado compartido

La UI no infiere porcentajes. `batteryPercent == null` significa que no se ha recibido una lectura válida desde el inicio de la sesión actual. La desconexión limpia la lectura para evitar mostrar datos antiguos como actuales.
