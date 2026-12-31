# Ecosistema de aplicaciones y proyectos para 1Hora Connect

**Proyecto objetivo:** 1Hora Connect · 1Hora AUT212  
**Repositorio:** https://github.com/KevPatterson/1Hora-Connect  
**Fecha de consolidación:** 31 de diciembre de 2026

Catálogo de aplicaciones, proyectos, bibliotecas, herramientas, protocolos y referencias visuales mencionados en la investigación original, ampliado con SoundID, Wavelet, Equalizer, EQ Bluetooth, Boom y LibrePods.

> No todo lo incluido es open source. Las aplicaciones comerciales se identifican como referencias de producto y UX, no como código reutilizable. Una función presente en otra marca tampoco demuestra compatibilidad con AUT212.

## Índice

1. Criterios y límites técnicos
2. Aplicaciones companion open source
3. Aplicaciones Bluetooth y diagnóstico
4. Ingeniería inversa y protocolos
5. Bibliotecas Bluetooth
6. Audio y ecualización
7. Apps comerciales añadidas
8. Referencias visuales
9. Herramientas de captura
10. APIs Android
11. Protocolos e identificadores
12. Aplicabilidad a AUT212
13. Licencias
14. Orden de estudio
15. Fuentes

---

## 1. Criterios y límites técnicos

Etiquetas utilizadas:

- **Open source / repositorio público:** existe código o documentación pública; revisar el LICENSE de la versión que se pretenda usar.
- **Licencia por verificar:** no tomar como permiso de copia que un repositorio sea público.
- **Comercial / propietaria:** usar como referencia de funciones, interacción o diseño; no copiar código o recursos.
- **API del sistema:** tecnología Android/Bluetooth, no una app independiente.

En 1Hora Connect está verificada la lectura agregada de batería por HFP. No está demostrada la identificación del nivel por auricular, ni la batería del estuche, ni un protocolo propietario de control de los AUT212. No se debe asumir que el protocolo de otra marca es compatible.

---

## 2. Aplicaciones companion open source

| Proyecto | Repositorio | Licencia / estado citado | Uso y aspectos que estudiar |
|---|---|---|---|
| **PairFree** — Omega-Destroyer | https://github.com/Omega-Destroyer/PairFree | GPL-3.0 indicada | Companion multi-marca. Estudiar drivers por familia de protocolo, documentación, comandos, vectores de prueba y separación transporte/control. |
| **OpenBuds** — Cyril-10 | https://github.com/Cyril-10/OpenBuds | GPL-3.0-or-later indicada | Companion Redmi Buds 8S. Estudiar RFCOMM/SPP, BLE GATT, RCSP, matriz de capacidades y verificación de hardware. |
| **Sonabud** — cherifad | https://github.com/cherifad/sonabud | Licencia no confirmada | Companion Airoha/Flycc. Estudiar RACE, framing, parser de flujo, cola serializada y transportes GATT/SPP. |
| **BudsCompanion** — vipulmagar3432-ctrl | https://github.com/vipulmagar3432-ctrl/BudsCompanion | Licencia no confirmada | Kotlin/Compose. Estudiar fallback de batería, GATT Service Inspector, APIs estándar y MediaSessionCompat. |
| **Budora** — MRPREM31 | https://github.com/MRPREM31/Budora | Licencia no confirmada | Telemetría de batería multi-marca y advertisements BLE. Estudiar Fast Pair, Apple Proximity y memoria del último estado. |
| **Realness** — Gitveu | https://github.com/Gitveu/Realness | Licencia no confirmada | Multi-protocolo, Compose/Material 3 Expressive, documentación de dispositivos y EQ interactivo. |
| **CAPod** — d4rken-org | https://github.com/d4rken-org/capod | Verificar | Companion de AirPods para Android. Referencia de batería, detección y popup. |
| **OpenPods** — adolfintel | https://github.com/adolfintel/OpenPods | GPL-3.0 citada; verificar | Decodificación de advertisements BLE de AirPods. |
| **LibrePods** — librepods-org | https://github.com/librepods-org/librepods | GPL-3.0 visible en el repositorio | Companion Android/Linux que implementa el protocolo propietario de AirPods. Estudiar ingeniería inversa, AACP/ATT, batería, detección de oído, modos de escucha, diagnóstico y arquitectura de protocolo. |
| **SonyBridge** — elalemanyo | https://github.com/elalemanyo/SonyBridge | Licencia por verificar | Cliente desktop y referencia de protocolo Sony por RFCOMM. |
| **SonyHeadphonesClient** — Plutoberth | https://github.com/Plutoberth/SonyHeadphonesClient | GPL-3.0 citada; verificar | Cliente/investigación de protocolo Sony, estructuras y comandos. |
| **JabraLibre** — plum0 | https://f-droid.org/packages/com.plum0.jabralibre/ | Verificar licencia y disponibilidad | Referencia de monitorización de batería y controles Jabra. Paquete citado: com.plum0.jabralibre. |
| **BudsLink** — maniacx | https://github.com/maniacx/BudsLink | GPL citada; verificar | App Linux/GNOME multi-marca. Estudiar protocolo Oppo/Realme, capturas HCI y comandos. |

