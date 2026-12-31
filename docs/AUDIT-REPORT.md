# Informe de auditoría — 1Hora Connect

Fecha: 30 de diciembre de 2026.
Rama auditada: `feature/autonomy-battery-health` (línea base `135ab5b`). El trabajo se integró en `main` mediante los PR #2 y #1, fusionados el 31 de diciembre de 2026; el árbol de `main` quedó idéntico al de la rama auditada y se volvió a compilar y probar desde cero con los mismos resultados.
Objetivo: auditar la app Android/Kotlin/Compose de los auriculares 1Hora AUT212, corregir y consolidar la lectura de batería HFP, las sesiones y la autonomía, el ecualizador local, el seguimiento en segundo plano y la interfaz; documentar con honestidad qué se verificó y qué no.

## 1. Resumen ejecutivo

La línea base ya demostraba que el AUT212 envía `AT+IPHONEACCEV=1,1,<valor>` por HFP (valor bruto 9 → 100 %, 8 → 90 %) y que Android lo expone mediante `BluetoothHeadset.ACTION_VENDOR_SPECIFIC_HEADSET_EVENT`. La app tenía un parser correcto, una calculadora de autonomía básica y una interfaz Compose, pero presentaba debilidades de arquitectura, coherencia de datos, ciclo de vida del servicio en primer plano, privacidad de respaldo y calidad de interfaz.

En esta auditoría se corrigieron esos puntos: un único monitor HFP de proceso con conteo de clientes, un único recolector de eventos en `Application`, un repositorio único de batería, sesiones de uso con modo explícito, integridad, confianza, interrupciones y tendencia comparable por modo (nunca SOH), un servicio en primer plano conforme a Android 13–15 con `POST_NOTIFICATIONS` y acción «Detener», un ecualizador local de Android etiquetado como local, respaldo y extracción excluidos, y una interfaz premium dividida en archivos de menos de 500 líneas.

La compilación real, las pruebas y la instalación se detallan en la sección 8. Todo lo que no se pudo ejecutar en este entorno se indica explícitamente y no se presenta como verificado.

## 2. Activos, datos y amenazas considerados

- **Activos**: estado de conexión HFP del dispositivo llamado `1HORA-AUT212`, porcentaje de batería (10–100 % en pasos de 10), marcas de tiempo, sesiones de autonomía, preferencias de tema y ecualizador, y el propio APK.
- **Datos personales**: no se tratan cuentas, contactos, ubicación, audio ni archivos. Las direcciones MAC se usan solo en memoria para correlacionar eventos de conexión y nunca se persisten.
- **Amenazas relevantes**: permisos excesivos, fuga de datos en copias de seguridad, escritura de comandos no documentados al auricular, inyección de datos en el almacenamiento local de sesiones, recepción de broadcasts no autenticados, conocimiento de la dirección MAC por otras apps, ejecución en segundo plano no conforme a Android 13–15 y dependencias no verificadas.
- **Requisitos de seguridad aplicados**: mínimo privilegio (sin `INTERNET`, sin ubicación, sin BLE, sin `BLUETOOTH_SCAN`), validación de entradas del códec y del parser, salida escapada por Compose, consultas inexistentes (sin base de datos), fallo seguro ante permisos o servicios denegados y registro local sin secretos.

## 3. Hallazgos de la auditoría

Severidad orientativa: Alta = puede romper una función principal o incumplir un requisito de plataforma; Media = deuda que degrada fiabilidad, mantenibilidad o experiencia; Baja = mejora de claridad o documentación.

