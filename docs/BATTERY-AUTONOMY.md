# Autonomía, sesiones y tendencia de batería

## Tres conceptos que no se mezclan

1. **Autonomía restante estimada:** proyección basada en la tasa de descarga observada en las últimas horas.
2. **Duración real de una sesión:** tiempo entre el inicio y el fin de una sesión declarada por el usuario, con su porcentaje inicial y final.
3. **Tendencia de autonomía:** comparación de sesiones completas y comparables a lo largo del tiempo. Es un indicador de comportamiento; **no es salud química de la batería (SOH)** y la app nunca la etiqueta así.

## Evidencia HFP disponible

Las capturas del Galaxy S24 FE muestran `AT+IPHONEACCEV=1,1,N`:

- `N=9` → 100 %, observado en capturas iniciales.
- `N=8` → 90 %, observado con el auricular derecho solo y contrastado con Ajustes Bluetooth de Samsung.

Android/AOSP convierte el indicador 0..9 en `(N + 1) * 10` (10..100 %). La escala tiene pasos de 10 puntos; el mensaje HFP no incluye lado (izquierdo/derecho) ni capacidad en mAh, ciclos, temperatura o resistencia interna. La batería del estuche no se ha observado.

## Estimación de autonomía restante

`BatteryAutonomyCalculator.estimate(samples, nowMillis)`:

1. Usa muestras de las últimas 12 horas, ordenadas y sin duplicados exactos.
2. Si hubo un ascenso de porcentaje (carga), descarta todo lo anterior al último ascenso para no mezclar carga y descarga.
3. Exige al menos dos lecturas separadas 15 minutos o más, caída neta positiva y porcentaje final mayor que 0.
4. Calcula puntos porcentuales por hora y proyecta `porcentaje actual / tasa * 60` minutos.
5. Si no hay base suficiente devuelve `Confidence.INSUFFICIENT` y no muestra tiempo.

Confianza de la estimación: `LOW` con caída medible; `MODERATE` con 4 o más lecturas y al menos 1 hora; `GOOD` con 6 o más lecturas y al menos 2 horas. Es una tasa lineal simple que no compensa volumen, códec, llamadas, temperatura ni uso mono/estéreo.

`BatteryAutonomyTracker` guarda como máximo 500 muestras de los últimos 30 días en `SharedPreferences` privadas (`battery_autonomy_v1`): solo porcentaje y timestamp, sin direcciones MAC.

## Sesiones de uso

Implementadas en `battery/BatterySession.kt`, `SessionLedger.kt`, `SessionCodec.kt` y `BatteryRepository.kt`.

### Modelo

Cada `BatterySession` guarda:

- `id`: UUID local.
- `mode`: `LEFT`, `RIGHT` o `BOTH`, **elegido explícitamente por el usuario**. HFP no informa el lado; no se deduce por MAC ni por nombre.
- `startedAtMillis`, `endedAtMillis`.
- `startBatteryPercent`, `endBatteryPercent`.
- `samples`: lista de `(timestampMillis, percent)`.
- `interruptions`: tipo y momento (`MONITORING_PAUSED`, `SERVICE_STOPPED`, `DEVICE_DISCONNECTED`, `CHARGING_DETECTED`, `PROCESS_RESTART`).
- `integrity`: `ACTIVE`, `COMPLETE`, `INCOMPLETE` o `INTERRUPTED`.
- `confidence`: `INSUFFICIENT`, `LOW`, `MODERATE` o `GOOD`.

### Inicio, registro y cierre

- No se puede iniciar sin una lectura HFP real (`BatteryUnavailable`) ni con otra sesión activa (`AlreadyActive`).
- Cada cambio real de porcentaje se añade como muestra. Un valor repetido no se duplica. Un ascenso de porcentaje añade `CHARGING_DETECTED`.
- Las interrupciones se registran una sola vez por tipo.
- Al finalizar se calcula la caída, la duración y la integridad con `BatterySessionRules.finalizeSession`.

### Reglas de integridad y confianza

