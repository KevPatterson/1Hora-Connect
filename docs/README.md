# Documentación de 1Hora Connect

Esta documentación recoge la investigación, las evidencias obtenidas, las decisiones de producto y el estado de implementación del proyecto. Está pensada para que una persona que no haya participado en la conversación original pueda reconstruir el contexto sin depender de mensajes externos.

## Lectura recomendada

1. [Informe de auditoría](AUDIT-REPORT.md) — hallazgos, correcciones, estado real de compilación y pruebas, riesgos pendientes.
2. [Arquitectura](ARCHITECTURE.md) — estructura de paquetes, flujo de datos y responsabilidades.
3. [Implementación de batería](BATTERY-IMPLEMENTATION.md) — receptor HFP, monitor de proceso, servicio y repositorio.
4. [Autonomía y sesiones](BATTERY-AUTONOMY.md) — modelo de sesión, integridad, confianza, estimación y tendencia.
5. [Motor de audio](AUDIO-ENGINE.md) — ecualizador local de Android, alcance real y límites.
6. [Experiencia de producto y UI](PRODUCT-EXPERIENCE.md) — dirección visual, pantallas y criterios de calidad.
7. [Seguridad](SECURITY.md) — permisos, privacidad, respaldo y superficie de ataque.
8. [Plan de pruebas](TESTING.md) — pruebas unitarias y matriz de validación en Galaxy S24 FE.
9. [Compilación e instalación](BUILD-AND-INSTALL.md) — requisitos, comandos, APK y ADB.
10. [Firmware y OTA](FIRMWARE-OTA.md) — por qué no hay OTA y qué haría falta.
11. [Limitaciones conocidas](KNOWN-LIMITATIONS.md) — lo que aún no debe afirmarse.
12. [Registro de investigación](RESEARCH-LOG.md) — cronología de pruebas y observaciones.
13. [Ingeniería inversa](REVERSE-ENGINEERING.md) — metodología y niveles de evidencia.
14. [Hallazgos de hardware](HARDWARE.md) — modelo, chipset asociado y comportamiento observado.
15. [Protocolo Bluetooth](BLUETOOTH-PROTOCOL.md) — perfiles, eventos HFP, batería, codecs y AVRCP.
16. [Mapa GATT y diagnóstico](GATT-MAP.md) — evidencia previa, inspector de solo lectura y validación física pendiente.
17. [Decisiones técnicas](DECISIONS.md) — qué se decidió y por qué.
18. [Referencias Android](API-REFERENCES.md) — documentación pública y código AOSP utilizado.
19. [Referencia Sony Sound Connect](REFERENCE-APP.md) — estándar mínimo de experiencia.
20. [Procedimiento de captura](CAPTURE-PROCEDURE.md) — bugreport y HCI en Windows.
21. [Plan de implementación](IMPLEMENTATION-PLAN.md) — estado por fases.

22. [Catálogo del ecosistema open source y apps de audio](OPEN-SOURCE-ECOSYSTEM.md) — proyectos, bibliotecas, apps comerciales de referencia, protocolos y herramientas para estudiar.
23. [Investigación original de DeepSeek](DEEPSEEK-RESEARCH-ORIGINAL.md) — transcripción íntegra del informe recibido, conservada como fuente original.
24. [Mind Audio: evidencia y diseño DSP](MIND-AUDIO-RESEARCH.md) — evidencia sobre ruido coloreado, sueño, TDAH y espectros.
25. [Biblioteca de grabaciones reales](MIND-AUDIO-ASSET-LIBRARY.md) — fuentes CC0/dominio público y pipeline pendiente para integrar ambientes grabados.

## Estado general

La rama de mejora añade un inspector GATT de solo lectura a petición del usuario, mayor trazabilidad de la antigüedad HFP, una ventana de estimación que no cruza desconexiones y compensación opcional de headroom en el ecualizador local. Estos cambios están en revisión y no deben atribuirse a `main` hasta fusionar el PR. La recepción del broadcast por una app de terceros, el servicio en segundo plano y el efecto audible del ecualizador siguen pendientes de validación en el Samsung Galaxy S24 FE / One UI. En la auditoría del 30 de diciembre de 2026 se compiló el proyecto, pasaron las 32 pruebas unitarias y `lintDebug` quedó sin hallazgos; no había dispositivo ADB conectado, por lo que el APK no se instaló. El detalle está en [AUDIT-REPORT.md](AUDIT-REPORT.md#8-verificación-ejecutada).

Los documentos distinguen explícitamente entre:
- **Observado:** aparece directamente en una captura o prueba reproducible.
- **Confirmado por el usuario:** comportamiento comprobado por el propietario en el teléfono o auriculares.
- **Derivado de AOSP / estándar:** interpretación contrastada con documentación o código de Android/Bluetooth.
- **Hipótesis:** explicación plausible todavía no demostrada.
- **No observado:** no apareció en las condiciones y ventanas de captura usadas; no significa que sea imposible.
- **Pendiente:** falta una prueba necesaria para poder afirmarlo.

## Privacidad de las evidencias

Los bugreports y registros HCI originales no se incluyen en el repositorio. Pueden contener direcciones Bluetooth, identificadores del teléfono, actividad de otros dispositivos y otros datos privados. Los documentos conservan los hallazgos técnicos necesarios sin publicar las capturas completas.