| ID | Severidad | Hallazgo en la línea base | Evidencia | Estado tras la corrección |
|---|---|---|---|---|
| A-01 | Media | `MainActivity.kt` concentraba toda la interfaz en unas 1074 líneas con múltiples tarjetas, animaciones y lógica de permisos; superaba con holgura el límite de 500 líneas por archivo. | `git show 135ab5b:app/src/main/java/com/onehora/connect/MainActivity.kt` | Corregido. La interfaz se dividió en `ui/Theme.kt`, `Components.kt`, `Formatters.kt`, `Artwork.kt`, `DeviceScreen.kt`, `DevicePanels.kt`, `SoundScreen.kt`, `HistoryScreen.kt` y `SystemScreen.kt`; `MainActivity.kt` queda por debajo de 500 líneas. |
| A-02 | Alta | El monitor HFP se instanciaba por separado en la actividad y en el servicio. Podían coexistir dos `BluetoothHeadset` proxy, dos pares de receptores y dos recolecciones de `status`, con riesgo de eventos duplicados o perdidos. | `git show 135ab5b:.../Aut212BluetoothMonitor.kt` y `BatteryTrackingService.kt` | Corregido. `Aut212BluetoothMonitor.shared(context)` es singleton con conteo de clientes; los eventos puntuales viajan por un `SharedFlow` que consume un único recolector en `OneHoraApplication`. |
| A-03 | Alta | `start()` no devolvía si el cliente había quedado contabilizado. Si un cliente fallaba al arrancar, el siguiente `stop()` podía descontar a otro cliente y detener el monitor antes de tiempo. | Línea base de `Aut212BluetoothMonitor.start()` | Corregido. `start()` devuelve `Boolean`; la actividad y el servicio solo llaman a `stop()` si obtuvieron el cliente (`uiMonitorStarted`, `holdsMonitorClient`). |
| A-04 | Alta | La tendencia de autonomía (`enduranceTrend`) mezclaba sesiones de cualquier modo de uso, no distinguía integridad ni interrupciones, y la UI no guardaba sesiones reales. Un ascenso de batería (carga) se contaba como descarga en la tendencia histórica. | `git show 135ab5b:.../BatteryAutonomyTracker.kt` | Corregido. `BatterySession`, `BatterySessionRules`, `SessionLedger`, `BatterySessionCodec` y `SharedPreferencesSessionPersistence` modelan sesiones con modo explícito, inicio y fin, batería inicial y final, muestras, interrupciones, integridad y confianza. La tendencia usa solo sesiones completas, confiables, con caída real y del mismo modo. |
| A-05 | Media | La tarjeta «Tendencia de batería» mostraba siempre el estado fijo `SIN DATOS`: no leía sesiones ni historial. | Líneas 704–713 de la `MainActivity.kt` original | Corregido. La pantalla Historial calcula la tendencia por modo con sesiones reales y muestra estados vacío, en construcción y con datos, además del listado de sesiones. |
| A-06 | Alta | El servicio en primer plano usaba `ic_launcher_foreground` como icono de notificación, no gestionaba `POST_NOTIFICATIONS` en Android 13+, no verificaba `BLUETOOTH_CONNECT` antes de arrancar, no comprobaba el resultado de `startForeground`, no ofrecía acción «Detener» y confiaba en `START_STICKY` sin conciliar el estado lógico. | `git show 135ab5b:.../BatteryTrackingService.kt` | Corregido. `BatteryTrackingService` declara `POST_NOTIFICATIONS` en el manifest, comprueba `BLUETOOTH_CONNECT`, usa `ic_stat_tracking` monocromo, `startForeground` con tipo `connectedDevice` en Android 14+, `PendingIntent` inmutables, acción «Detener», estado `desired`/`running` en el repositorio y marca de interrupción `SERVICE_STOPPED`. |
| A-07 | Media | `allowBackup=false` ya existía, pero no había reglas explícitas de extracción de datos ni de copia completa, y no se desactivaba el tráfico en claro. | Manifest de la línea base | Corregido. Se añadieron `data_extraction_rules` y `fullBackupContent` que excluyen `sharedpref`, `file` y `database`, y `usesCleartextTraffic=false`. |
| A-08 | Media | No existía clase `Application`; cada componente podía crear sus propios recolectores y no había un punto único de verdad para las lecturas de batería. | Ausencia de `OneHoraApplication.kt` en la línea base | Corregido. `OneHoraApplication` consume `monitor.events` y alimenta `BatteryRepository`, único punto de escritura de lecturas y sesiones. |
| A-09 | Media | La sección «Ecualizador» de la interfaz anterior era un gráfico estático con el texto «Estamos evaluando opciones de procesamiento desde Android»: no aplicaba ningún efecto. | Líneas 867–875 de la `MainActivity.kt` original | Corregido. `LocalEqualizer` usa `android.media.audiofx.Equalizer` sobre la sesión de audio del teléfono, con perfiles, bandas, persistencia y estado honesto de no disponibilidad. La UI lo etiqueta como ecualizador local de Android y no como DSP del AUT212. |
| A-10 | Media | Las pruebas unitarias cubrían el parser y la calculadora, pero no las sesiones, el códec ni las curvas del ecualizador; la tendencia se probaba con listas sin modo ni integridad. | `git ls-tree` de `app/src/test` en la línea base | Corregido. Se añadieron `BatterySessionLedgerTest`, `BatterySessionCodecTest` y `EqCurvesTest`, y se amplió `BatteryAutonomyCalculatorTest` con el orden cronológico y la confianza por número de sesiones. |
| A-11 | Baja | El código usaba `Crossfade` sin declarar explícitamente `androidx.compose.animation:animation`; funcionaba por dependencia transitiva de Material 3, pero no era un contrato explícito. | `app/build.gradle.kts` de la línea base | Corregido. Se declaró `androidx.compose.animation:animation` bajo el mismo BOM 2024.12.01. |
| A-12 | Media | La documentación estaba parcialmente en inglés, con afirmaciones obsoletas (por ejemplo, que la UI no tenía ecualizador o que la tendencia no tenía sesiones) y con numeración duplicada en el índice. Faltaban `AUDIT-REPORT.md`, `AUDIO-ENGINE.md`, `FIRMWARE-OTA.md` y `BUILD-AND-INSTALL.md`. | `README.md`, `docs/README.md`, `docs/TESTING.md` de la línea base | Corregido. Documentación actualizada en español, índice renumerado, README raíz reescrito y nuevos documentos creados. |
| A-13 | Baja | `BatteryAutonomyTracker.record` comparaba `abs(last.percent - percent) < 1`, una condición equivalente a `==` para enteros que aparentaba tolerancia inexistente. | Línea base de `BatteryAutonomyTracker.kt` | Se mantiene el comportamiento (ignorar lecturas repetidas) pero queda documentado como comparación exacta de porcentaje; no se introdujo tolerancia artificial. |
| A-14 | Baja | El estado de diagnóstico y la UI no distinguían con claridad entre estimación de autonomía, duración real de sesión y tendencia; el texto podía sugerir salud de batería. | Textos de la línea base | Corregido. La interfaz separa «Autonomía restante estimada», «Sesiones» e «Historial / Tendencia de autonomía» y declara en varios puntos que la tendencia no es SOH ni capacidad química. |