- `COMPLETE`: sin interrupciones, caída ≥ 20 puntos, duración ≥ 30 minutos y al menos 2 muestras.
- `INCOMPLETE`: se cierra sin cumplir esos mínimos.
- `INTERRUPTED`: tiene alguna interrupción (pausa de monitorización sin servicio, servicio detenido, desconexión, carga detectada o reinicio de proceso).
- Confianza de una sesión completa: `LOW` por defecto; `MODERATE` con ≥ 60 minutos y caída ≥ 30 puntos; `GOOD` con ≥ 120 minutos y caída ≥ 50 puntos.
- Solo `COMPLETE` con caída positiva y confianza distinta de `INSUFFICIENT` es `isUsableForTrend`.

### Recuperación tras muerte del proceso

Al arrancar, `BatteryRepository` llama a `SessionLedger.recoverActiveSessions`. Si en disco quedó una sesión `ACTIVE` de un proceso anterior, se marca `PROCESS_RESTART`, se finaliza usando como fin el timestamp de la última muestra observada (no se cuenta el tiempo no observado) y queda `INTERRUPTED`. `SessionLedger` admite como máximo 200 sesiones.

### Persistencia y privacidad

`BatterySessionCodec` usa un formato de líneas versionado (`1`) en `SharedPreferences` privadas (`battery_sessions_v1`). Incluye validación de id, enums, rangos de porcentaje, timestamps, contadores máximos (5000 muestras, 100 interrupciones) y descarte seguro de contenido corrupto. No se guardan direcciones MAC, nombres de dispositivo ni identificadores de red. El códec es Kotlin puro para poder probarse en JVM.

## Tendencia de autonomía

`BatteryAutonomyCalculator.enduranceTrend(runtimes)` recibe duraciones ya ordenadas de la más antigua a la más reciente:

- Ignora valores ≤ 0 y exige al menos 3 sesiones.
- Toma como línea base el primer tercio (las sesiones más antiguas) y como reciente el último tercio (las más nuevas), con `max(1, n/3)` sesiones por grupo.
- Calcula `retainedPercent = reciente / líneaBase * 100`, limitado a 0..200.
- Confianza `LOW` con 3–7 sesiones y `MODERATE` con 8 o más; nunca `GOOD` en la tendencia.

`sessionEnduranceTrend(sessions, mode)` filtra por modo, usa solo sesiones `isUsableForTrend`, ordena por `startedAtMillis` y normaliza cada una a 100 puntos de batería: `duración / caída * 100`. Es una extrapolación lineal de autonomía, no una capacidad medida.

En la pantalla Historial se elige modo (Izquierdo / Derecho / Ambos). Mientras no hay 3 sesiones válidas se muestra un estado de aprendizaje con el progreso (0–3); con tendencia se muestran línea base, reciente, porcentaje retenido, sesiones válidas y confianza. Las sesiones incompletas o interrumpidas se listan con su motivo pero no alimentan la tendencia.

## Seguimiento en segundo plano

`BatteryTrackingService` es un foreground service de tipo `connectedDevice`:

- Se inicia solo por acción del usuario desde Dispositivo, con confirmación al detenerlo.
- En Android 13+ exige `POST_NOTIFICATIONS` concedido para poder mostrar la notificación; si se deniega, no se inicia y se explica en pantalla.
- Muestra notificación persistente con icono propio y acción «Detener», y abre la app al pulsarla.
- Mantiene el monitor HFP compartido; las lecturas las registra el recolector único de `OneHoraApplication`, no el servicio.
- `START_STICKY` permite que Android lo recree tras una muerte de proceso; no garantiza ejecución ininterrumpida.
- Al detenerse sin otro cliente del monitor, marca `SERVICE_STOPPED` en la sesión activa si existe.

Limitaciones honestas: la entrega del broadcast HFP en segundo plano por One UI sigue pendiente de prueba real en el Galaxy S24 FE; el ahorro de energía del fabricante puede pausar el servicio; los huecos de observación no se interpolan.

## Pruebas unitarias

- `BatteryAutonomyCalculatorTest`: estimación, rechazo sin datos/tiempo/caída, transición de carga, orden cronológico de tendencia (línea base antigua, reciente nueva) y confianza moderada con 8 sesiones.
- `BatterySessionLedgerTest`: clasificación completa/incompleta/interrumpida, carga, modo obligatorio, recuperación tras reinicio, persistencia, tendencia por modo y rechazo con menos de 3 sesiones comparables.
- `BatterySessionCodecTest`: ida y vuelta con muestras e interrupciones, campos opcionales ausentes y descarte de contenido corrupto.
- `IphoneAccevBatteryParserTest`: payloads válidos, límites y malformados.