### LibrePods: notas específicas

- Repositorio: https://github.com/librepods-org/librepods
- README Android: https://github.com/librepods-org/librepods/blob/main/android/README.md
- Licencia: GPL-3.0.
- El proyecto implementa características exclusivas de AirPods en Android/Linux mediante ingeniería inversa.
- La matriz del proyecto presenta funciones como modos de escucha, detección de oído y batería en Android; algunas funciones dependen de versión Android, Xposed, root o módulos.
- No es compatible con AUT212 por defecto: el protocolo es específico de AirPods.
- Es una referencia especialmente valiosa para estudiar el diseño de un protocolo propietario, parsing, servicios, diagnóstico y pruebas.
- Revisar condiciones de GPL-3.0 antes de reutilizar código.

Recursos técnicos relacionados mencionados por LibrePods:
- Dissector Wireshark: https://github.com/pabloaul/apple-wireshark
- Definición inicial del protocolo: https://github.com/tyalie/AAP-Protocol-Definition

---

## 3. Aplicaciones Bluetooth y diagnóstico

| Proyecto | Repositorio | Qué aporta |
|---|---|---|
| **MeterProbe / BLEDiagnosticConsole** — PraiseTechzw | https://github.com/PraiseTechzw/BLEDiagnosticConsole | Consola BLE y Bluetooth Classic/SPP, inspector de advertisements, UUID y datos HEX. |
| **BluePulse** — Kabifff | https://github.com/Kabifff/BluePulse | Diagnóstico Bluetooth y radiofrecuencia 2,4 GHz. |
| **EarLLM One** — henryalouf | https://github.com/henryalouf/earllm-build | Referencia Kotlin/Compose y BluetoothController para discovery, pairing y profile proxies. |

Los repositorios de esta tabla deben revisarse individualmente para verificar mantenimiento y licencia antes de utilizar código.

---

## 4. Ingeniería inversa y proyectos de protocolos

| Proyecto / investigación | Enlace | Aplicación como referencia |
|---|---|---|
| PairFree — TOZO research, PR #300 | https://github.com/Omega-Destroyer/PairFree/pull/300 | Investigación GATT, comandos, identificadores y vectores de prueba. |
| BudsLink — Oppo/Realme TL, PR #94 | https://github.com/maniacx/BudsLink/pull/94 | Capturas HCI/PCAP, RFCOMM y framing. |
| JBL Wave Buds 2 firmware research | https://github.com/c8dhjp4tyv-bit/jbl-wave-buds2-firmware-research | Investigación OTA/firmware para chips BES. |
| QCY MeloBuds N70 — N70-RE | https://github.com/ca-za/N70-RE | Investigación OTA sobre servicio Wuqi. |
| vivo TWS 5i — vEarphones | https://github.com/evoeram/vEarphones | Investigación y extracción de firmware BES. |
| SonyBridge | https://github.com/elalemanyo/SonyBridge | Protocolo propietario Sony por RFCOMM. |
| AirPods protocol — aln | https://github.com/kavishdevar/aln | Ingeniería inversa del protocolo AirPods. |
| LibrePods | https://github.com/librepods-org/librepods | Implementación práctica y documentación de protocolo AirPods. |
| Reverse-Engineering-Bluetooth-Protocols | https://github.com/brandonasuncion/Reverse-Engineering-Bluetooth-Protocols | Interceptación/simulación de respuestas usando Raspberry Pi. |

