# Limitaciones conocidas

Este archivo evita que futuras contribuciones conviertan ausencias de evidencia en afirmaciones absolutas.

## Telemetría

- La batería del auricular conectado aparece en Ajustes Bluetooth de Samsung según las pruebas del usuario y se observó el mensaje HFP `+IPHONEACCEV` en capturas de ambos ensayos individuales.
- Ya se han observado dos niveles distintos: raw 9 (100 %) en capturas anteriores y raw 8 (90 %) en una prueba con el auricular derecho solo. El usuario confirmó que Samsung mostraba 90 % durante esa captura.
- El mensaje `+IPHONEACCEV` no contiene un campo left/right. La UI habla de batería del auricular conectado y exige que el usuario elija el modo de sesión (`LEFT`/`RIGHT`/`BOTH`); no se deduce el lado por MAC ni por nombre.
- El nivel del estuche no se ha visto en los registros HCI y la app lo muestra como «en estudio».
- El indicador HFP Apple va de 0 a 9 y Android AOSP lo convierte a 10–100 % en pasos de diez puntos; no es un porcentaje exacto continuo ni capacidad en mAh, ciclos o temperatura.
- Si la app arranca cuando el stack ya consumió el evento inicial, puede quedar «esperando lectura» hasta el siguiente informe; no se usa el método oculto `getBatteryLevel()`.

## Bluetooth

- En las capturas previas no se consiguió publicidad BLE identificable ni un enlace ATT/GATT utilizable. Esto no demuestra que el AUT212 no tenga BLE.
- La app incorpora ahora un inspector BLE/GATT de solo lectura, ejecutado a petición del usuario sobre el dispositivo ya identificado por HFP. Aún no se ha validado físicamente en AUT212; no hay UUID de servicios del modelo confirmados. Ver [GATT-MAP.md](GATT-MAP.md).
- El inspector consulta únicamente Battery Level estándar (`0x2A19`) si el dispositivo expone Battery Service (`0x180F`) con propiedad READ. Un valor obtenido no se atribuye a L/R/estuche sin otra evidencia.
- A2DP AAC y HFP mSBC son resultados de las sesiones capturadas, no promesas de negociación universal.
- El nombre Bluetooth `1HORA-AUT212` no es autenticación criptográfica; un dispositivo emparejado con el mismo nombre podría enviar eventos. El impacto se limita a mostrar un porcentaje o marcar interrupción, sin escrituras.

## Sesiones y autonomía

- La estimación de autonomía restante es lineal, basada en cambios reales del indicador HFP en las últimas 12 horas; no compensa volumen, códec, llamadas, temperatura ni modo mono/estéreo.
- La tendencia compara sesiones completas del mismo modo normalizadas a 100 puntos; es una referencia de autonomía, no salud química de la batería (SOH). Nunca se etiqueta como SOH.
- La escala de 10 puntos obliga a extrapolar; con caídas de 20 puntos o más el error de redondeo es acotado pero real.
- Una sesión necesita al menos 30 minutos y 20 puntos de caída sin interrupciones para ser `COMPLETE`; el usuario debe usar los auriculares ese tiempo.
- Si el proceso muere con una sesión activa, la sesión se recupera como `INTERRUPTED` y el tiempo no observado no se cuenta.
- Pausar la app sin seguimiento activo marca `MONITORING_PAUSED`: las sesiones largas requieren el seguimiento en segundo plano.
- El seguimiento depende de que One UI no restrinja el foreground service ni la entrega del broadcast HFP; está pendiente de prueba real en el Galaxy S24 FE.
- Los datos locales no están cifrados en reposo; quedan protegidos por el sandbox de Android y la exclusión de copias. Si se requiere cifrado adicional, debe evaluarse como cambio aparte.

## Controles

- AVRCP PLAY, PAUSE, FORWARD y BACKWARD están identificados en capturas. Esto demuestra el envío de comandos multimedia estándar desde el auricular, no que una app pueda reconfigurar la asignación táctil.
- HFP `AT+BVRA` se observó en una sesión; no demuestra que todas las secuencias de pulsación se hayan comprendido.

## Audio y firmware

- No se encontró protocolo de escritura de EQ, ANC, ambiente, modo gaming o firmware. La UI los muestra como «no disponible», «sin protocolo» o «sin validar»; no hay controles falsos.
- El ecualizador local usa `android.media.audiofx.Equalizer` sobre la sesión global del teléfono. Puede afectar a otros auriculares conectados y algunas rutas Bluetooth con offload, audio directo o apps con sesión propia pueden ignorarlo. Que el efecto figure «ACTIVO» no garantiza cambio audible en todos los escenarios; falta validarlo en el Galaxy S24 FE.
- Un ecualizador Android local no equivale a escribir la EQ del DSP interno.
- Un cambio de baja latencia solo puede anunciarse después de identificar un control válido y medir el resultado.
- OTA está fuera de alcance hasta que haya firmware legítimo, formato, transporte, protección de integridad y recuperación comprobados. Ver [FIRMWARE-OTA.md](FIRMWARE-OTA.md).

## Entrega Android

- La API pública de broadcast vendor-specific existe en Android. Aún no se ha probado en el Galaxy S24 FE que una app de terceros reciba el evento exacto de batería.
- Samsung puede modificar el comportamiento del stack y la entrega de eventos, tanto en primer plano como en segundo plano.
- La recepción con la pantalla apagada y bajo ahorro de energía extremo no está garantizada por Android ni por One UI.
- El modo de tema claro puede requerir ajustes visuales tras revisión en pantalla real.
- En la auditoría del 30 de diciembre de 2026 el proyecto compiló, las 32 pruebas unitarias pasaron y `lintDebug` quedó sin hallazgos; el APK debug se generó y verificó. Sin embargo, no había ningún dispositivo ADB conectado, así que la instalación y todas las pruebas en el Galaxy S24 FE / One UI siguen pendientes. Ver [AUDIT-REPORT.md](AUDIT-REPORT.md#8-verificación-ejecutada).
