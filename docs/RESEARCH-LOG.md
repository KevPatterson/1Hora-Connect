# Registro de investigación

Este registro consolida la investigación realizada sobre los auriculares 1Hora AUT212 y el desarrollo inicial de 1Hora Connect. Su propósito es preservar tanto los resultados como las limitaciones y los experimentos que no dieron resultado.

## 1. Objetivo y alcance

Construir una aplicación Android de acompañamiento para los 1Hora AUT212, tomando Sony Sound Connect como referencia funcional y de calidad de experiencia, pero desarrollando una identidad visual original. La aplicación debe mostrar únicamente capacidades demostradas y ampliar sus funciones mediante ingeniería inversa prudente.

Funciones deseadas desde el inicio:
- Estado de conexión.
- Batería del auricular izquierdo y derecho, según la información que exponga el dispositivo conectado.
- Batería del estuche, si el protocolo la proporciona.
- Ecualizador y presets.
- Información y personalización de gestos táctiles.
- Diagnóstico Bluetooth.
- Modo gaming / baja latencia.
- Actualización de firmware, solo si aparece un protocolo auténtico y recuperable.

No se debe asumir que el chipset soporta una función solo porque figure en su hoja de datos. Una capacidad del silicio no demuestra que el fabricante la haya implementado en el firmware del producto.

## 2. Identificación del producto y hardware

- Producto físico probado: 1Hora AUT212 TWS.
- Nombre Bluetooth observado por el usuario: `1HORA-AUT212`.
- Identificación regulatoria investigada previamente: FCC ID `2A9HV-AUT212`.
- Fabricante previamente identificado en la investigación documental: Jinxuan Electronics (Hong Kong) Co., Ltd.
- Familia de chipset/módulo asociada a la investigación previa: Bluetrum AB5716D.
- Información comercial del producto: Bluetooth 6.0.

### Precaución sobre la identificación del chip

En los registros HCI aparece el Company Identifier remoto `0x0642`, asignado a Bluetrum. Esto es consistente con la investigación de hardware anterior, pero un Company Identifier no demuestra por sí solo el modelo exacto de chip, la revisión de placa ni la versión del firmware.

La investigación previa de la familia AB5716D identificó capacidades de silicio como Bluetooth BR/EDR/BLE, procesador RISC-V, DSP, EQ y memoria flash. Esas capacidades no son evidencia de que los AUT212 tengan todas esas funciones habilitadas, ni de que exista un protocolo público para controlarlas.

## 2.1. Fuentes de hardware revisadas

La documentación oficial de cumplimiento publicada por 1HORA identifica el modelo AUT212, fabricante Jinxuan Electronics (Hong Kong) Co., Ltd., FCC ID `2A9HV-AUT212` y módulo AB5716D:
- https://1hora.com/es/pages/aut212-pagina-de-cumplimiento-resolucion-737-subtel

La página de Bluetrum para AB5716D describe capacidades del módulo y la familia, incluyendo conectividad BR/EDR/BLE y procesamiento DSP/EQ:
- https://service.bluetrum.com/product/showproduct.php?id=701

Estas capacidades pertenecen al módulo. No demuestran que el firmware específico AUT212 habilite todas las características ni que exista una API externa para controlarlas.

La lista oficial Bluetooth SIG permite consultar los Company Identifiers:
- https://www.bluetooth.com/specifications/assigned-numbers/

En las capturas, `0x0642` identifica a Bluetrum. El identificador de Apple `0x004C` (decimal 76) corresponde a la extensión HFP `+IPHONEACCEV`. Son identificadores con funciones distintas y no deben confundirse.

## 3. Comportamiento físico y manual

Observaciones recogidas durante las pruebas:
- Al retirar los auriculares del estuche se encienden y se enlazan entre sí.
- El teléfono Samsung se conecta automáticamente cuando los auriculares están disponibles.
- Con un solo auricular fuera del estuche, el usuario consigue conectarlo al teléfono.
- El estuche cuenta con una pantalla que muestra información de carga.
- El usuario comprobó en los ajustes Bluetooth de Samsung que, cuando conecta solo un auricular, el porcentaje mostrado corresponde al auricular conectado.