Son proyectos sobre hardware de otros fabricantes. No enviar comandos de escritura, comandos OTA ni comandos propietarios a AUT212 por analogía. Primero hay que identificar el protocolo real.

---

## 5. Bibliotecas Bluetooth

| Biblioteca | Repositorio | Función | Licencia / nota |
|---|---|---|---|
| **Blue-Falcon** | https://github.com/reedyuk/blue-falcon | BLE multiplataforma, Flow, retry y command queue | Apache-2.0/MIT indicadas en el informe; revisar cada módulo. |
| **BLESSED** | https://github.com/weliem/blessed-android | BLE para Android, GATT, bonding y threading | MIT indicada; verificar. |
| **BLESSED Kotlin** | https://github.com/weliem/blessed-kotlin | API Kotlin de BLESSED | Verificar. |
| **Android BLE Library — Nordic** | https://github.com/NordicSemiconductor/Android-BLE-Library | Gestión GATT, conexión y fragmentación/ensamblado de paquetes | BSD-3-Clause indicada; verificar. |
| **unified-ble-manager** | https://github.com/sfourdrinier/unified-ble-manager | Abstracción de BluetoothGatt y cleanup | Licencia no confirmada. |

Complementan las APIs estándar Android: BluetoothAdapter, BluetoothDevice, BluetoothGatt, BluetoothA2dp y BluetoothHeadset.

No incorporar una biblioteca solo por modernidad: comparar contra el código existente, el mantenimiento, las dependencias, la licencia y el coste de migración.

---

## 6. Audio y ecualización

### Proyectos con código o documentación pública citados

| Proyecto | Repositorio | Qué estudiar | Licencia / estado citado |
|---|---|---|---|
| **OpenEqualizer** | https://github.com/nachojd/OpenEqualizer | EQ de 10 bandas, DynamicsProcessing, headroom y UI Compose | MIT indicada. |
| **PremiumEQ** | https://github.com/melophilegreek/PremiumEQ | PEQ, detección de capacidades, presets, undo/redo, A/B y thumbnails | Licencia no confirmada. |
| **soundscape** | https://klibs.io/soundscape | Cadena KMP con Equalizer, Reverb, DynamicsProcessing y LoudnessEnhancer | Verificar. |
| **Pegel** | https://github.com/pepperonas/pegel | EQ, Bass Boost, Loudness, Virtualizer, reverb y perfiles por dispositivo | MIT indicada. |
| **MusicDSP** | https://codeberg.org/musicdsp | Reproductor Android y cadena DSP | Verificar. |

### Patrones importantes

- DynamicsProcessing: ecualización y procesamiento dinámico del audio de Android.
- AudioEffect: efectos sobre audio Android.
- Preamp/headroom: controlar clipping al aumentar ganancia.
- Limiter: controlar picos.
- AutoEQ: curvas de compensación para modelos concretos.
- Preset diff: comparar curvas.
- Preset thumbnail: visualizar perfiles.
- A/B compare: comparar dos configuraciones.

Un EQ de sistema modifica el audio que Android entrega al dispositivo. No equivale a modificar el DSP interno del auricular. Para cambiar el EQ del firmware se necesita un protocolo propietario verificado.

---

## 7. Apps comerciales añadidas

Estas aplicaciones se incluyen como referencias de producto, experiencia de usuario, ecualización y procesamiento. **No son open source por estar listadas aquí** y no deben tratarse como fuentes de código reutilizable.

### 7.1 SoundID — Sonarworks

- Google Play: https://play.google.com/store/apps/details?id=com.sonarworks.soundid.mobile
- Página oficial: https://www.sonarworks.com/soundid/android
- Funcionamiento: https://support.sonarworks.com/hc/en-us/articles/20425388247314-How-does-SoundID-mobile-work
- Tipo: comercial/proprietaria.
- Aporta: pruebas de preferencias y escucha, perfil personalizado, selección/calibración de auriculares compatibles y EQ paramétrico.
- Para 1Hora Connect: estudiar onboarding auditivo, A/B, perfil personal y presentación de una curva personalizada.
- AUT212: no afirmar que existe calibración específica. Si el modelo no aparece en la lista oficial, revisar la opción de perfil genérico y no presentarla como perfil AUT212 calibrado.
- No controla el protocolo propietario de los AUT212.

