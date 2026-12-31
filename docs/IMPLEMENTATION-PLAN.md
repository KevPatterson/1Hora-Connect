# Plan de implementación

## Fase 1 — Conexión Bluetooth y batería HFP

- [x] Documentar observaciones HCI de HFP, AVRCP, A2DP y batería.
- [x] Crear proyecto Android Kotlin/Compose.
- [x] Implementar parser de `+IPHONEACCEV` con conversión AOSP.
- [x] Implementar monitorización pública HFP y receptor de eventos vendor-specific.
- [x] Pruebas unitarias del parser.
- [x] Generar y verificar APK debug (compilado, firmado en debug y verificado con `aapt2`/`apksigner`; detalle en [AUDIT-REPORT.md](AUDIT-REPORT.md#8-verificación-ejecutada)).
- [ ] Validar entrega del broadcast en Galaxy S24 FE / One UI.
- [ ] Comparar lecturas con Ajustes Samsung en modo izquierdo y derecho.

## Fase 2 — Consolidación, sesiones y autonomía

- [x] Monitor HFP singleton de proceso con conteo de clientes; un único recolector en `OneHoraApplication`.
- [x] `BatteryRepository` como único punto de escritura (estimación, sesiones, estado de seguimiento).
- [x] Modelo de sesión con modo explícito (`LEFT`/`RIGHT`/`BOTH`), muestras, interrupciones, integridad y confianza.
- [x] Reglas de integridad: `COMPLETE` con ≥ 30 min, ≥ 20 puntos de caída, ≥ 2 muestras y sin interrupciones; `INCOMPLETE`/`INTERRUPTED` en caso contrario.
- [x] Recuperación de sesión activa tras muerte de proceso como `INTERRUPTED`/`PROCESS_RESTART`.
- [x] Persistencia local versionada (`SharedPreferences` privadas) sin MAC y con validación de datos corruptos.
- [x] Tendencia de autonomía por modo comparable, con línea base antigua y reciente nueva, mínimo 3 sesiones válidas y confianza limitada.
- [x] Foreground service `connectedDevice` opcional, con permiso `POST_NOTIFICATIONS` en Android 13+, notificación con acción Detener, `startForeground` tipado en Android 14+ y captura de fallos.
- [x] Pruebas unitarias de calculadora, sesiones, códec y curvas (32 pruebas, 0 fallos).
- [x] `lintDebug` sin errores ni advertencias y compilación debug y release sin advertencias de Kotlin.
- [ ] Validación en dispositivo real de sesiones, historial y seguimiento en segundo plano (sin dispositivo ADB en esta auditoría).

## Fase 3 — Motor de audio local

- [x] Ecualizador local con `android.media.audiofx.Equalizer` sobre sesión global, perfiles y bandas reales del dispositivo, persistencia local y estado honesto de no disponibilidad.
- [x] Diferenciar explícitamente el EQ local de Android del DSP interno de los AUT212.
- [x] Pruebas unitarias de curvas y límites.
- [ ] Verificar en Galaxy S24 FE si el efecto es audible en la ruta Bluetooth y documentarlo (pendiente: sin dispositivo ADB).
- [ ] ANC, modo ambiente, modo gaming y EQ del firmware: fuera de alcance hasta demostrar protocolo.

## Fase 4 — Interfaz premium

- [x] Cuatro secciones: Dispositivo, Sonido, Historial y Sistema.
- [x] Temas claro/oscuro/automático con preferencia persistente y paletas con contraste.
- [x] Diseño sin rejillas repetitivas de tarjetas: hero ilustrativo, anillo de batería, tipografía editorial, paneles con jerarquía.
- [x] Estados de carga, vacío, error, permiso y confirmación; feedback con Toast.
- [x] Animaciones sutiles (Crossfade, anillo, pulso de estado) respetando animaciones desactivadas del sistema.
- [x] Componentes compartidos y archivos divididos (≤ 500 líneas).
- [ ] Revisión visual y de accesibilidad en Galaxy S24 FE con capturas reales (pendiente: sin dispositivo ADB).

## Fase 5 — Seguridad y documentación

- [x] `allowBackup=false`, reglas de backup/extracción que excluyen todos los dominios, `usesCleartextTraffic=false`, sin permiso `INTERNET`, sin MAC.
- [x] Documentación técnica completa en `docs/` (arquitectura, batería, autonomía, audio, OTA, seguridad, pruebas, compilación, auditoría).
- [x] `lintDebug` de Android sin hallazgos.
- [ ] Auditoría estática con Semgrep/SonarQube/Gitleaks (herramientas no instaladas; no se instalaron sin autorización; solo se hizo una búsqueda manual básica de secretos sin hallazgos).

## Fase 6 — Investigación de protocolo propietario (futura)

- [x] Incorporar inspector GATT explícito de solo lectura, limitado al AUT212 identificado por HFP.
- [x] Enumerar servicios y características BLE/GATT y mostrar propiedades sin escribir ni activar notificaciones.
- [x] Probar únicamente Battery Service `0x180F` / Battery Level `0x2A19` si aparece y es legible.
- [x] Añadir cancelación, timeout, cierre del GATT y tests del formateador/validador estándar.
- [ ] Ejecutar el inspector en Galaxy S24 FE con AUT212 y guardar la evidencia de los servicios realmente expuestos.
- [ ] Registrar UUID, propiedades y valores observados, distinguiendo evidencia de hipótesis.
- [ ] Sin escrituras, OTA, ANC ni comandos gaming hasta verificar protocolo y recuperación.

## Fase 7 — Calidad de datos y ecualización

- [x] Romper la ventana de muestras del estimador en una desconexión HFP para no calcular una tasa de descarga atravesando un intervalo sin telemetría; conservar el historial de sesiones.
- [x] Mostrar la antigüedad relativa del último informe HFP, diferenciando un valor recibido previamente de una lectura instantánea.
- [x] Añadir compensación opcional de headroom al EQ local, persistente y con límites del efecto Android.
- [x] Aclarar que los perfiles incluidos son curvas genéricas y no una calibración AutoEQ medida del AUT212.
- [x] Añadir pruebas unitarias de formato de antigüedad, headroom y parsing de metadatos GATT.
- [x] Permitir guardar hasta 20 presets EQ locales con nombre, aplicarlos y eliminarlos.
- [x] Validar la compatibilidad de un preset por frecuencias centrales y cantidad de bandas antes de aplicarlo.
- [ ] Verificar auditivamente el headroom y el efecto EQ en Galaxy S24 FE / One UI.

## Criterios de aceptación de batería y sesiones

- La app detecta un dispositivo ya conectado llamado `1HORA-AUT212`.
- Actualiza el porcentaje solo desde un evento HFP válido; no inventa valores antes del primer evento.
- Limpia el estado de batería al desconectar.
- Las sesiones solo se inician con modo explícito y lectura real; la tendencia solo usa sesiones completas del mismo modo.
- El seguimiento en segundo plano cumple permisos y notificación de Android 13–15.
- Todo lo anterior debe confirmarse en el Samsung Galaxy S24 FE con el APK instalado.
