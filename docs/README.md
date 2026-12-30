# Documentación de 1Hora Connect

Esta documentación recoge el trabajo de investigación, las evidencias obtenidas, las decisiones de producto y el estado de implementación del proyecto. Está pensada para que una persona que no haya participado en la conversación original pueda reconstruir el contexto sin depender de mensajes externos.

## Lectura recomendada

1. [Registro de investigación](RESEARCH-LOG.md) — cronología de pruebas, observaciones y resultados.
2. [Ingeniería inversa](REVERSE-ENGINEERING.md) — metodología, niveles de evidencia y límites.
3. [Hallazgos de hardware](HARDWARE.md) — modelo, chipset asociado y comportamiento observado.
4. [Protocolo Bluetooth](BLUETOOTH-PROTOCOL.md) — perfiles, PSM, eventos HFP, batería, codecs y AVRCP.
5. [Implementación de batería](BATTERY-IMPLEMENTATION.md) — diseño del receptor Android y validación pendiente.
6. [Autonomía y tendencia de batería](BATTERY-AUTONOMY.md) — estimación, historial local, límites y criterios de salud.
6. [Arquitectura](ARCHITECTURE.md) — estructura de paquetes y responsabilidades.
7. [Experiencia de producto y UI](PRODUCT-EXPERIENCE.md) — dirección visual premium y requisitos UX.
8. [Decisiones técnicas](DECISIONS.md) — qué se decidió y por qué.
9. [Seguridad](SECURITY.md) — permisos, privacidad y acciones que no deben ejecutarse.
10. [Plan de pruebas](TESTING.md) — matriz para repetir las pruebas y aceptar funciones.
11. [Mapa GATT](GATT-MAP.md) — servicios BLE no identificados y límites de las capturas.
12. [Referencias Android](API-REFERENCES.md) — documentación pública y código AOSP utilizado.
13. [Referencia Sony Sound Connect](REFERENCE-APP.md) — estándar mínimo de experiencia.
14. [Procedimiento de captura](CAPTURE-PROCEDURE.md) — bugreport y HCI en Windows.
15. [Limitaciones conocidas](KNOWN-LIMITATIONS.md) — conclusiones que aún no deben afirmarse.

## Estado general

La primera versión crea la aplicación Android, la pantalla premium inicial, monitorización de la conexión HFP y un analizador para el mensaje de batería `+IPHONEACCEV`. La recepción del broadcast por una aplicación de terceros sigue pendiente de validación en el Samsung Galaxy S24 FE / One UI. No se debe presentar esta función como validada en el teléfono hasta completar esa prueba.

Los documentos distinguen explícitamente entre:
- **Observado:** aparece directamente en una captura o prueba reproducible.
- **Confirmado por el usuario:** comportamiento comprobado por el propietario en el teléfono o auriculares.
- **Derivado de AOSP / estándar:** interpretación contrastada con documentación o código de Android/Bluetooth.
- **Hipótesis:** explicación plausible todavía no demostrada.
- **No observado:** no apareció en las condiciones y ventanas de captura usadas; no significa que sea imposible.
- **Pendiente:** falta una prueba necesaria para poder afirmarlo.

## Privacidad de las evidencias

Los bugreports y registros HCI originales no se incluyen en el repositorio. Pueden contener direcciones Bluetooth, identificadores del teléfono, actividad de otros dispositivos y otros datos privados. Los documentos conservan los hallazgos técnicos necesarios sin publicar las capturas completas.