### 7.2 Wavelet — headphone equalizer

- Google Play: https://play.google.com/store/apps/details?id=com.pittvandewitt.wavelet
- Repositorio público de documentación: https://github.com/Pittvandewitt/Wavelet
- Features: https://github.com/Pittvandewitt/Wavelet/blob/master/docs/Features.md
- Import AutoEQ: https://github.com/Pittvandewitt/Wavelet/blob/master/docs/Import.md
- Tipo: app Android comercial/proprietaria. El repositorio GitHub enlazado contiene documentación, no el código completo de la app.
- Aporta: AutoEQ, perfiles, ecualizador gráfico, importación de curvas, atenuación anti-clipping, limiter y balance de canales.
- Para 1Hora Connect: estudiar importación de curvas, perfiles, adaptación al dispositivo conectado y prevención de clipping.
- AUT212: Wavelet sirve como referencia de EQ de sistema; no demuestra control del DSP interno del auricular.

### 7.3 Equalizer — Coocent

- Google Play: https://play.google.com/store/apps/details?id=bass.booster
- Tipo: comercial con anuncios.
- Ficha encontrada: ecualizador de cinco bandas y diez bandas en determinadas versiones Android, presets, Bass Boost, Virtualizer y volumen.
- Para 1Hora Connect: referencia de EQ simple, presets, visualización y acceso desde notificación.
- «Equalizer» es un nombre genérico; esta ficha corresponde a la app Coocent encontrada con ese nombre.

### 7.4 EQ Bluetooth / Bluetooth Device Equalizer — Core Apps Creation

- Google Play: https://play.google.com/store/apps/details?id=com.cac.bluetoothequalizer
- Tipo: comercial con compras integradas.
- Ficha encontrada: perfiles de audio y presets por género para dispositivos Bluetooth y altavoces.
- Para 1Hora Connect: estudiar asociación de ajustes a una salida Bluetooth y selección de perfiles.
- No confundir la aplicación de EQ del sistema con el control del firmware del auricular.

### 7.5 Equalizer For Bluetooth — AudiosMaxs

- Ficha secundaria: https://apkfab.com/equalizer-for-bluetooth-headset/io.audiosmaxs.bassboostermusic/amp
- Paquete citado: io.audiosmaxs.bassboostermusic.
- La ficha consultada señala una actualización de enero de 2024; no se confirmó una ficha oficial actual de Google Play.
- Tratar como referencia secundaria. No instalar APKs de terceros sin verificar firma, integridad y procedencia.

### 7.6 Boom: Bass Booster & Equalizer — Global Delight

- Google Play: https://play.google.com/store/apps/details?id=com.globaldelight.boom
- Tipo: comercial con anuncios y compras integradas.
- Funciones descritas: reproductor, EQ de 8/16 bandas, presets, sonido 3D/surround y compatibilidad anunciada con auriculares.
- Para 1Hora Connect: estudiar la jerarquía del EQ, presets, controles de graves y presentación comercial de efectos.
- No es una companion app AUT212 ni prueba acceso al DSP del dispositivo.

### 7.7 Otras apps útiles para comparar

| App | Enlace | Referencia |
|---|---|---|
| Poweramp Equalizer | https://play.google.com/store/apps/details?id=com.maxmpz.equalizer | PEQ, bandas configurables, limiter, preamp y presets |
| Equalizer FX: Sound Enhancer | https://play.google.com/store/apps/details?id=com.devdnua.equalizer.free | EQ, Bass Boost, virtualizer y accesos rápidos |
| XEQ Equalizer & Bass Booster | https://play.google.com/store/apps/details?id=com.frack.xeq | EQ de 10/21 bandas y modo paramétrico |
| Music Volume EQ | https://play.google.com/store/apps/details?id=hr.podlanica | Presets, EQ y visualización |
| Flux Equalizer | https://play.google.com/store/apps/details?id=com.fluxeq.equalizer | EQ paramétrico, AutoEQ y perfiles |

Son referencias de audio/UX, no fuentes de código open source.

---

## 8. Referencias visuales

