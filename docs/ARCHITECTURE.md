# Arquitectura de la aplicación

## Stack y versiones

- Android nativo, Kotlin 2.0.21, Jetpack Compose + Material 3 (BOM 2024.12.01), con `androidx.compose.animation:animation` declarado explícitamente bajo el mismo BOM para `Crossfade`.
- Coroutines y `StateFlow` para estado reactivo; `collectAsStateWithLifecycle` en la UI.
- Bluetooth framework público (`BluetoothHeadset`, `BluetoothAdapter`), `android.media.audiofx.Equalizer`, `AudioTrack`, `AudioFocusRequest` y servicio foreground `mediaPlayback`.
- JUnit 4.13.2 para pruebas unitarias JVM.
- Android Gradle Plugin 8.7.3, Gradle 8.9, compile/target SDK 35, min SDK 26, JDK 17.

## Estructura de paquetes

```text
com.onehora.connect
├── MainActivity.kt              Actividad, permisos, ciclo de vida y composición raíz
├── OneHoraApplication.kt        Recolector único de eventos Bluetooth del proceso
├── bluetooth/
│   └── Aut212BluetoothMonitor.kt  Monitor HFP singleton con conteo de clientes
├── battery/
│   ├── IphoneAccevBatteryParser.kt  Parser puro de +IPHONEACCEV
│   ├── BatteryAutonomyTracker.kt    Muestras locales y cálculos de autonomía
│   ├── BatterySession.kt            Modelo y reglas de sesión
│   ├── SessionLedger.kt             Máquina de estados y persistencia de sesiones
│   ├── SessionCodec.kt              Códec de líneas versionado + SharedPreferences
│   ├── BatteryRepository.kt         Fachada única de estado de batería y sesiones
│   └── BatteryTrackingService.kt    Foreground service opcional
├── audio/
│   ├── EqCurves.kt              Curvas de ecualización puras
│   └── LocalEqualizer.kt        Efecto Equalizer de sesión global + persistencia
├── mind/
│   ├── ColoredNoise.kt          Perfiles PSD y generadores de siete colores
│   ├── SleepFadeEnvelope.kt     Fade-out temporizado de sesiones de sueño
│   ├── MindAudioEngine.kt       AudioTrack, preferencias por modo y Audio Focus
│   └── MindAudioService.kt      Servicio foreground mediaPlayback
└── ui/
    ├── Theme.kt                 Paletas clara/oscura, modo de tema, reduce-motion
    ├── Components.kt            Cabecera, barra de secciones, botones y paneles compartidos
    ├── Formatters.kt            Formateadores de tiempo, batería, modo y estados
    ├── Artwork.kt               Anillo de batería e ilustraciones vectoriales propias
    ├── DeviceScreen.kt          Composición de Dispositivo y tarjeta de batería
    ├── DevicePanels.kt          Sesiones, autonomía, seguimiento y conexión
    ├── SoundScreen.kt           Ecualizador local y funciones no disponibles
    ├── HistoryScreen.kt         Tendencia por modo e historial de sesiones
    └── SystemScreen.kt          Diagnóstico, tema, notificaciones, privacidad
```

## Capas y responsabilidades

### Presentación (`ui/` + `MainActivity.kt`)

- Cinco secciones: Dispositivo, Sonido, Mente, Historial y Sistema, con barra inferior accesible.
- La UI no parsea protocolo ni escribe directamente en almacenamiento de batería: lee `StateFlow` del repositorio, del monitor y del ecualizador, y llama a acciones de dominio.
- La actividad mantiene el monitor mientras está iniciada (`ON_START`/`ON_STOP`) y pide permisos de Bluetooth y notificaciones. No crea instancias propias del monitor.
- Tema claro/oscuro/automático persistido; paletas con contraste; animaciones sutiles (fundido entre secciones, anillo de batería, pulso de estado) que se desactivan si el sistema tiene las animaciones a 0 (`LocalReduceMotion`).
- Sin datos ficticios: los estados vacíos, de espera, de error y de permiso denegado se muestran de forma explícita.

### Aplicación (`OneHoraApplication.kt`)

- Crea el repositorio (que recupera sesiones `ACTIVE` de un proceso anterior como interrumpidas) y el monitor compartido.
- Mantiene un único colector de `Aut212Event`: lecturas → `BatteryRepository.recordBattery`; desconexión → `markInterruption(DEVICE_DISCONNECTED)`.
- Al estar en `Application`, las lecturas se registran tanto si la UI está visible como si solo está activo el servicio.

### Bluetooth (`Aut212BluetoothMonitor.kt`)

