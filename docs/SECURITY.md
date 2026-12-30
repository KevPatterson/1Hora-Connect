# Seguridad, privacidad y límites de investigación

## Principios

1. No enviar escrituras o comandos propietarios desconocidos.
2. No ejecutar OTA sin firmware auténtico, protocolo documentado y recuperación.
3. No escanear dispositivos que no pertenecen al experimento ni inferir que un dispositivo cercano es el AUT212 por nombre aproximado.
4. No publicar logs HCI ni bugreports completos.
5. No mostrar ni persistir MAC Bluetooth si la función no lo necesita.
6. No usar APIs ocultas o reflexión para saltarse restricciones Android.
7. No inventar telemetría.

## Permisos

La aplicación solicita `BLUETOOTH_CONNECT` para interactuar con los perfiles ya emparejados y recibir los eventos relevantes del perfil Bluetooth. No solicita ubicación ni `BLUETOOTH_SCAN` en esta fase porque no realiza descubrimiento de dispositivos cercanos.

## Protección del receiver

El receiver dinámico:
- Está limitado a la acción vendor-specific HFP.
- Filtra la categoría de compañía esperada para `+IPHONEACCEV`.
- Verifica el nombre del dispositivo objetivo.
- Verifica el nombre del comando y tipo AT SET.
- Valida número, tipo y valor de los indicadores.
- Se registra con `BLUETOOTH_CONNECT` como permiso requerido del emisor.

El nombre Bluetooth no es autenticación criptográfica. Si el proyecto pasa a soportar varios modelos o dispositivos, la selección debe depender de un dispositivo previamente emparejado y aprobado por el usuario, no solo de una cadena de nombre.

## Privacidad de bugreports y HCI

Los bugreports Android pueden incorporar información de sistema, cuentas/servicios, redes, direcciones Bluetooth, otros dispositivos y actividad reciente. Los HCI logs pueden contener identificadores, metadatos y paquetes de comunicaciones de otros dispositivos.

Los registros se usan localmente para investigación y se excluyen de Git. Antes de compartir una captura con terceros, debe filtrarse y sanearse.

## Límites de seguridad OTA

No iniciar ni simular una actualización de firmware. Antes de cualquier experimento OTA debe existir:
- Imagen de firmware legítima correspondiente exactamente al hardware/revisión.
- Formato y mecanismo de validación de integridad conocidos.
- Protocolo de transporte y autenticación entendidos.
- Requisitos de alimentación definidos.
- Bootloader/recovery y procedimiento de restauración comprobados.
- Prueba en un dispositivo prescindible o entorno recuperable.

Sin esos elementos, el riesgo de inutilizar permanentemente los auriculares es inaceptable.