| Proyecto | Repositorio | Qué estudiar |
|---|---|---|
| **PodConnect** | https://github.com/Arijeet1811/PodConnect | Popup de conexión, auricular flotante, animación y profundidad. |
| **BluePoP** | https://github.com/Umangnamdeo/BluePoP | Popup overlay y batería. |
| **Connect Any** | https://github.com/Tyagiji10/Connect-Any- | Popups dinámicos y temas. |
| **BudsCompanion** | https://github.com/vipulmagar3432-ctrl/BudsCompanion | Popup e ilustración de producto. |
| **Sonabud** | https://github.com/cherifad/sonabud | Diseño editorial, paneles, widgets y Quick Settings. |
| **PremiumEQ** | https://github.com/melophilegreek/PremiumEQ | Curvas, comparaciones y miniaturas de presets. |
| **Realness** | https://github.com/Gitveu/Realness | Material 3 Expressive, widgets y EQ interactivo. |
| **CMF Buds Companion** | https://github.com/arushgkz/clonebudsappsupport | BouncyAnimations.kt y EarbudsIllustration.kt citados en el informe original. |

Para el hero de 1Hora Connect, estudiar primero PodConnect, CMF Buds Companion, BudsCompanion y Sonabud. Inspirarse sin copiar literalmente sus recursos o identidad.

---

## 9. Herramientas de captura y análisis

| Herramienta | Enlace | Uso |
|---|---|---|
| Wireshark | https://www.wireshark.org/ | Inspección de btsnoop, HCI y PCAP. |
| btsnoop-parser | https://pypi.org/project/btsnoop-parser/ | Parsear archivos btsnoop con Python. |
| btsnoop-adb | https://github.com/search?q=btsnoop-adb&type=repositories | Localizar herramienta de streaming HCI Android; verificar repositorio y mantenimiento. |
| btmon | https://github.com/bluez/bluez | Captura y análisis Bluetooth en Linux/BlueZ. |
| mcbluetooth | https://github.com/search?q=mcbluetooth&type=repositories | Referencia citada para exponer herramientas Bluetooth a agentes. |
| Android Bluetooth HCI snoop log | Opciones de desarrollador Android | Captura HCI del teléfono. |
| Android bugreport | Documentación Android | Diagnóstico del sistema. |

Revisar y sanitizar direcciones Bluetooth, nombres de dispositivos e identificadores antes de compartir bugreports o capturas HCI.

---

## 10. APIs y tecnologías Android

| Tecnología | Tipo | Uso |
|---|---|---|
| Android Bluetooth APIs | API del sistema | Descubrimiento y comunicación Bluetooth |
| BluetoothAdapter | API | Adaptador local |
| BluetoothDevice | API | Dispositivo remoto |
| BluetoothGatt | API | Servicios y características BLE |
| BluetoothA2dp | Perfil/API | Audio estéreo |
| BluetoothHeadset | Perfil/API | HFP |
| BluetoothCodecConfig | API | Configuración de códec reportada por Android |
| MediaSessionCompat | AndroidX | Eventos multimedia y controles AVRCP expuestos al sistema |
| AudioManager | API | Administración de audio |
| AudioEffect | API | Efectos de audio |
| DynamicsProcessing | API | EQ y procesamiento dinámico |
| AudioTrack | API | Reproducción de audio |
| LocationManager | API | Ubicación cuando una función la necesita |
| Room | AndroidX | Persistencia e historial |
| DataStore | AndroidX | Preferencias |
| Kotlin Coroutines | Kotlin | Asincronía |
| Kotlin Flow | Kotlin | Flujos de estado |
| Jetpack Compose | UI toolkit | UI declarativa |
| Material 3 | Sistema visual | Componentes Android |
| Material 3 Expressive | Sistema visual | Componentes y movimiento expresivos |
| Material You | Sistema de diseño | Color dinámico y personalización |

---

## 11. Protocolos e identificadores

### Perfiles y transportes

- Bluetooth Classic.
- BLE (Bluetooth Low Energy).
- GATT.
- HFP (Hands-Free Profile).
- A2DP.
- AVRCP.
- RFCOMM.
- SPP (Serial Port Profile).
- RACE (referencia Airoha/Flycc).
- RCSP (referencia Xiaomi/Redmi).
- TL / TL+OPPOv1 (referencia Oppo/Realme).
- Google Fast Pair.
- Apple Proximity.
- BES OTA y Wuqi OTA (referencias de firmware de otros fabricantes).

### Identificadores citados

