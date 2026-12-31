# Plan de pruebas y criterios de aceptación

## 1. Pruebas unitarias JVM

Ubicación: `app/src/test/java/com/onehora/connect/`.

| Archivo | Qué cubre |
|---|---|
| `battery/IphoneAccevBatteryParserTest.kt` | Payload AUT212 observado `[1,1,9]`, `8 → 90 %` y `9 → 100 %`, límites 0/4/8/9, array de cadenas, payload separado por comas, tipo de indicador desconocido, payload vacío/incompleto/fuera de rango. |
| `battery/BatteryAutonomyCalculatorTest.kt` | Estimación 90 % → 70 % en una hora = 20 puntos/h y 210 min; rechazo con una lectura, sin caída o ventana < 15 min; no estima a través de una carga; tendencia con 3 o más sesiones (línea base antigua, reciente nueva); `Confidence.MODERATE` desde 8 sesiones. |
| `battery/BatterySessionLedgerTest.kt` | Clasificación `COMPLETE`/`INCOMPLETE`/`INTERRUPTED`, confianza, autonomía extrapolada, deduplicación de lecturas, carga detectada por ascenso, modo explícito obligatorio, recuperación tras reinicio del proceso sin contar tiempo no observado, persistencia con el códec real y tendencia por modo con mínimo 3 sesiones comparables. |
| `battery/BatterySessionCodecTest.kt` | Ida y vuelta con muestras e interrupciones, campos opcionales ausentes, descarte de contenido corrupto o versión desconocida. |
| `audio/EqCurvesTest.kt` | Perfil plano en cero, graves/brillo/voz, y que el resultado nunca sale del rango `[minLevelMb, maxLevelMb]` informado por el dispositivo. |
| `mind/MindAudioCatalogTest.kt` | Catálogo por objetivo, siete colores, muestras finitas/acotadas/no silenciosas, reproducibilidad por semilla, pendientes PSD calculadas con FFT, perfil verde y fade-out de sueño. |

Las pruebas usan lógica pura de Kotlin (calculadora, reglas de sesión, libro con persistencia en memoria, códec, curvas de ecualización, generadores de ruido, FFT y envolvente de fade-out). No necesitan emulador ni teléfono. `BatterySessionCodec` no depende de Android; `SharedPreferencesSessionPersistence` sí y no se prueba en JVM.

### Comandos

Desde la raíz del repositorio en Windows, con JDK 17, Gradle 8.9 y SDK 35:

```powershell
.\gradlew.bat testDebugUnitTest
.\gradlew.bat assembleDebug
.\gradlew.bat lintDebug
```

Si el wrapper no existe en el checkout, usar Gradle 8.9 instalado localmente:

```powershell
gradle testDebugUnitTest assembleDebug
```

El APK debug se genera en `app/build/outputs/apk/debug/app-debug.apk`.

### Estado de ejecución en esta auditoría

El 30 de diciembre de 2026, con JDK 17, Gradle 8.9, AGP 8.7.3 y SDK 35, la base anterior a Mind Audio ejecutó 32 pruebas unitarias (32 correctas, 0 fallos). La suite actual añade 9 pruebas de `MindAudioCatalogTest` para un total previsto de 41; el resultado del workflow del commit vigente debe consultarse en el PR y no se debe sustituir por la cifra histórica.
- `assembleDebug`: correcto. APK en `app/build/outputs/apk/debug/app-debug.apk` (9 734 130 bytes), firmado con certificado debug (v2), verificado con `apksigner` y `aapt2`.
- `lintDebug`: `No issues found.` (0 errores, 0 advertencias).
- `assembleRelease`: correcto; genera `app-release-unsigned.apk`, sin firmar y no instalable.
- Validación en dispositivo real (31 de diciembre de 2026, SM-S721U, Android 17 / SDK 37, One UI, AUT212 conectado): instalación ADB correcta; lectura HFP real recibida (100 %, indicador 9/9); navegación de pantallas sin caída; sesión iniciada/finalizada con confirmación y persistencia en historial; seguimiento en segundo plano con servicio foreground/notificación y detención verificada; ecualizador local activado y perfiles aplicados; tema claro y copia de diagnóstico verificados. Sin FATAL/ANR en logcat.
- Pendiente en dispositivo: caída real >=20 puntos para estimación completa, audibilidad del EQ por escucha humana, revisión TalkBack/escala de fuente grande y prueba larga de autonomía.