## 4. Correcciones e implementación realizadas

### 4.1 Batería HFP y proceso

- `bluetooth/Aut212BluetoothMonitor.kt`: singleton de proceso con conteo de clientes, receptores dinámicos protegidos por `BLUETOOTH_CONNECT`, observación de cambios de estado del adaptador Bluetooth, cierre correcto del proxy HFP y emisión de eventos `BatteryReading` y `DeviceDisconnected` por `SharedFlow`. No se persiste la dirección MAC.
- `OneHoraApplication.kt`: recolector único que alimenta `BatteryRepository`.
- `battery/BatteryRepository.kt`: único punto de escritura de lecturas; expone sesiones, estimación y estado `desired`/`running` del seguimiento; recupera sesiones activas de un proceso anterior al arrancar.
- `battery/IphoneAccevBatteryParser.kt`: se mantiene el parser AOSP `(valor + 1) * 10` con validación de límites 0–9 y tipo de indicador 1.

### 4.2 Sesiones, autonomía y tendencia

- `battery/BatterySession.kt`: modelo `BatterySession`, `EarbudMode` (`LEFT`, `RIGHT`, `BOTH`), `InterruptionKind`, `SessionIntegrity` y reglas `BatterySessionRules`.
- `battery/SessionLedger.kt`: máquina de estados con persistencia síncrona, una sesión activa como máximo, deduplicación de lecturas, detección de carga por ascenso del porcentaje, interrupciones sin duplicados por tipo y límite de 200 sesiones.
- `battery/SessionCodec.kt`: formato de texto versionado con validación estricta de identificadores, enums, porcentajes, timestamps y límites de muestras e interrupciones; descarte de contenido corrupto. `SharedPreferencesSessionPersistence` guarda en preferencias privadas.
- `battery/BatteryAutonomyTracker.kt`: la estimación restante sigue usando la tasa de descarga real de las últimas 12 horas y no cruza una carga; la tendencia por modo usa solo sesiones completas, confiadas, con caída real, ordenadas cronológicamente y normalizadas linealmente a 100 puntos por el paso de 10 del indicador HFP.
- Reglas de sesión: se considera `COMPLETE` si dura al menos 30 minutos, la batería baja al menos 20 puntos y hay al menos dos muestras; la confianza es `MODERATE` desde 60 minutos y 30 puntos de caída, `GOOD` desde 120 minutos y 50 puntos, `LOW` en el resto; cualquier interrupción deja la sesión como `INTERRUPTED` y fuera de la tendencia.