| Identificador | Contexto |
|---|---|
| 0x180F | GATT Battery Service |
| 0x2A19 | Battery Level |
| 0xFE2C | Google Fast Pair service UUID |
| 0x004C | Company ID de Apple en manufacturer data |
| 0xFD2D | Referencia RFCOMM/SPP mencionada para OpenBuds |
| 0xAF00 | Servicio BLE mencionado para OpenBuds |
| 0x7033 | Servicio Wuqi investigado para un modelo QCY |

Estos valores describen estándares o investigaciones de otros productos. No son una tabla de UUIDs confirmada de AUT212.

---

## 12. Aplicabilidad a AUT212

| Necesidad | Referencias útiles | Aprendizaje | Evidencia que falta en AUT212 |
|---|---|---|---|
| Batería L/R/estuche | BudsCompanion, Budora, OpenBuds, LibrePods | Fallback GATT/metadata/broadcast y parsing de advertisements | GATT Battery Service, datos broadcast o payload propietario real |
| Inspector GATT | BudsCompanion, MeterProbe | Enumeración de servicios y características | Descubrir servicios reales y probar lecturas no destructivas |
| Protocolo propietario | PairFree, OpenBuds, Sonabud, LibrePods, BudsLink | Transporte, parser, command queue y documentación | Capturas HCI del AUT212 y correlación con acciones verificadas |
| Gestos táctiles | BudsCompanion, OpenBuds, PairFree | Eventos AVRCP estándar o comandos propietarios | Confirmar qué eventos producen los controles AUT212 |
| Auto/reconexión | OpenBuds, Sonabud, LibrePods | Ciclo de vida y reconexión | Validación con el teléfono y los auriculares |
| EQ de sistema | OpenEqualizer, Wavelet, SoundID, Poweramp Equalizer | Curvas, perfiles, atenuación y UX | Prueba A/B de que el efecto Android se escucha en AUT212 |
| EQ de firmware | OpenBuds, Sonabud, PairFree | Protocolo y configuración DSP en otras marcas | Comando y respuesta AUT212 verificados |
| ANC/transparencia | PairFree, OpenBuds, Sonabud, LibrePods | Modelado de estados y protocolo por fabricante | Evidencia de que AUT212 dispone de esos modos |
| Animación/hero | PodConnect, CMF Buds Companion, BudsCompanion, Sonabud | Movimiento, representación y popup | Validación visual del diseño propio |
| Perfil auditivo | SoundID | Tests A/B y preferencias | Decidir si aporta valor y qué DSP puede aplicar |
| AutoEQ | Wavelet, PremiumEQ | Importación y gestión de curvas | Curva medida para AUT212 |
| Sonido espacial | Boom y apps de audio | UX de efectos y presets | Compatibilidad técnica y efecto real |

### Reglas

1. EQ de Android y EQ interno del auricular son funciones distintas.
2. Una lectura memorizada de batería no es una lectura en vivo.
3. No atribuir a cada lado un valor que HFP entrega agregado.
4. No implementar ANC, EQ de firmware o gestos configurables sin protocolo verificado.
5. No enviar escrituras GATT desconocidas ni comandos OTA de otros modelos.
6. Toda capacidad nueva necesita evidencia reproducible y pruebas sobre hardware AUT212.

---

## 13. Licencias y reutilización

La licencia debe verificarse en el repositorio y en la versión concreta que se quiere utilizar.

| Licencia / situación | Consideración |
|---|---|
| MIT | Reutilización con conservación de avisos y licencia |
| Apache-2.0 | Avisos, indicación de cambios y concesión de patentes |
| BSD | Reutilización bajo las condiciones y avisos aplicables |
| GPL-3.0 | Distribuir una obra derivada puede obligar a distribuirla bajo GPL-3.0 y proporcionar su código fuente |
| LGPL | Uso como biblioteca sujeto a obligaciones sobre modificaciones y enlace |
| AGPL | Obligaciones adicionales relacionadas con uso por red |
| MPL | Copyleft a nivel de archivos cubiertos |
| Sin LICENSE | No asumir permiso de reutilización; se aplican derechos reservados por defecto |
| App comercial/proprietaria | Referencia funcional/UX; no copiar código, recursos o diseños protegidos |

