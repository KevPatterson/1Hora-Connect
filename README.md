# 1Hora Connect

Aplicación Android complementaria para los auriculares 1Hora AUT212. Escrita en Kotlin y Jetpack Compose, usa APIs públicas de Android: no lee tráfico HCI, no escanea dispositivos BLE, no envía comandos propietarios al auricular y no declara permiso de Internet. Incluye una inspección GATT de solo lectura, iniciada expresamente por el usuario y limitada al AUT212 previamente identificado por HFP.

## Qué incluye la aplicación

- Monitorización del perfil HFP mediante `BluetoothHeadset` y receptor del broadcast público `ACTION_VENDOR_SPECIFIC_HEADSET_EVENT`.
- Lectura de batería desde el mensaje HFP `+IPHONEACCEV` observado en las capturas del AUT212, con conversión AOSP (`raw 0..9 → 10..100 %`).
- Monitor Bluetooth singleton de proceso con conteo de clientes y un único recolector de eventos en `OneHoraApplication`.
- Repositorio único de batería con estimación de autonomía restante, sesiones de uso con modo explícito (`Izquierdo`, `Derecho`, `Ambos`), integridad, confianza, interrupciones y persistencia local versionada sin direcciones MAC.
- Tendencia de autonomía por modo comparable, solo con sesiones completas; nunca se presenta como salud química de la batería (SOH).
- Seguimiento opcional en segundo plano con foreground service de tipo `connectedDevice`, permiso `POST_NOTIFICATIONS` en Android 13+, notificación persistente con acción «Detener» y cumplimiento de Android 13–15.
- Ecualizador local con `android.media.audiofx.Equalizer` sobre la sesi?n de audio del tel?fono, perfiles gen?ricos, bandas reales del efecto, controles manuales, hasta 20 presets personalizados locales, compensaci?n opcional de headroom y estado honesto si el efecto no est? disponible; no escribe en el DSP interno de los AUT212.
- Inspector GATT de solo lectura a petici?n del usuario: examina el dispositivo ya identificado por HFP, enumera servicios/caracter?sticas y lee ?nicamente Battery Level est?ndar si se ofrece como READ; no realiza escaneo BLE ni escribe al dispositivo.
- Antig?edad relativa del ?ltimo informe HFP y reinicio de la ventana de estimaci?n al desconectarse, evitando extrapolar descarga durante intervalos sin telemetr?a.
- Secci?n **Mente / Mind Audio** con cinco objetivos (Concentraci?n, Atenci?n ? TDAH, Dormir, Relajarse y Meditar), selecci?n de ruido blanco, rosa, marr?n, azul, violeta, gris y verde, preferencias de color separadas por objetivo, temporizador y servicio de reproducci?n `mediaPlayback` con desvanecimiento al final de sesiones de sue?o.
- Generadores PCM locales con perfiles espectrales verificables por FFT. Las opciones de ruido no se presentan como tratamiento del TDAH ni del insomnio; se documentan los l?mites de la evidencia. No se aplica modulaci?n de 16 Hz al ruido generado.
- Interfaz premium con cinco secciones (Dispositivo, Sonido, Mente, Historial y Sistema), tema claro/oscuro/autom?tico persistente, animaciones sutiles respetando la escala de animaci?n del sistema, estados vac?os, de error, de permiso y confirmaciones.
- Pruebas unitarias JVM del parser HFP, la calculadora de autonomía, las reglas y el códec de sesiones, la tendencia por modo y las curvas del ecualizador.

## Estado de validación

Las capturas HCI demuestran que el AUT212 emite `AT+IPHONEACCEV=1,1,<valor>` por HFP (raw 9 → 100 %, raw 8 → 90 %). La app escucha el broadcast público de Android. El inspector GATT ya está implementado, pero todavía no se ha ejecutado con éxito en el AUT212 físico; no debe confundirse la capacidad del inspector con servicios realmente encontrados en el auricular.

En la auditoría del 30 de diciembre de 2026, con JDK 17, Gradle 8.9 y SDK 35, el proyecto compiló, las 32 pruebas unitarias JVM pasaron (0 fallos), `lintDebug` quedó sin hallazgos y se generó un APK debug firmado y verificado (`app/build/outputs/apk/debug/app-debug.apk`). `assembleRelease` genera un APK sin firmar. No había ningún dispositivo ADB conectado, así que **no se instaló el APK**.