### 4.3 Seguimiento en segundo plano

- `battery/BatteryTrackingService.kt`: servicio en primer plano de tipo `connectedDevice`, permiso `POST_NOTIFICATIONS` concedido por el usuario en Android 13+, canal de notificación de baja importancia, acción «Detener», `PendingIntent` inmutables, comprobación de permiso Bluetooth y conciliación de estado con el repositorio. `MainActivity` solicita los permisos en el orden correcto y solo inicia el servicio tras concederlos.
- El seguimiento es opcional y desactivable; la UI advierte del consumo adicional y de que requiere Bluetooth activo y el perfil HFP permitido.

### 4.4 Ecualizador local

- `audio/EqCurves.kt`: perfiles `FLAT`, `BASS`, `VOCAL`, `BRIGHT` y `MANUAL`; cálculo determinista en milibeles limitado al rango informado por el dispositivo.
- `audio/LocalEqualizer.kt`: singleton que abre `Equalizer(0, 0)`, lee número de bandas, rango y frecuencias centrales, aplica perfiles y niveles, persiste en `local_equalizer_v1` y expone estado real de disponibilidad con `retry()`. Si el efecto no está disponible lo indica sin simularlo.
- Límites documentados: afecta al audio del teléfono, puede afectar a otros auriculares y algunas rutas Bluetooth con offload pueden ignorarlo; no escribe en el DSP del AUT212.

### 4.5 Interfaz

- Tema claro, oscuro y automático persistente, con paletas propias; respeto de la escala de animación del sistema (`LocalReduceMotion`).
- Cuatro secciones: Dispositivo (cabecera, ilustración, anillo de batería, sesiones, autonomía, seguimiento, conexión, estuche, gestos observados), Sonido (ecualizador local, límites y funciones no disponibles), Historial (tendencia por modo, filtro, listado y estado vacío) y Sistema (tema, diagnóstico, permisos de notificación, protocolos observados, privacidad y copia de diagnóstico sin MAC).
- Componentes y utilidades compartidas para evitar duplicación; estados vacíos, de error y de permiso; confirmaciones para finalizar sesión y detener seguimiento; etiquetas de accesibilidad y tamaños mínimos táctiles.

## 5. Evidencias de hardware y protocolo (sin cambios)

- Capturas HCI del Samsung Galaxy S24 FE muestran Bluetooth Classic con SDP, RFCOMM/HFP, AVDTP/A2DP, AVCTP/AVRCP, códec A2DP AAC y voz HFP mSBC.
- `AT+IPHONEACCEV=1,1,9` observado (100 %) y `AT+IPHONEACCEV=1,1,8` observado con el auricular derecho solo (90 %, coincidente con Ajustes Bluetooth de Samsung). El mensaje no incluye lado ni capacidad en mAh.
- AVRCP observado: Play `0x44`, Pausa `0x46`, Siguiente `0x4B`, Anterior `0x4C`.
- Company ID HCI remoto `0x0642` (Bluetrum); investigación previa asocia el producto con la familia AB5716D y Jinxuan Electronics. No se afirma el silicio exacto ni la revisión de firmware.
- No se identificó servicio BLE/GATT, ni protocolo de escritura de EQ/ANC/modo gaming, ni actualización de firmware, ni telemetría del estuche. No se implementó nada de eso y no se envían comandos adivinados.

## 6. Seguridad y privacidad