Estudiar un patrón o implementar una solución independiente no es lo mismo que copiar una implementación cubierta por copyleft. La evaluación legal depende de los hechos, la licencia y la distribución. Antes de incorporar código GPL a 1Hora Connect, revisar compatibilidad.

SoundID, Wavelet, Boom, Equalizer y las referencias EQ Bluetooth se catalogan como productos de referencia, no como bibliotecas open source.

---

## 14. Orden recomendado de estudio

1. **BudsCompanion:** batería, inspector GATT y APIs estándar.
2. **OpenBuds:** protocolo, tabla de capacidades y verificación de hardware.
3. **PairFree:** drivers por familia de protocolo y vectores de prueba.
4. **Sonabud:** parser, cola serializada y transporte.
5. **LibrePods:** ingeniería inversa y diagnóstico de un protocolo propietario de gran alcance.
6. **Blue-Falcon / BLESSED / Nordic BLE:** evaluar si aportan valor frente a la implementación actual.
7. **OpenEqualizer / Wavelet / SoundID / Poweramp Equalizer:** procesamiento, perfiles y experiencia EQ.
8. **PodConnect / CMF Buds Companion / Sonabud:** presentación visual y animación.

### Apps comerciales como referencias

- SoundID: personalización auditiva y test A/B.
- Wavelet: AutoEQ, importación de curvas y control de clipping.
- Equalizer: EQ rápido y presets.
- Bluetooth Device Equalizer / EQ Bluetooth: perfiles para una salida Bluetooth.
- Boom: presets, graves, surround y presentación comercial de audio.

No es necesario adoptar todas las funciones. Priorizar lo que aporte valor real y pueda implementarse sin falsear las capacidades de AUT212.

---

## 15. Fuentes y documentos relacionados

### Investigación original

- [Investigación original de DeepSeek](DEEPSEEK-RESEARCH-ORIGINAL.md) — transcripción completa del informe recibido, conservada como fuente original.

### Fuentes adicionales consultadas para las apps incorporadas

- [SoundID para Android — Sonarworks](https://www.sonarworks.com/soundid/android)
- [SoundID en Google Play](https://play.google.com/store/apps/details?id=com.sonarworks.soundid.mobile)
- [Wavelet en Google Play](https://play.google.com/store/apps/details?id=com.pittvandewitt.wavelet)
- [Wavelet — documentación GitHub](https://github.com/Pittvandewitt/Wavelet)
- [Wavelet — funciones](https://github.com/Pittvandewitt/Wavelet/blob/master/docs/Features.md)
- [Wavelet — importación AutoEQ](https://github.com/Pittvandewitt/Wavelet/blob/master/docs/Import.md)
- [Equalizer de Coocent en Google Play](https://play.google.com/store/apps/details?id=bass.booster)
- [Bluetooth Device Equalizer en Google Play](https://play.google.com/store/apps/details?id=com.cac.bluetoothequalizer)
- [Equalizer For Bluetooth — ficha secundaria](https://apkfab.com/equalizer-for-bluetooth-headset/io.audiosmaxs.bassboostermusic/amp)
- [Boom en Google Play](https://play.google.com/store/apps/details?id=com.globaldelight.boom)
- [LibrePods — repositorio y licencia](https://github.com/librepods-org/librepods)
- [LibrePods — instrucciones Android](https://github.com/librepods-org/librepods/blob/main/android/README.md)

### Documentación del propio proyecto

- [Arquitectura](ARCHITECTURE.md)
- [Motor de audio](AUDIO-ENGINE.md)
- [Protocolo Bluetooth](BLUETOOTH-PROTOCOL.md)
- [Ingeniería inversa](REVERSE-ENGINEERING.md)
- [Mapa GATT](GATT-MAP.md)
- [Limitaciones conocidas](KNOWN-LIMITATIONS.md)
- [Plan de pruebas](TESTING.md)

---

## Nota de mantenimiento

Este catálogo es una base de estudio, no una garantía permanente de disponibilidad, soporte, licencia o compatibilidad. Antes de integrar una dependencia:

1. Revisar el repositorio original y su rama principal.
2. Leer el LICENSE de la versión concreta.
3. Comprobar actividad, releases, issues y dependencias.
4. Revisar permisos y comportamiento de red.
5. Evaluar compatibilidad con el stack actual de 1Hora Connect.
6. Escribir pruebas que separen los comportamientos estándar de Android de los comandos propietarios.
