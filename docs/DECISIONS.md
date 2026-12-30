# Registro de decisiones técnicas y de producto

| ID | Decisión | Motivo | Estado |
|---|---|---|---|
| D-001 | Aplicación Android nativa con Kotlin | Acceso directo a perfiles Bluetooth y APIs del sistema | Adoptada |
| D-002 | Jetpack Compose para la UI | UI declarativa, componentes y animación coherentes | Adoptada |
| D-003 | Sound Connect como referencia mínima de calidad | Referencia de panel de dispositivo, batería, audio y diagnóstico | Adoptada |
| D-004 | Identidad visual original de 1Hora Connect | Inspiración funcional sin copiar marca, assets o pantallas propietarias | Adoptada |
| D-005 | UI premium desde la primera versión | La experiencia visual forma parte del requisito principal | Adoptada |
| D-006 | Usar HFP `+IPHONEACCEV` como primera vía de batería | Mensaje observado en las capturas del AUT212 | Implementada, pendiente de prueba app real |
| D-007 | Escala de batería según conversión AOSP | Evita interpretar 9 como 9 %; AOSP lo convierte a 100 % | Adoptada |
| D-008 | Mostrar la batería del AUT212 conectado | El usuario verificó en Samsung que se muestra la batería del auricular conectado | Adoptada |
| D-009 | No inventar batería independiente doble o del estuche | No hay dos identificadores simultáneos ni telemetría del estuche confirmados | Adoptada |
| D-010 | No utilizar BLE/GATT como base hasta encontrar evidencia | Las capturas no muestran un canal ATT/GATT utilizable | Adoptada |
| D-011 | No usar APIs Bluetooth ocultas | Portabilidad, compatibilidad con SDK público y políticas Android | Adoptada |
| D-012 | No escribir comandos propietarios desconocidos | Riesgo de bloqueo, corrupción o pérdida de emparejamiento/firmware | Adoptada |
| D-013 | No implementar OTA sin firmware/protocolo auténticos y recuperación | Evitar inutilizar los auriculares | Adoptada |
| D-014 | No publicar bugreports ni HCI completos | Pueden contener identificadores y datos privados | Adoptada |
| D-015 | Las funciones no verificadas se presentan como investigación | Transparencia frente al usuario | Adoptada |

## Principios permanentes

1. Evidencia antes de implementación de un control.
2. Un dato desconocido no se sustituye por una simulación.
3. Una función de software local se distingue claramente de un ajuste almacenado en el firmware del auricular.
4. Las limitaciones de Android y One UI forman parte del diseño, no se ocultan en documentación secundaria.
5. Toda función visible en la UI debe tener un comportamiento real, o identificarse claramente como pendiente.
6. La documentación se actualiza junto con el código y conserva los resultados negativos y sus condiciones.
