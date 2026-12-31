# Firmware y actualizaciones OTA

## Estado

**No implementado y fuera de alcance en esta versión.** La aplicación no contiene código OTA, no escanea BLE, no descarga archivos y no envía comandos de escritura al AUT212.

## Qué se sabe

- Las capturas HCI revisadas muestran Bluetooth Classic con HFP, A2DP y AVRCP; no muestran un servicio BLE/GATT utilizable ni un canal DFU/OTA identificado.
- El mapa GATT está vacío: no hay UUID de servicio, característica de escritura ni protocolo de fragmentación verificados (ver [GATT-MAP.md](GATT-MAP.md)).
- El chipset Bluetrum AB5716D puede soportar mecanismos de actualización en otras integraciones, pero eso no demuestra que el firmware del AUT212 exponga uno accesible ni cuál es su formato.

No se debe inventar un UUID, un comando HFP ni un formato de paquete OTA a partir de la familia de chips.

## Por qué no se intenta

Una actualización fallida o un comando de escritura desconocido puede inutilizar los auriculares de forma permanente, corromper la configuración de emparejamiento o dejar el dispositivo en un estado sin recuperación documentada. La app no tiene forma de verificar la autenticidad de una imagen ni de restaurar el firmware.

## Requisitos mínimos antes de considerar una implementación futura

1. Imagen de firmware legítima del fabricante, firmada y correspondiente exactamente a la revisión de hardware.
2. Formato de imagen, cabecera, cifrado/autenticación e integridad documentados.
3. Transporte (BLE, RFCOMM u otro) y secuencia exacta de comandos verificados con capturas reproducibles.
4. Requisitos de alimentación del auricular y del estuche durante la actualización.
5. Mecanismo de recuperación o reflasheo probado en una unidad prescindible.
6. Permiso explícito del usuario, aviso de batería suficiente y verificación de la versión tras actualizar.
7. Cumplimiento de licencias y condiciones del fabricante.

Mientras falten estos elementos, cualquier experimento OTA debe hacerse fuera de la app, en hardware recuperable y sin publicar comandos no verificados. La UI muestra «OTA de firmware: no identificado» en Sistema y no ofrece botones de actualización.
