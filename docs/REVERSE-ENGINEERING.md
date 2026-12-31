# Metodología de ingeniería inversa

## Propósito

Documentar cómo se obtuvieron los hallazgos sobre 1Hora AUT212 y cómo continuar la investigación sin convertir hipótesis en especificaciones ni poner en riesgo el dispositivo.

## Jerarquía de evidencia

Toda afirmación técnica debe etiquetarse mentalmente o en el documento correspondiente como una de estas categorías:

1. **Captura directa:** bytes/eventos visibles en HCI, logs o una respuesta del dispositivo.
2. **Prueba funcional reproducible:** comportamiento observado al ejecutar una acción conocida.
3. **Confirmación del usuario:** función que el propietario comprobó en la interfaz de Samsung o mediante el uso físico.
4. **Estándar/documentación:** interpretación apoyada por Bluetooth SIG, Android SDK o código AOSP.
5. **Inferencia:** conclusión que encaja con la evidencia, pero todavía necesita un experimento.
6. **No observado:** no apareció en una prueba con alcance y condiciones concretos.
7. **Desconocido:** no hay evidencia suficiente para formular una conclusión.

No se debe convertir "no observado" en "no existe". Toda captura debe registrar teléfono, versión de software, estado del estuche, auricular usado, acciones y ventana temporal.

## Flujo seguido

### 1. Identificar hardware y documentación

- Confirmar el modelo comercial y el nombre Bluetooth.
- Revisar manual del fabricante y datos regulatorios disponibles.
- Registrar por separado el fabricante del producto, fabricante del módulo, identificador HCI y modelo de chip.
- No deducir soporte de funciones del producto solo a partir de capacidades genéricas de un chipset.

### 2. Explorar BLE sin asumir que es la única ruta

- Buscar anuncios en estados definidos (en estuche, fuera del estuche, emparejamiento, conectado).
- Identificar con certeza el dispositivo objetivo; no confundirlo con televisores, teléfonos u otros periféricos.
- Si no aparece, registrar duración y estado de la prueba.
- No concluir ausencia permanente de BLE.

### 3. Capturar Bluetooth Classic

- Habilitar HCI snoop log en Opciones de desarrollador.
- Emparejar y conectar desde el sistema operativo.
- Realizar una acción por secuencia de prueba.
- Crear bugreport y extraer el HCI snoop.
- Analizar perfiles y comandos antes de formular un protocolo propio.

### 4. Correlacionar acciones y paquetes

Para identificar un gesto:
1. Capturar un período sin interacción como referencia.
2. Ejecutar una acción física una sola vez.
3. Registrar hora aproximada.
4. Buscar eventos cercanos y comparar contra la referencia.
5. Repetir la acción.
6. Correlacionar el paquete con el efecto visible en Android.

Un paquete AVRCP estándar PLAY/PAUSE demuestra un comando multimedia, no que el gesto pueda reasignarse.

### 5. Analizar HFP y la batería

- Buscar comandos AT sobre RFCOMM.
- Identificar el tipo de comando, su categoría/Company ID y sus argumentos.
- Comparar la interpretación contra AOSP, no contra una conjetura de porcentaje.
- Mantener separadas la compañía que define una extensión AT (Apple en `+IPHONEACCEV`) y la compañía identificada por HCI para el periférico (Bluetrum en `0x0642`).

### 6. Diseñar API Android antes de una implementación propietaria

Preferir API públicas soportadas y probar la entrega real en el fabricante objetivo.
La existencia de un broadcast/API no demuestra que una app third-party recibirá cada evento en todos los teléfonos.
No leer HCI snoop desde la aplicación comercial y no recurrir a métodos ocultos para sortear una restricción.

## Experimentos siguientes

- Confirmar la recepción de `ACTION_VENDOR_SPECIFIC_HEADSET_EVENT` en una app Android instalada en One UI.
- Inspeccionar extras reales de `+IPHONEACCEV` en esa versión concreta del stack.
- Investigar cualquier evento adicional sin enviar comandos desconocidos.
- Capturar transiciones de volumen, asistente y llamada de forma aislada.
- Estudiar el estuche bajo condiciones que permitan correlacionar pantalla del estuche y mensajes Bluetooth.
- Investigar BLE/GATT de nuevo solo si se descubre un estado de publicidad reproducible.

## Qué constituye una especificación válida de protocolo

Antes de documentar un comando propietario como implementable, se requiere:
- mensaje exacto y dirección;
- canal/perfil y estado de conexión;
- estructura de bytes/argumentos;
- correlación repetible con una acción;
- respuesta o efecto observable;
- límites y valores válidos;
- método seguro de lectura/prueba;
- para escritura, un plan de reversión y recuperación.

Sin estos elementos, el comando se mantiene como desconocido y no se escribe al dispositivo.