- Singleton de proceso con `start()`/`stop()` y conteo de clientes (actividad y servicio).
- Abre el proxy `BluetoothHeadset` y registra receptores dinámicos con permiso emisor `BLUETOOTH_CONNECT` y `RECEIVER_EXPORTED` en Android 13+ (los broadcasts de Bluetooth provienen de otro UID).
- Filtra nombre exacto `1HORA-AUT212` (comparación sin distinguir mayúsculas), comando `+IPHONEACCEV`, tipo `AT_CMD_TYPE_SET` y categoría Apple 76.
- Publica `StateFlow<Aut212Status>` y `SharedFlow<Aut212Event>`. En `stop()` definitivo limpia el estado para no mostrar lecturas antiguas como actuales.
- No abre sockets RFCOMM, no envía AT, no lee HCI y no usa APIs ocultas.

### Batería y sesiones (`battery/`)

- `BatteryRepository` es la fachada y el único punto de escritura: tracker de muestras, estimación, sesiones y estado del seguimiento.
- `SessionLedger` serializa sus mutaciones con un monitor y persiste cada cambio mediante `SessionPersistence` (implementación Android: `SharedPreferencesSessionPersistence`; pruebas: memoria/códec real).
- Las reglas de integridad y confianza son funciones puras en `BatterySessionRules`; la tendencia y la estimación son funciones puras en `BatteryAutonomyCalculator`.
- El formato de sesiones está versionado y valida todo lo leído; datos corruptos se descartan sin bloquear la app.

### Servicio (`BatteryTrackingService.kt`)

- Solo gestiona `startForeground`, canal/notificación, acción Detener, estado deseado/en ejecución y su propio conteo de cliente del monitor.
- No crea recolectores ni trackers propios.

### Audio (`audio/`)

- `EqCurves` es lógica pura; `LocalEqualizer` encapsula el efecto de Android, el rango real del dispositivo, la persistencia y los estados de error. Ver [AUDIO-ENGINE.md](AUDIO-ENGINE.md).

### Mind Audio (`mind/`)

- `ColoredNoiseGenerator` produce señales de ruido coloreado en tiempo real: blanco, rosa, marrón, azul, violeta, gris aproximado y verde de banda media.
- `MindAudioEngine` escribe PCM 48 kHz / 16-bit en `AudioTrack`, gestiona Audio Focus, temporizador, pausa/reanudación y volumen. El color seleccionado se guarda localmente.
- `MindAudioService` mantiene la reproducción en segundo plano como `mediaPlayback` con controles en notificación.
- La generación es local, no abre micrófono, no requiere Internet y no usa DSP propietario de los AUT212. La documentación de evidencia, PSD y limitaciones está en [MIND-AUDIO-RESEARCH.md](MIND-AUDIO-RESEARCH.md).

## Flujos principales

```text
Lectura HFP:
AUT212 -> stack Android -> Aut212BluetoothMonitor -> SharedFlow
  -> OneHoraApplication -> BatteryRepository -> Tracker + SessionLedger
  -> StateFlow -> UI

Servicio:
UI (toggle) -> BatteryTrackingService.start
  -> onStartCommand: startForeground + monitor.start + tracking.running=true
  -> monitor sigue recibiendo eventos aunque la actividad se detenga
  -> Detener (notificación o UI) -> onDestroy: monitor.stop + estado PAUSADO

Sesión:
UI elige modo -> repository.startSession(modo, % actual)
  -> lecturas -> ledger.recordReading
  -> fin (usuario) o interrupción (pausa sin servicio, desconexión, carga, reinicio)
  -> finalizeSession -> integrity/confidence -> historial/tendencia
```

## Concurrencia y ciclo de vida

- El monitor sincroniza `start`/`stop` y sus callbacks de proxy; los emisores `SharedFlow` usan buffer con descarte del más antiguo para no bloquear el hilo principal.
- El repositorio sincroniza las escrituras de lecturas y delega en el libro de sesiones, que usa un lock propio.
- El colector de la aplicación corre en `Dispatchers.Default` con `SupervisorJob`.
- La UI inicia el monitor en `ON_START` si hay permiso; al pausar sin servicio activo marca interrupción de sesión. En rotación no se marca porque `isChangingConfigurations` es verdadero.
- Si el permiso se concede con la actividad ya iniciada, el efecto de ciclo de vida se vuelve a ejecutar y arranca el monitor.

## Decisiones de seguridad

- La app no declara `INTERNET`, no usa BLE, no pide ubicación y no almacena MAC.
- Los datos de sesiones y preferencias quedan excluidos de copias de seguridad y transferencia.
- Los componentes exportados se reducen a la actividad launcher; el servicio es privado.
- Las entradas de almacenamiento y de permisos se validan antes de usarse. Ver [SECURITY.md](SECURITY.md).

## Estado actual y límites

- La compilación y las pruebas de este árbol deben verificarse con el entorno Android indicado en [BUILD-AND-INSTALL.md](BUILD-AND-INSTALL.md). El estado concreto de esta auditoría está en [AUDIT-REPORT.md](AUDIT-REPORT.md).
- La recepción del broadcast HFP por una app de terceros en One UI y el efecto real del ecualizador local sobre Bluetooth siguen pendientes de prueba en el Galaxy S24 FE.