El manual del producto fue utilizado como referencia para la operación táctil. Las acciones descritas en el material consultado incluyen controles de reproducción, cambio de pista y asistente/llamada mediante secuencias de toques o pulsación prolongada. La lectura exacta de algunas descripciones del manual estuvo condicionada por la calidad del documento; por eso las acciones físicas deben mantenerse como hipótesis hasta validarlas por separado. El resumen de controles consultado fue: toque simple para reproducir/pausar o contestar, doble toque para siguiente/cortar llamada, triple toque para anterior y pulsación prolongada para rechazar llamada/activar asistente. La correspondencia exacta puede variar según contexto de llamada y reproducción, y no se debe asumir que cada acción esté reasignable desde la app.

## 4. Primer intento: búsqueda BLE

Se utilizó nRF Connect para buscar anuncios y servicios BLE.

Resultados:
- No apareció un anuncio identificable como AUT212 mientras los auriculares estaban dentro del estuche.
- Tampoco se encontró un anuncio identificable al sacarlos y conectarlos automáticamente al Samsung.
- Entre los dispositivos mostrados aparecieron un teléfono identificado por el usuario como otro teléfono (`SUI?!!`) y un televisor. No eran los AUT212.

Interpretación correcta:
- En esas condiciones y durante esas búsquedas, no se encontró publicidad BLE utilizable de los AUT212.
- Esto no demuestra que el producto carezca de BLE, ni que no pueda utilizar BLE en otro estado de emparejamiento, durante una operación concreta o mediante otro comportamiento del firmware.
- Se decidió dejar de asumir que GATT es el camino principal y estudiar el Bluetooth clásico.

## 5. Captura HCI en Samsung

Teléfono usado: Samsung Galaxy S24 FE, Android/One UI (versión indicada por el usuario en el contexto de pruebas).

Procedimiento:
1. Activar las Opciones de desarrollador.
2. Habilitar `Bluetooth HCI snoop log`.
3. Conectar los AUT212, reproducir audio y accionar los controles táctiles.
4. Generar un bugreport desde ADB en Windows.
5. Extraer el registro HCI del ZIP.

La primera generación de bugreport tuvo problemas: el comando se inició cuando ADB no veía ningún dispositivo; después `dumpstate` permaneció activo y bloqueó nuevas generaciones. El archivo temporal que el teléfono había indicado dejó de existir. Se verificó el proceso, se reinició el teléfono para cancelar el dump atascado, se reconectó ADB y se generó un bugreport nuevo correctamente.

Ruta real del registro encontrado en el ZIP:
`FS/data/log/bt/btsnoop_hci.log`

Tamaño del primer registro extraído: aproximadamente 4.17 MB (4,173,903 bytes, según la lista de archivos mostrada por PowerShell).

No se incluyen en GitHub los ZIP ni los logs originales por motivos de privacidad.

## 6. Hallazgos de la primera captura (auriculares en uso)

### Bluetooth clásico

Se observó comunicación BR/EDR con actividad correspondiente a:

| PSM | Protocolo | Uso |
|---|---|---|
| `0x0001` | SDP | Descubrimiento de servicios |
| `0x0003` | RFCOMM | Canal de control HFP |
| `0x0017` | AVCTP | Transporte de comandos AVRCP |
| `0x0019` | AVDTP | Negociación/transporte de audio A2DP |

Esto confirmó que el teléfono y los AUT212 utilizan perfiles Bluetooth clásicos en la sesión capturada. No implica que el producto no tenga también BLE.

### Identificador Bluetooth del fabricante

- HCI Company Identifier observado: `0x0642`.
- Interpretación: Bluetrum.
- Este dato es de fabricante Bluetooth y no identifica por sí solo el chip exacto.

### Batería HFP

Mensaje observado:

```text
AT+IPHONEACCEV=1,1,9
```

Interpretación:
- Primer `1`: número de pares indicador/valor.
- Segundo `1`: tipo de indicador de batería definido para la extensión Apple `IPHONEACCEV`.
- `9`: nivel bruto en la escala del indicador.

La conversión Android AOSP observada en el código fuente es `(rawValue + 1) * 10`, por lo que 9 equivale a 100 % en la representación del sistema. Esta conversión se implementó en el parser de la aplicación.

### AVRCP

Se observaron comandos Pass Through:
- `0x44`: PLAY.
- `0x46`: PAUSE.
- `0x4B`: FORWARD / siguiente.
- `0x4C`: BACKWARD / anterior.

