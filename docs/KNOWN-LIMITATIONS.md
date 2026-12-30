# Limitaciones conocidas

Este archivo evita que futuras contribuciones conviertan ausencias de evidencia en afirmaciones absolutas.

## Telemetría

- La batería del auricular conectado aparece en Samsung Settings según las pruebas del usuario y se observó el mensaje HFP `+IPHONEACCEV` en capturas de ambos ensayos individuales.
- Ya se han observado dos niveles distintos: raw 9 (100 %) en capturas anteriores y raw 8 (90 %) en una nueva prueba con el auricular derecho solo. El usuario confirmó que Samsung mostraba 90 % durante esta última captura.
- El mensaje `+IPHONEACCEV` no contiene un campo left/right. La identidad Bluetooth lógica observada fue la misma en las sesiones individuales. La UI debe hablar de batería del auricular conectado, no de dos porcentajes simultáneos.
- El nivel del estuche no se ha visto en los registros HCI.
- El indicador HFP Apple va de 0 a 9 y Android AOSP lo convierte a 10–100 % en pasos de diez puntos; no es un porcentaje exacto continuo.

## Bluetooth

- No se consiguió publicidad BLE identificable ni un enlace ATT/GATT utilizable en las condiciones de búsqueda/captura realizadas.
- Esto no demuestra que el AUT212 no tenga BLE.
- No se ha documentado ningún UUID GATT ni característica de escritura.
- A2DP AAC y HFP mSBC son resultados de las sesiones capturadas, no promesas de negociación universal.

## Controles

- AVRCP PLAY, PAUSE, FORWARD y BACKWARD están identificados en capturas.
- Esto demuestra el envío de comandos multimedia estándar desde el auricular, no que una app pueda reconfigurar la asignación táctil.
- HFP `AT+BVRA` se observó en una sesión; no demuestra que todas las secuencias de pulsación se hayan comprendido.

## Audio y firmware

- No se encontró protocolo de escritura de EQ, ANC, ambiente, modo gaming o firmware.
- Un ecualizador Android local no equivale a escribir la EQ del DSP interno.
- Un cambio de baja latencia solo puede anunciarse después de identificar un control válido y medir el resultado.
- OTA está fuera de alcance hasta que haya firmware legítimo, formato, transporte, protección de integridad y recuperación comprobados.

## Entrega Android

- La API pública de broadcast vendor-specific existe en Android.
- Aún no se ha probado en el Galaxy S24 FE que una app de terceros reciba el evento exacto de batería.
- Samsung puede modificar el comportamiento del stack y la entrega de eventos.
- La app actual escucha mientras está en primer plano. La recepción en background y la persistencia no están implementadas.