- Permisos declarados: `BLUETOOTH` y `BLUETOOTH_ADMIN` solo hasta API 30, `BLUETOOTH_CONNECT`, `POST_NOTIFICATIONS`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_CONNECTED_DEVICE` y `MODIFY_AUDIO_SETTINGS`. Sin `INTERNET`, sin ubicación, sin escaneo BLE.
- Copias de seguridad y transferencia entre dispositivos excluidas para preferencias, archivos y bases de datos.
- Códec de sesiones con validación estricta de todos los campos y límites; un archivo corrupto se descarta sin bloquear la app.
- Sin secretos, llaves ni APK en el repositorio. Sin telemetría ni envío de datos.
- La copia de diagnóstico incluye solo estado de conexión, porcentaje, hora, seguimiento y número de sesiones; excluye direcciones Bluetooth.

## 7. Documentación actualizada

- `README.md` raíz reescrito en español con estado real y pasos de compilación.
- `docs/README.md` como índice renumerado.
- Nuevos: `AUDIT-REPORT.md`, `AUDIO-ENGINE.md`, `FIRMWARE-OTA.md`, `BUILD-AND-INSTALL.md`.
- Actualizados: `ARCHITECTURE.md`, `BATTERY-AUTONOMY.md`, `BATTERY-IMPLEMENTATION.md`, `BLUETOOTH-PROTOCOL.md`, `DECISIONS.md`, `GATT-MAP.md`, `HARDWARE.md`, `IMPLEMENTATION-PLAN.md`, `KNOWN-LIMITATIONS.md`, `PRODUCT-EXPERIENCE.md`, `SECURITY.md`, `TESTING.md`, `API-REFERENCES.md`.
- Se mantienen `RESEARCH-LOG.md`, `REVERSE-ENGINEERING.md`, `CAPTURE-PROCEDURE.md` y `REFERENCE-APP.md` como registro y metodología; sus afirmaciones de capturas no se alteraron.

## 8. Verificación ejecutada

Todo lo de esta sección se ejecutó el 30 de diciembre de 2026 en Windows 11 con PowerShell, JDK Eclipse Temurin `17.0.21.1`, Gradle 8.9, Android Gradle Plugin 8.7.3, Kotlin 2.0.21, Android SDK Platform 35, Build-Tools 35.0.0 y Platform-Tools con ADB 37.0.3. Los resultados son los de la última ejecución completa, posterior a la corrección de lint y a la fijación de `buildToolsVersion = "35.0.0"`.

### 8.1 Entorno y red

- `dl.google.com` y `maven.google.com` no fueron accesibles desde esta red. Las dependencias se resolvieron con un script de inicialización de Gradle ubicado en el directorio temporal del entorno (no forma parte del repositorio) que añade un repositorio Maven local y el espejo público de Tencent. El repositorio no contiene URLs de espejos ni credenciales; `settings.gradle.kts` conserva `google()` y `mavenCentral()`.
- Los artefactos grandes se obtuvieron con `curl.exe` y se copiaron al repositorio Maven local del entorno porque las descargas largas de Gradle se cortaban por `Connection reset`, `Read timed out` y fallos de DNS.
- No se modificaron la caché de Gradle ni los archivos de configuración del proyecto salvo lo indicado en el apartado 8.6.

### 8.2 Comando ejecutado

```powershell
gradle --init-script <script-temporal> --console=plain --no-daemon `
  testDebugUnitTest assembleDebug lintDebug assembleRelease
```

Resultado: `BUILD SUCCESSFUL in 1m 41s` (última ejecución con todas las tareas en verde; la ejecución limpia previa con `clean testDebugUnitTest assembleDebug lintDebug` también terminó en `BUILD SUCCESSFUL`).

### 8.3 Pruebas unitarias JVM (`testDebugUnitTest`)

| Suite | Pruebas | Fallos | Errores | Omitidas |
|---|---:|---:|---:|---:|
| `com.onehora.connect.audio.EqCurvesTest` | 5 | 0 | 0 | 0 |
| `com.onehora.connect.battery.BatteryAutonomyCalculatorTest` | 9 | 0 | 0 | 0 |
| `com.onehora.connect.battery.BatterySessionCodecTest` | 3 | 0 | 0 | 0 |
| `com.onehora.connect.battery.BatterySessionLedgerTest` | 9 | 0 | 0 | 0 |
| `com.onehora.connect.battery.IphoneAccevBatteryParserTest` | 6 | 0 | 0 | 0 |
| **Total** | **32** | **0** | **0** | **0** |

Durante la puesta a punto se corrigió una llamada de prueba a `SessionLedger` (`idFactory` es parámetro con nombre, no argumento final) sin debilitar ninguna aserción.

