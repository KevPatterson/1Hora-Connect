# Motor de audio y ecualizador local

## Resumen

1Hora Connect incluye un ecualizador local implementado con la API pública `android.media.audiofx.Equalizer` sobre la sesión de audio global (`audioSession = 0`). Afecta al audio que reproduce el teléfono; no modifica el DSP interno de los auriculares AUT212.

## Evidencia y límites del hardware

- Las capturas HCI revisadas muestran Bluetooth Classic con HFP, A2DP y AVRCP. No muestran un servicio BLE/GATT ni un comando HFP propietario para escribir EQ, ANC, modo ambiente o modo gaming.
- El módulo Bluetrum AB5716D (familia asociada al producto) puede tener capacidades de DSP/EQ en su hoja de producto, pero eso no demuestra que el firmware concreto del AUT212 exponga un protocolo de escritura.
- Por tanto, ninguna opción de la app se presenta como «EQ del AUT212», «ANC» o «modo gaming». Esas funciones aparecen como no disponibles o sin protocolo verificado.

## Implementación

### Curvas (`audio/EqCurves.kt`)

`EqCurves.levelMb(profile, centerHz, minLevelMb, maxLevelMb)` calcula la ganancia en milibeles para una banda y la limita al rango que informa el dispositivo. Es lógica pura y se prueba en JVM.

- `FLAT`: 0 mB en todas las bandas.
- `BASS`: refuerza graves (aproximadamente +700 mB en 60 Hz) y atenúa agudos (hasta -200 mB en el extremo alto).
- `VOCAL`: campana centrada en la zona media (posición 0,55 en escala logarítmica) con hasta +570 mB y una ligera atenuación en los extremos.
- `BRIGHT`: atenúa graves (-150 mB en 60 Hz) y realza agudos (hasta +700 mB en 14 kHz).
- `MANUAL`: conserva los niveles elegidos por el usuario.

Las frecuencias centrales reales no se inventan: se leen de `Equalizer.getCenterFreq(band)` y se convierten de milihercios a hercios. El rango de niveles se lee de `Equalizer.getBandLevelRange()`.

### Efecto y persistencia (`audio/LocalEqualizer.kt`)

- Abre el efecto cuando se compone la pantalla principal de la app (`LocalEqualizer.get(context)` en `MainActivity`), no al arrancar el proceso; si la app se abre sin sesión de audio disponible, la pantalla Sonido ofrece «Reintentar».
- Si el sistema no expone el efecto, no hay bandas o el rango es inválido, el estado queda como no disponible con un motivo visible y un botón «Reintentar». No se simula un ecualizador que no se puede aplicar.
- Al activar o desactivar el efecto se guarda la preferencia y se aplica `effect.enabled`.
- Cambiar de perfil aplica la curva a todas las bandas y guarda el perfil. Mover una banda cambia el perfil a `MANUAL` y guarda los niveles personalizados.
- Los perfiles `BASS`, `VOCAL` y `BRIGHT` son curvas genéricas calculadas a partir de frecuencias centrales y no están basados en una medición de respuesta acústica del AUT212. No se presentan como AutoEQ del modelo.
- La compensación opcional de headroom calcula el mayor realce positivo solicitado y resta esa cantidad a todas las bandas antes de aplicarlas. La UI conserva los niveles solicitados para edición, muestra la atenuación preventiva y permite desactivar la compensación.
- La compensación de headroom no es un limitador dinámico ni garantiza ausencia absoluta de clipping. El rango mínimo que informe el efecto Android puede limitar la atenuación de alguna banda.
- Los ajustes se guardan en `SharedPreferences` privadas (`local_equalizer_v1`), sin copia en la nube y sin salir del teléfono.
- Se pueden guardar hasta 20 presets personalizados con nombre. Cada preset conserva las frecuencias centrales y niveles que Android expuso al guardarlo; al aplicarlo se exige una coincidencia exacta de frecuencias y cantidad de bandas. No se remuestrea ni se inventa una correspondencia cuando la topología del efecto cambia.
- Los presets del usuario no están asociados al firmware ni se envían a los auriculares. Pueden reemplazarse por nombre (sin distinguir mayúsculas/minúsculas) y eliminarse desde la pantalla Sonido.
- La UI presenta los niveles en dB (100 mB = 1 dB); internamente se conservan los milibeles que utiliza la API Android.

### Permiso

`MODIFY_AUDIO_SETTINGS` es un permiso normal de instalación, no requiere diálogo en tiempo de ejecución. No se solicita `RECORD_AUDIO` porque la app no captura audio.

## Limitaciones reales

- El efecto se aplica a la sesión de audio global del teléfono, no por aplicación ni por dispositivo Bluetooth.
- Algunos fabricantes ignoran `AudioEffect` en rutas Bluetooth con procesamiento en offload, en audio directo o en reproductores con sesión propia.
- El resultado acústico depende del códec, del volumen y de la app que reproduce. No hay medición de respuesta en frecuencia del auricular.
- Que el efecto esté «activo» en Android no garantiza que el sonido cambie en los AUT212 en todos los escenarios. Esto debe validarse en el Galaxy S24 FE / One UI con música real antes de afirmarlo.
- El ecualizador local no pretende sustituir una app del fabricante ni ajustar el DSP del auricular.

## Seguridad y privacidad

- No se graba audio, no se abre micrófono y no se envían datos a la red.
- Los niveles se validan con `coerceIn` antes de aplicarse y se comprueba el resultado de las llamadas al efecto.
- Un fallo del sistema de audio desactiva el ecualizador de forma segura y lo comunica en pantalla.

## Pruebas

- Unitarias: `EqCurvesTest` cubre perfil plano, graves, brillo, voz, límites del rango y compensación de headroom.
- En dispositivo (pendiente de ejecución real): activar/desactivar con música en los AUT212, cambiar perfiles, mover bandas, reiniciar la app y comprobar persistencia, y verificar si el efecto afecta la salida Bluetooth en One UI. Si no la afecta, la UI debe seguir describiéndolo como ecualizador local del teléfono y no atribuirlo al auricular.