En el análisis de la primera captura se etiquetaron 4 comandos PLAY, 6 PAUSE, 2 FORWARD y 3 BACKWARD. Las pulsaciones y sus liberaciones son eventos separados en el protocolo; el conteo de paquetes no debe confundirse con el número de gestos físicos. Estos números describen la sesión capturada, no una garantía de que el firmware envíe siempre el mismo patrón.

En esa captura también aparecieron dos `AT+BVRA=1` y un `AT+BVRA=0`, compatibles con activación y desactivación de reconocimiento de voz HFP.

### HFP voz/asistente

También se observaron:
- `AT+BVRA=1`
- `AT+BVRA=0`

Estos comandos corresponden al control de reconocimiento de voz HFP (activación/desactivación). Son compatibles con una acción de asistente de voz, pero una captura aislada no demuestra todas las combinaciones de pulsación del manual.

### Códecs observados

- A2DP AAC: configuración aceptada en la sesión capturada.
- HFP mSBC: negociación observada para voz de banda ancha.

Son resultados de esas sesiones, no garantías de que todos los teléfonos, condiciones o códecs negocien siempre lo mismo.

## 7. Prueba de auricular izquierdo por separado

El usuario dejó el derecho dentro del estuche y conectó únicamente el izquierdo.

En la captura:
- Se estableció una conexión BR/EDR.
- Se identificaron de nuevo la actividad HFP, A2DP y AVRCP.
- Apareció el mensaje de batería `AT+IPHONEACCEV=1,1,9`.
- Se observaron tres comandos PLAY y tres PAUSE completos en la sesión analizada.

El usuario indicó que Samsung mostraba en los ajustes Bluetooth la batería del auricular conectado, en lugar de la del que permanecía en el estuche.

## 8. Prueba de auricular derecho por separado

El usuario dejó el izquierdo dentro del estuche y conectó únicamente el derecho.

En la captura:
- Se estableció la conexión Bluetooth clásica.
- Se observó la misma identidad Bluetooth lógica reportada en las sesiones individuales.
- Se volvió a observar `AT+IPHONEACCEV=1,1,9`.
- Se observaron comandos PLAY y PAUSE.
- No se identificó un campo de lado izquierdo/derecho dentro del mensaje HFP de batería.

El usuario confirmó que los ajustes Bluetooth de Samsung muestran la batería del auricular que está conectado. Esta confirmación del usuario se registra como una observación del comportamiento de Samsung; no es una propiedad deducida únicamente del formato del paquete.

No fue necesario esperar a que las baterías se descargaran para validar otro punto de la escala: la captura individual del derecho al 90 % produjo el valor bruto 8. Las pruebas con otros niveles pueden ampliar la caracterización de la granularidad, pero ya no son un bloqueo para continuar con el lector inicial.

## 8.1. Nueva prueba del auricular derecho con batería al 90 %

En una captura posterior, el usuario dejó únicamente el auricular derecho fuera del estuche y verificó que los ajustes Bluetooth de Samsung mostraban 90 % de batería.

Archivos examinados:
- `btsnoop_hci(2).log`: 161,569 bytes; 1,663 registros BTSnoop.
- `btsnoop_hci.log(1).last`: 16,507,301 bytes; 50,138 registros. Este segmento no contiene el comando `+IPHONEACCEV` de la prueba objetivo.

Hallazgo exacto en el primer archivo:
```text
AT+IPHONEACCEV=1,1,8
```

El registro HCI ACL que contiene el mensaje tiene `flags = 1`. En BTSnoop para HCI, el bit de dirección indica paquete recibido desde el controlador hacia el host; el código del escritor BTSnoop de Android asigna ese bit a `is_received`. Por tanto, el mensaje viaja desde el accesorio Bluetooth hacia el teléfono, no es un comando enviado por Android al auricular.

Interpretación:
- Número de pares: `1`.
- Indicador: `1` (batería).
- Valor bruto: `8`.
- Conversión AOSP: `(8 + 1) * 10 = 90 %`.

Esta captura coincide exactamente con el 90 % mostrado por Samsung y con el nivel físico observado por el usuario. La documentación de Apple especifica que `AT+IPHONEACCEV` es iniciado por el accesorio y que el indicador de batería usa valores de `0` a `9`.

### Conclusión nueva

Ya tenemos ejemplos reales de:
- `9` → 100 % en capturas anteriores.
- `8` → 90 % en la nueva prueba individual del auricular derecho.