### 8.4 Análisis estático (`lintDebug`)

Resultado final en `app/build/reports/lint-results-debug.txt`: `No issues found.` (0 errores, 0 advertencias). En la primera pasada lint detectó un error real (`ProduceStateDoesNotAssignValue` en `DevicePanels.kt`) y 8 advertencias; se corrigieron así:

- `DevicePanels.kt`: el reloj de la sesión activa dejó de usar `produceState` y ahora usa `remember` + `mutableLongStateOf` + `LaunchedEffect`.
- `MainActivity.kt`: la referencia a `Manifest.permission.BLUETOOTH_CONNECT` quedó centralizada en una función con `@SuppressLint("InlinedApi")`; los llamadores solo la usan tras comprobar API 31+.
- `Aut212BluetoothMonitor.kt`: `registerProtectedReceiver` lleva `@SuppressLint("UnspecifiedRegisterReceiverFlag")` porque en Android 13+ ya pasa `RECEIVER_EXPORTED` y en versiones anteriores el flag no existe; el acceso obsoleto a `Bundle.get` para `Object[]` se mantiene con `@Suppress("DEPRECATION")` porque no hay captador tipado equivalente.
- `BatteryTrackingService.kt` y `Theme.kt`: se eliminaron comprobaciones de versión innecesarias con `minSdk = 26`.
- `SoundScreen.kt`: el nivel local de la banda usa `mutableFloatStateOf`.
- `ic_launcher.xml`: se añadió `<monochrome>` para iconos temáticos; la carpeta se movió de `mipmap-anydpi-v26` a `mipmap-anydpi` porque `minSdk = 26`.
- Compilación Kotlin: sin advertencias ni errores tras la última corrección.

### 8.5 APK generado

| Artefacto | Ruta | Tamaño | SHA-256 | Firma |
|---|---|---:|---|---|
| Debug | `app/build/outputs/apk/debug/app-debug.apk` | 9 734 130 bytes | `5CE0DBB68FD4CCB17BF528B5EE192690A737E59F23B18D5E4F3D3F82802E9CC2` | `apksigner`: `Verifies`; esquema v2; certificado `CN=Android Debug` |
| Release sin firmar | `app/build/outputs/apk/release/app-release-unsigned.apk` | 6 596 543 bytes | `1E80329DA191109C1C6DE2F2BBE9E589F8A66D2761344E0539288FEDEC8887AA` | `apksigner`: `DOES NOT VERIFY` (`Missing META-INF/MANIFEST.MF`); no instalable hasta firmarlo |

Esos valores corresponden a la compilación limpia de la rama auditada. Tras integrar en `main` se repitió `clean testDebugUnitTest assembleDebug lintDebug assembleRelease` con el mismo resultado (`BUILD SUCCESSFUL`, 32 pruebas correctas y `lintDebug` sin hallazgos); el APK debug regenerado midió 9 701 810 bytes (SHA-256 `05EC593A56EA8FC4DAE260BBF7677CC53DB8AB73B115C9B71E58EF4041309430`) y el release sin firmar 6 596 543 bytes (SHA-256 `889062AC0D612391A70E8090F7C67C3671A0624695995EE6321770275D53CC40`). El empaquetado no es reproducible byte a byte entre compilaciones, por eso cambian los hashes.

Verificación del APK debug con `aapt2 dump badging` y `aapt2 dump permissions`:

