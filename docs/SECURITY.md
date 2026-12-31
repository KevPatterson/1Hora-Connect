# Seguridad, privacidad y límites de investigación

## Activos y datos tratados

- Estado de conexión HFP del dispositivo llamado `1HORA-AUT212` (sin almacenar dirección MAC).
- Lecturas de batería: porcentaje 10–100 % y timestamp.
- Sesiones: id local aleatorio, modo elegido por el usuario, horas, porcentajes, muestras e interrupciones.
- Preferencias de UI y del ecualizador local.
- No se tratan cuentas, contactos, ubicación, audio, archivos del usuario ni datos de red.

## Principios

1. No enviar escrituras ni comandos propietarios desconocidos al auricular.
2. No ejecutar OTA sin firmware auténtico, protocolo documentado y recuperación probada.
3. No escanear advertisements ni buscar dispositivos BLE cercanos, y no pedir ubicación. El inspector GATT solo abre una conexión LE puntual cuando el usuario lo solicita y sobre el BluetoothDevice que el monitor HFP ya identificó como AUT212.
4. No publicar logs HCI ni bugreports completos.
5. No persistir direcciones MAC ni identificadores Bluetooth.
6. No usar APIs ocultas, reflexión ni lectura de HCI desde la app.
7. No inventar telemetría.
8. No almacenar secretos en el repositorio.

## Permisos declarados

| Permiso | Uso | Notas |
|---|---|---|
| `BLUETOOTH`, `BLUETOOTH_ADMIN` | Android ≤ 11 | `maxSdkVersion="30"` |
| `BLUETOOTH_CONNECT` | Android 12+ | Permiso de ejecución «Dispositivos cercanos»; necesario para HFP, sus receptores y la conexión GATT puntual iniciada por el usuario |
| `POST_NOTIFICATIONS` | Android 13+ | Permiso de ejecución para mostrar la notificación del seguimiento |
| `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_CONNECTED_DEVICE` | Servicio opcional | Servicio `exported="false"` |
| `MODIFY_AUDIO_SETTINGS` | Ecualizador local | Permiso normal de instalación |

No se declaran `INTERNET`, `ACCESS_NETWORK_STATE`, `BLUETOOTH_SCAN`, `ACCESS_FINE_LOCATION`, `ACCESS_COARSE_LOCATION`, `RECORD_AUDIO` ni permisos de almacenamiento. La app no puede exfiltrar datos por red aunque se modificara su lógica de UI.

## Protección de receptores y servicio

- Los receptores son dinámicos y se registran con `BLUETOOTH_CONNECT` como permiso requerido del emisor. En Android 13+ se usa `Context.RECEIVER_EXPORTED` porque los broadcasts de Bluetooth provienen de otro UID del sistema; el filtro se limita a acciones concretas.
- `Aut212GattInspector` solo inicia una conexión GATT temporal con el dispositivo seleccionado a través del HFP ya activo. No realiza `BluetoothLeScanner.startScan`, no solicita `BLUETOOTH_SCAN`, no habilita escrituras ni notificaciones y cierra el cliente GATT al completar/cancelar/fallar.
- El receptor de eventos AT exige categoría de compañía Apple 76, comando `+IPHONEACCEV`, tipo SET, nombre de dispositivo `1HORA-AUT212` y payload válido (cantidad, tipo y rango 0..9).
- El nombre Bluetooth no es autenticación criptográfica. Si se amplía a varios dispositivos, la selección debe basarse en un dispositivo emparejado y aprobado por el usuario, no solo en el nombre.
- El servicio de seguimiento solo se inicia desde una acción explícita de la actividad en primer plano, comprueba `BLUETOOTH_CONNECT` y permisos de notificación, y captura fallos de `startForeground` para detenerse sin dejar estado inconsistente.
- `MainActivity` es la única componente exportada (launcher). El servicio y la aplicación no exportan componentes.

## Almacenamiento y copias

- `SharedPreferences` privadas del sandbox de la app: `battery_autonomy_v1`, `battery_sessions_v1`, `battery_tracking_service`, `local_equalizer_v1`, `ui_preferences`.
- `android:allowBackup="false"`, `android:fullBackupContent="@xml/backup_rules"` y `android:dataExtractionRules="@xml/data_extraction_rules"` excluyen `sharedpref`, `file` y `database` de la copia en la nube y de la transferencia entre dispositivos.
- `android:usesCleartextTraffic="false"`.
- El códec de sesiones valida id, enums, rangos, timestamps y limita muestras (5000) e interrupciones (100); datos corruptos se descartan. Un id manipulado con caracteres no permitidos no se codifica ni se acepta.

## Registro y diagnóstico

- La app no escribe logs con direcciones MAC ni datos personales. El diagnóstico copiado al portapapeles incluye nombre visible, estado de conexión, porcentaje, hora del último evento, estado del seguimiento y número de sesiones; excluye MAC.
- Las capturas HCI y bugreports originales quedan fuera de Git (ver `.gitignore`); contienen identificadores y actividad de otros dispositivos.

## Dependencias y cadena de suministro

- Dependencias declaradas en `app/build.gradle.kts` con versiones fijas y lockfiles de Gradle cuando existan; AndroidX, Kotlin, Coroutines y JUnit son proyectos conocidos con licencias Apache 2.0 / EPL compatibles con la app.
- Antes de añadir una dependencia nueva se debe verificar nombre exacto, procedencia, licencia y vulnerabilidades conocidas. En esta tarea solo se declaró explícitamente `androidx.compose.animation:animation` (mismo grupo, versión gestionada por el BOM 2024.12.01 ya presente, licencia Apache 2.0) porque el código usa `Crossfade`; no se añadieron componentes externos nuevos.
- El APK debe generarse desde este código; los APK y keystores no se versionan.

## Límites OTA

No se inicia ni simula una actualización de firmware. Antes de cualquier experimento OTA debe existir imagen legítima y firmada para la revisión exacta de hardware, formato y validación de integridad conocidos, transporte y autenticación comprendidos, alimentación definida y procedimiento de recuperación probado. Ver [FIRMWARE-OTA.md](FIRMWARE-OTA.md).

## Riesgos residuales

- La recepción de broadcasts HFP por apps de terceros depende del stack del fabricante; Samsung podría cambiar su comportamiento.
- Un dispositivo emparejado con el mismo nombre podría enviar eventos; el impacto se limita a mostrar un porcentaje o marcar interrupción, sin escritura al dispositivo ni ejecución de comandos.
- Los datos locales no están cifrados en reposo; quedan protegidos por el sandbox de Android y la ausencia de copia/red. Si se requiere cifrado adicional, debe evaluarse `EncryptedSharedPreferences` o similar como cambio aparte.
- El ecualizador local es un efecto del sistema; no procesa audio propio y puede ser ignorado por algunas rutas del fabricante.