Esto valida un segundo punto de la escala con el propio AUT212 y respalda que el mensaje describe la batería del auricular que está fuera del estuche y conectado en esa prueba individual. Sigue sin existir un campo explícito left/right en el paquete; no se deben mostrar dos porcentajes simultáneos a partir de una única conexión lógica.

Referencias:
- Apple, Bluetooth Accessory Design Guidelines, sección HFP `AT+IPHONEACCEV`: https://www.bluetooth.com/wp-content/uploads/attachments/BluetoothDesignGuidelines.pdf
- Android AOSP, escritor BTSnoop HCI y flag `is_received`: https://android.googlesource.com/platform/system/bt/+/sdk-release/hci/src/btsnoop.cc
- Android AOSP, conversión de indicador Apple a porcentaje: https://android.googlesource.com/platform/packages/modules/Bluetooth/+/refs/heads/main/android/app/src/com/android/bluetooth/btservice/RemoteDevices.java

## 9. BLE / GATT

En las capturas analizadas:
- No se estableció una conexión LE utilizable con los AUT212.
- No se encontró intercambio ATT/GATT que permitiera crear un mapa de servicios.
- No se identificaron UUID de servicios o características del producto.

Conclusión: no hay un mapa GATT demostrado para implementar. Esto es un límite de las capturas disponibles, no una prueba de ausencia absoluta de BLE en el firmware.

## 10. Ruta de implementación Android

La investigación de AOSP identificó:
- `BluetoothHeadset.ACTION_VENDOR_SPECIFIC_HEADSET_EVENT`.
- Extras públicos para dispositivo, nombre de comando, tipo de comando y argumentos.
- Categoría de compañía del evento.
- `AT_CMD_TYPE_SET = 2`.
- El parser AOSP de `+IPHONEACCEV` que convierte el indicador bruto a porcentaje.

El comando `+IPHONEACCEV` y el indicador de batería se marcan como constantes ocultas en AOSP; la implementación usa el nombre de comando observado como cadena literal, pero consume el broadcast y los extras públicos.

El evento usa el Company ID de Apple (76) para la extensión Apple `IPHONEACCEV`. Esto es distinto del Company Identifier HCI `0x0642` observado para Bluetrum. No deben confundirse ambos identificadores.

Hipótesis de implementación: una app de terceros puede registrar un receptor dinámico del broadcast público, protegido por `BLUETOOTH_CONNECT`, y recibir la batería. Esta ruta se ha implementado, pero la entrega efectiva del broadcast a la app todavía tiene que probarse en el Galaxy S24 FE / One UI. La existencia de un API público no demuestra que todos los fabricantes entreguen el evento de igual modo.

## 11. Decisiones tomadas

- Android es la plataforma de destino.
- Kotlin y Jetpack Compose son la base técnica.
- No hacer BLE scanning como requisito para esta primera lectura de batería.
- No leer el log HCI desde la aplicación; los logs se utilizaron únicamente para investigación.
- Usar el evento HFP público como primera vía de batería.
- Mostrar la batería del endpoint AUT212 conectado; no inventar un estado individual doble o una batería del estuche.
- No escribir comandos propietarios sin protocolo demostrado.
- No implementar OTA hasta identificar formato, autenticación, transporte, imagen firmware auténtica y recuperación ante fallos.
- La UI premium es requisito del producto, no una tarea cosmética aplazable.
- Sony Sound Connect es referencia funcional/visual mínima; 1Hora Connect debe tener identidad original y no copiar assets o diseño protegido.

## 12. Pendientes de investigación

1. Validar el broadcast de batería en una instalación real de terceros en Samsung One UI.
2. Confirmar la estructura exacta de extras en la versión concreta del stack Samsung.
3. Determinar si el evento se emite al abrir la conexión o solo ante cambios posteriores; diseñar un refresco sin comandos no documentados.
4. Evaluar batería del estuche mediante un experimento específico y evidencia nueva.
5. Investigar comandos propietarios sin enviar escrituras especulativas.
6. Diseñar y validar un ecualizador de software Android con sus limitaciones de sesión y compatibilidad.
7. Medir la latencia real antes de anunciar cualquier modo gaming.
8. Diseñar pruebas seguras de firmware solo cuando exista documentación suficiente y una estrategia de recuperación.