- Paquete `com.onehora.connect`, `versionCode 1`, `versionName 0.1.0`, etiqueta `1Hora Connect`.
- `minSdkVersion 26`, `targetSdkVersion 35`, `compileSdkVersion 35`.
- Permisos: `BLUETOOTH` y `BLUETOOTH_ADMIN` con `maxSdkVersion 30`, `BLUETOOTH_CONNECT`, `POST_NOTIFICATIONS`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_CONNECTED_DEVICE`, `MODIFY_AUDIO_SETTINGS` y el permiso interno `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` que genera AndroidX. No aparece `INTERNET`, ni permisos de ubicación, ni `BLUETOOTH_SCAN`.

### 8.6 Cambios de configuración justificados por la compilación

- `app/build.gradle.kts`: se añadió `buildToolsVersion = "35.0.0"`. Sin esa línea, AGP 8.7.3 intentó usar Build Tools 34.0.0, que el SDK no tenía, y la compilación falló antes de empezar. El SDK instalado para `compileSdk 35` incluye 35.0.0.

### 8.7 Instalación por ADB y pruebas en dispositivo

Ejecución inicial (30 de diciembre de 2026): `adb devices` devolvió la lista vacía; no hubo instalación ni pruebas en teléfono.

Ejecución posterior en dispositivo real (31 de diciembre de 2026, SM-S721U, Android 17 / SDK 37, One UI `CP2A.260605.016.S721USQSGEZL4`, ADB autorizado, AUT212 conectado por Bluetooth clásico/HFP):

- APK debug instalado por ADB (`Success`) y lanzado (`com.onehora.connect/.MainActivity`).
- HFP real recibido en One UI: la app mostró `CONECTADO`, batería `100%`, indicador `9/9` y hora de evento. Esto confirma la recepción del broadcast HFP por una app de terceros en este dispositivo.
- Permisos `BLUETOOTH_CONNECT` y `POST_NOTIFICATIONS` concedidos.
- Navegación real en Dispositivo, Sonido, Historial y Sistema sin caída.
- Sesión iniciada (modo Derecho), visible como activa, finalizada con diálogo de confirmación y guardada en historial como `Incompleta` (4 min, 100% -> 100%, motivo mostrado: falta caída/duración mínima). Persistencia local verificada.
- Seguimiento en segundo plano: al activar, servicio foreground en ejecución (`isForeground=true`, tipo `connectedDevice`, canal `aut212_battery_tracking`) y notificación publicada con acción «Detener». Al detener, diálogo de confirmación y servicio detenido (sin `ServiceRecord`). Se corrigió en código la limpieza de la notificación foreground (`stopForeground(STOP_FOREGROUND_REMOVE)` + cancelación explícita por ID) porque en una prueba previa el servicio se detenía pero quedaba un registro residual en `dumpsys notification`.
- Ecualizador local: activado en el dispositivo (`ACTIVO`), perfil Graves aplicado y valores de bandas cambiados (60 Hz +700 mB, 230 Hz +478 mB, 910 Hz +251 mB, 3.6 kHz +24 mB, 14 kHz -200 mB). No se verificó por escucha humana si el efecto es audible en la ruta Bluetooth.
- Tema claro aplicado desde Sistema; copia de diagnóstico ejecutada (portapapeles actualizado).
- `logcat`: sin FATAL/ANR de `com.onehora.connect` durante las pruebas.

No ejecutado en dispositivo: prueba de caída real de batería >=20 puntos para estimación completa, validación auditiva del EQ en BT, revisión con TalkBack/escala de fuente grande, y confirmación visual final de ausencia de notificación en la cortinilla (el servicio sí quedó detenido). No se ejecutaron pruebas instrumentadas porque el proyecto no define ninguna.

### 8.8 Verificaciones no ejecutadas

- Semgrep, SonarQube y Gitleaks no están instalados; no se instalaron sin autorización. Se hizo una búsqueda manual básica de archivos de secretos, claves, APK y patrones de credenciales en el árbol de trabajo y en archivos rastreados sin hallazgos.
- No se ejecutó auditoría automática de CVEs de dependencias; las versiones usadas son las declaradas en `app/build.gradle.kts` (AGP 8.7.3, Kotlin 2.0.21, Compose BOM 2024.12.01, entre otras).
- No se midió rendimiento real ni se ejecutó revisión con TalkBack/escala de fuente grande.
- No se ejecutaron pruebas instrumentadas porque el proyecto no define ninguna.

### 8.9 Riesgos pendientes

- La recepción HFP y el seguimiento/servicio en primer plano quedaron verificados en un SM-S721U con AUT212 conectado; falta una sesión real larga con caída de batería >=20 puntos para validar estimación de autonomía con datos reales.
- La audibilidad del ecualizador local en la ruta Bluetooth no quedó confirmada por escucha humana.
- El APK release no está firmado; para distribuir hay que crear un keystore fuera del repositorio.
- Los datos locales no están cifrados en reposo (protegidos por el sandbox y la exclusión de copias).
- El entorno de compilación dependió de un espejo público y de un script externo al repositorio debido a la red; en una red sin acceso a `dl.google.com` habría que repetir esa configuración.