**La recepción efectiva de ese broadcast por una app de terceros, el seguimiento en segundo plano y el ecualizador local siguen pendientes de validación en el Samsung Galaxy S24 FE / One UI**; consulte [docs/AUDIT-REPORT.md](docs/AUDIT-REPORT.md#8-verificación-ejecutada) para conocer exactamente qué se ejecutó y qué no.

El evento `+IPHONEACCEV` no contiene un campo izquierda/derecha; por eso la UI habla de «batería del auricular conectado» y pide al usuario que elija el modo de sesión. La batería del estuche no tiene telemetría verificada y se muestra como «en estudio». No se ha identificado aún ningún servicio GATT del AUT212 ni protocolo de escritura de EQ, ANC, modo gaming o firmware. El inspector es una herramienta de descubrimiento de solo lectura, no evidencia de compatibilidad.

## Compilación

Requisitos:
- JDK 17.
- Android SDK Platform 35 y Build Tools 35.0.0.
- Gradle 8.9 con Android Gradle Plugin 8.7.3.

En Windows, con el SDK y JDK instalados, desde la raíz del repositorio:

```powershell
.\scripts\build-debug.ps1
```

El script compila el APK debug y ejecuta las pruebas unitarias. Si Gradle 8.9 está instalado y en `PATH`, también se pueden ejecutar las tareas por separado:

```powershell
gradle testDebugUnitTest assembleDebug lintDebug
```

El APK debug queda en `app/build/outputs/apk/debug/app-debug.apk`. Las instrucciones completas, incluida la instalación por ADB y el uso de espejos de Maven cuando `dl.google.com` no es accesible, están en [docs/BUILD-AND-INSTALL.md](docs/BUILD-AND-INSTALL.md).

## Permisos

- `BLUETOOTH_CONNECT` en tiempo de ejecución (Android 12+): observar el perfil HFP de un auricular ya emparejado y conectado. La app no escanea dispositivos ni pide permiso de ubicación.
- `POST_NOTIFICATIONS` en Android 13+: mostrar la notificación del seguimiento en segundo plano; solo se pide al activar esa función.
- `FOREGROUND_SERVICE` y `FOREGROUND_SERVICE_CONNECTED_DEVICE`: servicio de seguimiento solicitado por el usuario.
- `FOREGROUND_SERVICE_MEDIA_PLAYBACK`: reproducción de Mind Audio en segundo plano con notificación y controles.
- `MODIFY_AUDIO_SETTINGS`: ecualizador local de Android.
- `BLUETOOTH` y `BLUETOOTH_ADMIN` solo hasta Android 11 (`maxSdkVersion=30`).
- Sin permiso `INTERNET`; sin escaneo BLE ni permiso `BLUETOOTH_SCAN`; una conexión GATT temporal solo se abre tras acción expresa del usuario sobre el dispositivo AUT212 identificado por HFP; sin datos en la nube. Las copias de seguridad y la transferencia entre dispositivos excluyen los datos de la app.

## Documentación

Empiece por el [índice de documentación](docs/README.md). Documentos principales:

- [Informe de auditoría](docs/AUDIT-REPORT.md)
- [Arquitectura](docs/ARCHITECTURE.md)
- [Implementación de batería](docs/BATTERY-IMPLEMENTATION.md)
- [Autonomía y sesiones](docs/BATTERY-AUTONOMY.md)
- [Motor de audio y ecualizador local](docs/AUDIO-ENGINE.md)
- [Mind Audio: investigación, colores de ruido y DSP](docs/MIND-AUDIO-RESEARCH.md)
- [Biblioteca de grabaciones reales y licencias](docs/MIND-AUDIO-ASSET-LIBRARY.md)
- [Experiencia de producto](docs/PRODUCT-EXPERIENCE.md)
- [Seguridad](docs/SECURITY.md)
- [Pruebas](docs/TESTING.md)
- [Compilación e instalación](docs/BUILD-AND-INSTALL.md)
- [Firmware y OTA](docs/FIRMWARE-OTA.md)
- [Limitaciones conocidas](docs/KNOWN-LIMITATIONS.md)

## Identidad visual y diseño

La fuente de verdad de marca y experiencia es [DESIGN.md](DESIGN.md), nombre convencional que espera Impeccable y que se mantiene como único archivo para evitar colisiones de mayúsculas entre Windows y Linux. El contexto de producto está en [PRODUCT.md](PRODUCT.md).

El repositorio incluye las dos skills de revisión solicitadas:
- Apple Design Skill en `.opencode/skills/apple-design/` (principios y fundamentos traducidos a Android; no se copian patrones iOS).
- Impeccable en `.opencode/skills/impeccable/`, con el comando OpenCode `/impeccable` y referencia Android nativa.

Antes de modificar UI, leer los tres documentos de contexto. Para la revisión nativa, usar `/impeccable critique`, `/impeccable audit` y `/impeccable polish`; capturar pantallas desde emulador o dispositivo Android, nunca desde un navegador.