El detalle completo, los comandos y las correcciones están en [AUDIT-REPORT.md](AUDIT-REPORT.md#8-verificación-ejecutada).

## 2. Validación en Samsung Galaxy S24 FE

| Caso | Procedimiento | Resultado esperado |
|---|---|---|
| Instalación | `adb install -r app-debug.apk` | Instalación confirmada por ADB; icono y nombre «1Hora Connect» |
| Permiso Bluetooth | Primer uso | Diálogo de «Dispositivos cercanos» (`BLUETOOTH_CONNECT`) |
| Permiso denegado | Rechazar permiso | La UI explica que falta permiso; no muestra datos inventados |
| Sin auriculares | Abrir app sin AUT212 conectado | Estado «SIN CONEXIÓN», sin porcentaje |
| Conexión previa | Conectar AUT212 antes de abrir | Perfil HFP detectado; estado conectado |
| Evento batería | Abrir app y reconectar o reiniciar auriculares | Llega broadcast y aparece porcentaje con hora |
| Izquierdo solo | Guardar derecho, conectar izquierdo | Lectura del auricular activo, contrastada con Ajustes Samsung |
| Derecho solo | Guardar izquierdo, conectar derecho | Lectura del auricular activo, contrastada con Ajustes Samsung |
| Otro dispositivo | Conectar auricular con otro nombre | No actualiza el estado AUT212 |
| Desconexión | Apagar o guardar auriculares | Estado desconectado; se marca interrupción en sesión activa |
| Diagnóstico | Copiar diagnóstico | Texto sin direcciones MAC |

### Prueba de batería derecha al 90 % (captura previa)

- El derecho fue el único auricular fuera del estuche.
- Ajustes Bluetooth de Samsung mostró 90 %.
- HCI registró `AT+IPHONEACCEV=1,1,8`.
- BTSnoop flags=1 indica controlador → host.
- Resultado esperado del parser: raw 8 → 90 %.

Esta prueba valida el segundo punto real de la escala con el hardware. **No valida** que una app Android de terceros reciba el broadcast HFP en One UI.

### Validación crítica del broadcast

Las capturas HCI prueban que el auricular emite el mensaje. No prueban que una app de terceros reciba el broadcast Android. La aceptación requiere instalar el APK en el Samsung, abrir la app y reconectar el auricular mientras el receptor está registrado.

Si no llega:
1. Verificar acción, categoría Apple Company ID 76 y extras (`Object[]`) en la versión del stack.
2. Revisar permiso `BLUETOOTH_CONNECT`, permiso emisor del receptor y restricciones de One UI.
3. Capturar `adb logcat` de la app y del servicio Bluetooth; no publicar capturas con datos personales.
4. No recurrir a APIs ocultas ni a leer HCI como solución de producción.
5. Registrar el resultado exacto para decidir una alternativa soportada.

## 3. Sesiones de autonomía e historial

1. Sin lectura HFP actual, el botón «Iniciar sesión» está deshabilitado y explica el motivo.
2. Con lectura (por ejemplo 100 %), elegir modo «Ambos» o un lado explícito e iniciar. La tarjeta muestra «EN CURSO», modo, duración y lecturas.
3. No debe poder iniciarse una segunda sesión simultánea.
4. Dejar los auriculares en uso con la app abierta (o seguimiento activo) hasta que el indicador baje de 100 a 80 o menos. Debe registrarse una muestra por cambio real de porcentaje, sin duplicados.
5. Si el porcentaje sube (carga), la sesión debe marcarse con interrupción «Carga detectada» y no contar para la tendencia.
6. Finalizar la sesión con el diálogo de confirmación. Resultado según reglas:
   - `COMPLETE` solo si duró ≥ 30 min, bajó ≥ 20 puntos, hay ≥ 2 muestras y no hubo interrupciones.
   - `INCOMPLETE` si no cumple mínimos sin interrupciones.
   - `INTERRUPTED` si hubo pausa sin servicio, servicio detenido, desconexión, carga o reinicio de proceso.
7. En Historial, la tendencia aparece solo con 3 sesiones `COMPLETE` del mismo modo. La etiqueta debe decir autonomía, no SOH.
8. Matar el proceso (Ajustes > Aplicaciones > Forzar detención) con una sesión activa y reabrir: la sesión debe aparecer como interrumpida por «Reinicio del proceso» y su fin debe ser la última muestra observada, no la hora de reapertura.
9. Girar el teléfono con una sesión abierta: no debe marcarse interrupción por la rotación.
10. Pausar la app (Inicio) sin seguimiento activo durante unos minutos: debe marcarse «App en segundo plano sin servicio» en la sesión activa.

## 4. Seguimiento en segundo plano (foreground service)

1. En Android 13+ (One UI 7), sin permiso de notificaciones, pulsar «Activar seguimiento»: debe pedir `POST_NOTIFICATIONS`; si se deniega, no se inicia y se avisa.
2. Con permiso concedido, activar: debe aparecer una notificación persistente con icono propio, título «Seguimiento de batería activo» y acción «Detener».
3. Pulsar la notificación: abre `MainActivity`.
4. Pulsar «Detener» en la notificación: el servicio se detiene, la notificación desaparece y la UI muestra «PAUSADO».
5. Detener desde la app (con confirmación): mismo resultado.
6. Salir a otra aplicación 30 minutos o más con los AUT212 en uso: comprobar si se guardan lecturas y si la notificación permanece. Si One UI mata o pausa el servicio, documentarlo como limitación real.
7. Con Bluetooth apagado o auriculares desconectados: no debe inventar porcentajes ni autonomía.
8. Rotar o recrear la actividad con el servicio activo: no debe duplicarse el monitor ni mostrar interrupción.
9. Comprobar en `adb shell dumpsys activity services com.onehora.connect` que el servicio usa tipo `connectedDevice` y se detiene limpiamente.

## 5. Ecualizador local

1. Abrir Sonido. Si el efecto no está disponible, debe verse el estado «NO DISPONIBLE» con motivo y botón «Reintentar»; no deben aparecer sliders activos.
2. Si está disponible: activar, elegir Graves/Voz/Brillo/Plano y mover bandas (pasa a Manual).
3. Reproducir música en los AUT212 y comprobar si el sonido cambia en el Galaxy S24 FE. Si no cambia por la ruta Bluetooth, registrarlo como limitación de la ruta/efecto local.
4. Cerrar y reabrir la app: el perfil, el estado y los niveles manuales deben persistir.
5. La pantalla debe indicar siempre que es un ecualizador local de Android y no del DSP del AUT212.
6. Desactivar el ecualizador y comprobar que el audio vuelve a sonar sin el efecto.

## 6. Tema, accesibilidad y UI

- Tema Automático/Claro/Oscuro desde Sistema; persiste al reiniciar la app.
- Contraste de texto, botones y estados en ambos temas.
- Escalado de fuente del sistema (100 %, 125 %, 150 %), TalkBack, objetivos táctiles ≥ 44 dp.
- Reducir animaciones del sistema (Escala de animación = 0): las transiciones y el anillo deben volverse instantáneos.
- Recorrer las cuatro secciones con scroll en pantallas de poca altura; sin recortes con barras del sistema o gestos.
- Estados vacíos en Historial, estados de permiso, sin conexión, ecualizador no disponible y sesión en curso.

## 7. Funciones futuras (no implementadas)

### AVRCP y gestos
- Diagnóstico de sesión multimedia con APIs públicas; personalización táctil fuera de alcance hasta descubrir un comando soportado.

### ANC / modo ambiente / gaming
- No disponibles. Requieren protocolo de escritura demostrado y medición reproducible de latencia.

### Firmware OTA
- Solo con firmware auténtico, formato verificado, transporte autenticado, validación de integridad, alimentación suficiente y recuperación probada. Ver [FIRMWARE-OTA.md](FIRMWARE-OTA.md).
