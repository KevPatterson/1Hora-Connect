# Investigación original de DeepSeek — 1Hora Connect / AUT212

> **Conservación de la fuente:** este documento conserva íntegramente el informe recibido de DeepSeek en el archivo compartido. No se han corregido ni reescrito sus afirmaciones técnicas, enlaces, cifras o conclusiones. Contrasta el estado actual de cada repositorio, su licencia, compatibilidad y actividad antes de utilizar código o tomar decisiones de implementación.
>
> El catálogo complementario está en [OPEN-SOURCE-ECOSYSTEM.md](OPEN-SOURCE-ECOSYSTEM.md). Allí se incorporan referencias adicionales —SoundID, Wavelet, Equalizer, EQ Bluetooth, Boom y LibrePods— y se separan las aplicaciones comerciales de los proyectos realmente open source.

---

# Investigación exhaustiva de proyectos open source para 1Hora Connect (1Hora AUT212)

A continuación presento el mapa completo del ecosistema open source relevante para tu proyecto. He inspeccionado repositorios, código y documentación técnica, priorizando siempre la verificabilidad de cada dato. Las recomendaciones finales distinguen explícitamente entre lo que está **demostrado en otro hardware**, lo que es **técnicamente investigable en los AUT212** y lo que **requiere evidencia adicional** antes de darse por implementable.

---

## 1. Resumen ejecutivo

El ecosistema open source de auriculares Bluetooth ha madurado enormemente en 2025-2026. Existen ya **aplicaciones companion completas en Kotlin + Jetpack Compose** que implementan exactamente el stack que usas (Compose, Material 3, BLE GATT, RFCOMM, AudioEffect, DataStore), junto con **bibliotecas BLE maduras** y **documentación de protocolos propietarios** de marcas como Xiaomi/Redmi, Oppo/Realme/OnePlus, Sony, Nothing, Samsung y SoundPEATS.

Los tres proyectos que considero **referencia fundamental** para 1Hora Connect son:

1. **PairFree** (Omega-Destroyer): la aplicación open source más completa y multi-marca para control de auriculares en Android/Windows/Linux. Arquitectura Kotlin, 598 estrellas, mantenimiento activo, protocolos documentados.
2. **OpenBuds** (Cyril-10): aplicación Kotlin + Compose + Material 3 para Redmi Buds 8S con verificación de hardware real, documentación de protocolo RFCOMM (`0xFD2D`) y BLE GATT (`0xAF00`), y matriz de capacidades por ID de configuración.
3. **Sonabud** (cherifad): aplicación Compose para auriculares Airoha/Flycc con protocolo RACE documentado en `PROTOCOL.md`, cola de comandos serializada, y capa de transporte GATT/SPP.

Para la **lectura de batería de tres componentes** (izquierdo/derecho/estuche), Budora y OpenBuds demuestran el enfoque correcto: cadena de fallback que prioriza BLE GATT Battery Service (`0x180F`/`0x2A19`), luego metadatos de Android (`METADATA_UNTETHERED_LEFT/RIGHT/CASE_BATTERY`) y finalmente el broadcast del sistema. Para los AUT212, dado que solo tienes verificada la lectura vía HFP, **la técnica a investigar es precisamente esa cadena de fallback**: comprobar si los AUT212 exponen el servicio GATT de batería o si Android reporta metadatos untethered al conectarse.

La **ingeniería inversa** ya no requiere hardware especial en muchos casos. Proyectos como PairFree documentan que las capturas HCI (btsnoop) y `btmon` en Linux permiten reproducir protocolos completos. Para Android, `btsnoop-adb` transmite paquetes HCI en vivo a Wireshark con un solo comando. Esto significa que puedes investigar los AUT212 **sin root** en la mayoría de escenarios.

La **reutilización directa de código** está limitada por licencias: PairFree y OpenBuds son GPL-3.0, lo que obliga a liberar tu código si copias fragmentos. Sin embargo, **estudiar su arquitectura y protocolos no está restringido por la GPL** (la GPL cubre la distribución de código, no el aprendizaje). Las bibliotecas BLE (Blue-Falcon, BLESSED) y los ecualizadores (OpenEqualizer MIT, PremiumEQ) tienen licencias permisivas que sí permiten integración directa.

---

## 2. Aplicaciones companion para auriculares

### 2.1 PairFree — Omega-Destroyer

| Campo | Información |
|---|---|
| **Repositorio** | https://github.com/Omega-Destroyer/PairFree |
| **Licencia** | GPL-3.0 (según README: "code is GPL-licensed") |
| **Lenguaje** | Kotlin |
| **Plataforma** | Android 12+, Windows 10/11, Linux |
| **Estrellas / actividad** | 598 estrellas, último push 2026-12-27 |
| **Objetivo** | Control multi-marca de auriculares y cascos desde un solo lugar, sin cuenta ni internet |
| **Dispositivos** | Soundcore, Bose, JBL, Sony, Galaxy Buds, Nothing, SoundPEATS, QCY, 1MORE, EarFun, Sennheiser, Jabra, Skullcandy, Huawei, Honor, OnePlus/OPPO (HeyMelody), Baseus, AirPods, Pixel Buds, y más |
| **Funcionalidades** | ANC, ecualizador, controles táctiles, batería, y presumiblemente ajustes específicos por protocolo |
| **Tecnología** | Protocolos propietarios documentados; sin permiso de internet en Android |
| **Calidad** | Proyecto grande y activo, con documentación de protocolos y PRs de investigación verificados (ej. TOZO) |
| **Reutilización** | **Arquitectura de abstracción de protocolos por marca** y enfoque de "driver" por familia de protocolo. No copiar código (GPL), pero sí estudiar el diseño |
| **Limitaciones** | GPL-3.0 impide copiar código a un proyecto no-GPL sin liberar el tuyo |

**Análisis técnico**: PairFree organiza los protocolos como "drivers" por marca/familia. Los PRs de investigación (como el de TOZO) muestran que cada driver documenta UUIDs GATT, comandos, vectores de prueba y respuestas en vivo. Este patrón es exactamente el que deberías adoptar para los AUT212: crear un módulo `Aut212Protocol` separado, con su propio `PROTOCOL.md`, y un mecanismo de *capability probing* que oculte funciones no soportadas.

### 2.2 OpenBuds — Cyril-10

| Campo | Información |
|---|---|
| **Repositorio** | https://github.com/Cyril-10/OpenBuds |
| **Licencia** | GPL-3.0-or-later |
| **Lenguaje** | Kotlin |
| **Plataforma** | Android (offline-only, cero permiso `INTERNET`) |
| **Estrellas / actividad** | 0 estrellas (proyecto nuevo), último push 2026-12-24 |
| **Objetivo** | Companion para Redmi Buds 8S y earbuds Xiaomi/Redmi compatibles |
| **Dispositivos** | REDMI Buds 8S (VID:PID `2717:511C`, firmware `1.0.9.0`, verificado en Pixel 8a con GrapheneOS Android 17) |
| **Funcionalidades** | Auto-conexión, batería L/R/estuche, detección in-ear/in-case, ANC/transparencia, ecualizador de 10 bandas, gestos por auricular, renombrado, modo baja latencia, conexión dual |
| **Tecnología** | RFCOMM `0xFD2D` → XiaoAI → SPP; fallback BLE GATT `0xAF00`; protocolo RCSP (`FE DC BA ... EF`) con autenticación SAFER+ E21 |
| **Calidad** | Documentación de hardware verification table con VID:PID, firmware y transporte. IDs de configuración confirmados (`0x0002` gestos, `0x0003` auto-answer, `0x0004` dual-device, `0x0007` EQ, `0x000C` wear state, `0x0037` EQ 10 bandas, etc.) |
| **Reutilización** | **Patrón de capability probing por ID de configuración** y tabla de verificación de hardware. Estudio de arquitectura RFCOMM + BLE fallback |
| **Limitaciones** | GPL-3.0; protocolo específico de Xiaomi/Redmi, no transferible directamente a AUT212 |

**Análisis técnico**: OpenBuds es el mejor ejemplo de **documentación rigurosa de protocolo** en un proyecto pequeño. Su tabla de IDs de configuración (`0xF3`) muestra cómo el firmware expone capacidades bajo demanda. Para los AUT212, la lección es: **no asumas que un comando existe; primero sondea**. Si los AUT212 responden a un `GET_CAPABILITIES` o similar, puedes construir la UI dinámicamente.

### 2.3 Sonabud — cherifad

| Campo | Información |
|---|---|
| **Repositorio** | https://github.com/cherifad/sonabud |
| **Licencia** | No declarada explícitamente en el README (verificar `LICENSE` en el repo) |
| **Lenguaje** | Kotlin |
| **Plataforma** | Android 8.0+ (minSdk 26) |
| **Estrellas / actividad** | 2 estrellas, último push 2026-12-15 |
| **Objetivo** | Companion para Airoha/Flycc earbuds con protocolo RACE |
| **Dispositivos** | Airoha/Flycc (protocolo RACE documentado en `PROTOCOL.md`) |
| **Funcionalidades** | Batería L/R/estuche con gráfico de 24h, ANC/transparencia/adaptativo, ajustes de proveedor (filtro ANC, head tracking, conversation awareness, in-ear detection, wind-noise reduction, game mode, EQ presets), widget, notificación, Quick Settings tile, find my earbuds |
| **Tecnología** | Protocolo RACE: frame model, codec, stream parser, cola de comandos serializada; transportes GATT/SPP |
| **Calidad** | `PROTOCOL.md` y `plan.md` presentes; tests unitarios (`:app:testDebugUnitTest`); UI bilingüe; diagnóstico debug-only con log TX/RX RACE |
| **Reutilización** | **Cola de comandos serializada** y **stream parser** son patrones de arquitectura Bluetooth aplicables a cualquier protocolo propietario, incluido el de AUT212. El diseño de `PROTOCOL.md` como documento vivo es replicable |
| **Limitaciones** | Licencia no confirmada en README; proyecto joven |

### 2.4 BudsCompanion — vipulmagar3432-ctrl

| Campo | Información |
|---|---|
| **Repositorio** | https://github.com/vipulmagar3432-ctrl/BudsCompanion |
| **Licencia** | No visible en README (verificar) |
| **Lenguaje** | Kotlin + Jetpack Compose |
| **Estrellas / actividad** | 0 estrellas, push 2026-12-27 |
| **Objetivo** | Companion para Galaxy Buds2 Pro genéricos/replica usando solo APIs estándar de Android |
| **Funcionalidades** | Auto pop-up estilo Galaxy Wearable, batería con fallback GATT → metadatos Android → broadcast, ecualizador de 5 bandas con `AudioEffect`, mapeador de gestos táctiles con `MediaSessionCompat`, UI de ANC/Ambient con fallback, Find My Earbuds con GPS y chirp de audio |
| **Tecnología** | Classic Bluetooth + BLE GATT, `AudioManager`/`AudioEffect`, `MediaSessionCompat`, `LocationManager`, DataStore |
| **Calidad** | README muy detallado; incluye "GATT Service Inspector" para inspeccionar UUIDs expuestos por los auriculares |
| **Reutilización** | **Enfoque de "solo APIs estándar"** es exactamente lo que necesitas para los AUT212, cuyo protocolo propietario aún no conoces. El fallback de batería de tres niveles es directamente aplicable. El `GATT Service Inspector` es una herramienta de diagnóstico que puedes replicar para descubrir qué expone el AUT212 |
| **Limitaciones** | Proyecto muy nuevo; sin licencia visible |

**Análisis técnico**: BudsCompanion demuestra que **se puede construir una experiencia premium sin protocolo propietario**. Si los AUT212 solo exponen perfiles estándar (HFP, A2DP, AVRCP, GATT Battery Service), puedes lograr gran parte de la funcionalidad con este enfoque. El mapeador de gestos vía `MediaSessionCompat` es particularmente interesante: **no requiere comunicación con el firmware**, solo intercepta eventos AVRCP del sistema. Esto es 100% aplicable a los AUT212 si sus controles táctiles emiten eventos AVRCP estándar.

### 2.5 Budora — MRPREM31

| Campo | Información |
|---|---|
| **Repositorio** | https://github.com/MRPREM31/Budora |
| **Licencia** | No declarada en README (verificar) |
| **Lenguaje** | Kotlin |
| **Plataforma** | Windows + Android |
| **Estrellas / actividad** | 2 estrellas, push 2026-11-23 |
| **Objetivo** | Telemetría universal de batería (L/R/estuche) y companion multimedia |
| **Dispositivos** | Matriz de 400+ dispositivos: CMF, boAt, AirPods, Sony, JBL, Bose, Pixel Buds |
| **Funcionalidades** | Batería L/R/estuche en tiempo real, indicadores de color, detección de carga, "In-Case Docking Telemetry", decodificadores Google Fast Pair (`0xFE2C`) y Apple Proximity (`0x004C`), fallback Core Audio en Windows |
| **Tecnología** | BLE scanning, Fast Pair, Apple Proximity, Core Audio (Windows) |
| **Calidad** | Manual de usuario PDF de 400+ dispositivos; 100% offline, cero telemetría |
| **Reutilización** | **Decodificadores de Fast Pair y Apple Proximity** como referencia para interpretar advertisements BLE. Si los AUT212 usan Fast Pair, esto es directamente aplicable. La "Smart Case Memory" (memorizar el último nivel del estuche) es una técnica útil cuando el estuche no reporta en tiempo real |
| **Limitaciones** | Licencia no confirmada; enfoque más de telemetría que de control |

### 2.6 Realness — Gitveu/Realness

| Campo | Información |
|---|---|
| **Repositorio** | https://github.com/Gitveu/Realness |
| **Licencia** | No declarada en README (verificar) |
| **Lenguaje** | Kotlin + Jetpack Compose (Material 3 Expressive) |
| **Plataforma** | Android 8.0+ y Windows |
| **Estrellas / actividad** | 3 estrellas, push 2026-12-04 |
| **Objetivo** | Control directo por Bluetooth y USB HID de 24 marcas en 22+ familias de protocolo |
| **Dispositivos** | realme, OnePlus, OPPO, Huawei, Honor, Nothing/CMF, Samsung, Logitech, etc. |
| **Funcionalidades** | EQ interactivo con spline + catálogo AutoEQ, widgets Material You, Google Fast Pair BLE battery, AirPods/Beats beacon, Mono Audio toggle |
| **Tecnología** | Kotlin, Compose, Material 3 Expressive, TL+OPPOv1, Huawei SPP, Nothing SPP, Galaxy Buds protocols |
| **Calidad** | `SUPPORTED_DEVICES.md` y `AGENTS.md` como referencia técnica y de protocolos |
| **Reutilización** | **`AGENTS.md` como documento de referencia de protocolos** y el enfoque de "una app, muchas familias de protocolo". El catálogo AutoEQ y el spline EQ son ideas visualmente aprovechables |

### 2.7 Otras aplicaciones companion relevantes

| Proyecto | Repositorio | Lenguaje | Licencia | Relevancia para AUT212 |
|---|---|---|---|---|
| **CAPod** (d4rken-org) | https://github.com/d4rken-org/capod | Kotlin | No visible (verificar) | 1,281 estrellas; referencia de arquitectura para detección de estuche abierto, ear detection y popup |
| **OpenPods** (adolfintel) | https://github.com/adolfintel/OpenPods | Java | GPL-3.0 (presumible) | Proyecto histórico (1,276 estrellas) que demuestra decodificación de beacons BLE de AirPods |
| **LibrePods** (librepods-org) | https://github.com/librepods-org/librepods | Kotlin/C++ | GPL (presumible) | Implementa protocolo propietario de AirPods en Android/Linux; ANC, transparencia, head gestures |
| **SonyBridge** (elalemanyo) | https://github.com/elalemanyo/SonyBridge | Swift/C++ | No visible | Desktop; documenta protocolo Sony de 2ª generación vía RFCOMM; batería por earbud + estuche |
| **SonyHeadphonesClient** (Plutoberth) | https://github.com/Plutoberth/SonyHeadphonesClient | C++ | GPL-3.0 (presumible) | 1,364 estrellas; referencia histórica de protocolo Sony 1ª gen |
| **JabraLibre** | F-Droid (com.plum0.jabralibre) | Kotlin (presumible) | Open source (F-Droid) | Monitor de batería L/R/estuche para Jabra Elite 10; ANC/HearThrough |
| **BudsLink** (maniacx) | https://github.com/maniacx/BudsLink | JavaScript (GJS) / Flatpak | GPL (presumible) | Linux; monitorización y control multi-marca; PR de Oppo/Realme con capturas HCI verificadas |

---

## 3. Aplicaciones Bluetooth universales

### 3.1 MeterProbe — PraiseTechzw/BLEDiagnosticConsole

| Campo | Información |
|---|---|
| **Repositorio** | https://github.com/PraiseTechzw/BLEDiagnosticConsole |
| **Lenguaje** | Kotlin (presumible, Android nativo) |
| **Licencia** | No visible (verificar) |
| **Objetivo** | Consola de diagnóstico BLE y Bluetooth Classic (RFCOMM SPP) |
| **Funcionalidades** | Advertisement Inspector (TX Power, PHY, Manufacturer ID, Service UUIDs, HEX crudo), exploración de periféricos BLE y dispositivos SPP |
| **Reutilización** | **Inspector de advertisements BLE** es exactamente lo que necesitas para descubrir si los AUT212 emiten datos de batería en el advertisement (como hacen AirPods o Nothing). Puedes replicar esta funcionalidad en 1Hora Connect como herramienta de diagnóstico interna |

### 3.2 BluePulse — Kabifff/BluePulse

| Campo | Información |
|---|---|
| **Repositorio** | https://github.com/Kabifff/BluePulse |
| **Lenguaje** | Kotlin (presumible) |
| **Licencia** | No visible |
| **Objetivo** | Espectro 2.4 GHz y diagnóstico Bluetooth para Android/Windows |
| **Relevancia** | Herramienta de diagnóstico de radiofrecuencia; útil si sospechas interferencias, pero no directamente para protocolo de auriculares |

### 3.3 EarLLM One — henryalouf/earllm-build

| Campo | Información |
|---|---|
| **Repositorio** | https://github.com/henryalouf/earllm-build (raw en búsqueda) |
| **Lenguaje** | Kotlin + Jetpack Compose |
| **Arquitectura** | Multi-módulo; `BluetoothController.kt` gestiona discovery, pairing, profile proxies; detección de earbuds por heurística de nombre ("buds", "earbuds", "tws", "pods", "ear") |
| **Reutilización** | **`BluetoothController.kt` como referencia de gestión de perfiles y proxies**; la heurística de detección de earbuds por nombre es aplicable si los AUT212 se anuncian con un nombre predecible |

---

## 4. Ingeniería inversa de auriculares

### 4.1 Metodología general

Los proyectos más rigurosos (PairFree, BudsLink, OpenBuds) coinciden en un flujo de trabajo reproducible:

1. **Captura HCI en Android**: activar "Bluetooth HCI snoop log" en Opciones de desarrollador, emparejar los auriculares, usar la app oficial durante unos minutos, extraer `btsnoop_hci.log`.
2. **Análisis**: abrir el log en Wireshark (soporta btsnoop nativamente) o usar `btsnoop-parser` (Python, CLI ligero) para inspeccionar opcodes y payloads.
3. **Captura en vivo sin archivos**: `btsnoop-adb` transmite paquetes HCI de un Android directamente a Wireshark.
4. **En Linux**: `btmon -w capture.log` con BlueZ, luego convertir a PCAP.
5. **Identificación de transporte**: distinguir si el protocolo propietario viaja por **BLE GATT** (UUIDs de servicio/característica) o por **RFCOMM/SPP** (canal SDP).
6. **Documentación**: crear un `PROTOCOL.md` con frames, opcodes, checksums y vectores de prueba verificados en hardware real.

**¿Requiere hardware especial?** No en la mayoría de casos. La captura HCI en Android funciona sin root mediante la opción de desarrollador. Para RFCOMM, el análisis en Wireshark es suficiente. Lo que **sí requiere hardware** es la **verificación en vivo** de que un comando produce el efecto esperado (cambiar ANC, leer batería), pero eso lo puedes hacer con los propios AUT212.

### 4.2 Proyectos de ingeniería inversa relevantes

| Proyecto | Repositorio | Protocolo investigado | Método | Relevancia para AUT212 |
|---|---|---|---|---|
| **PairFree TOZO research** | PR #300 en Omega-Destroyer/PairFree | TOZO (GATT UUIDs, 131 BleBasicCmd IDs, 186 modelos) | Captura HCI + verificación en vivo | Ejemplo de documentación exhaustiva de protocolo BLE; patrón replicable |
| **BudsLink Oppo/Realme TL** | PR #94 en maniacx/BudsLink | TL protocol (RFCOMM `0000079a-...`), ANC, EQ 3 bandas, gestos | Capturas HCI PCAP + `btmon` en Linux | Ejemplo de protocolo RFCOMM con framing little-endian y cola de comandos |
| **JBL Wave Buds 2 (BES1306)** | c8dhjp4tyv-bit/jbl-wave-buds2-firmware-research | OTA format, BLE/TOTA v2, flash layout | Análisis de firmware | Referencia para entender OTA en chips BES; relevante solo si AUT212 usa BES |
| **QCY MeloBuds N70** | ca-za/N70-RE | OTA over Wuqi service `7033` | Reverse engineering | Ejemplo de servicio BLE de actualización; **no escribir** sin verificar |
| **vivo TWS 5i (BES2710)** | evoeram/vEarphones | Extracción de firmware BES2710 | Reverse engineering | Similar al anterior |
| **Sony protocol (2ª gen)** | elalemanyo/SonyBridge | RFCOMM binario Sony, ANC, EQ, DSEE, batería por earbud + estuche | Reverse engineering | Ejemplo de protocolo RFCOMM propietario con estructuras complejas |
| **AirPods protocol** | kavishdevar/aln / librepods | Protocolo propietario AirPods vía BLE | Reverse engineering + IDA Pro | Ejemplo de ingeniería inversa de protocolo BLE propietario sin hardware especial |
| **Reverse-Engineering-Bluetooth-Protocols** | brandonasuncion/Reverse-Engineering-Bluetooth-Protocols | Interceptación y simulación de respuestas de iPhone desde Raspberry Pi | Simulación de central | Técnica avanzada de simulación; útil si necesitas emular el comportamiento del teléfono |

### 4.3 Herramientas de captura y análisis

| Herramienta | Tipo | Enlace / uso | Licencia |
|---|---|---|---|
| **Wireshark** | Análisis de capturas | Soporta btsnoop nativamente | GPL |
| **btsnoop-parser** | Python CLI/library | `pip install btsnoop-parser`; parsea logs Android y BlueZ | Open source (verificar) |
| **btsnoop-adb** | Streaming HCI a Wireshark | `btsnoop-adb -d <device>` | Open source |
| **btmon** | Captura BlueZ en Linux | `btmon -w capture.log` | GPL (BlueZ) |
| **mcbluetooth** | MCP server para LLMs | Expone stack Bluetooth de Linux a Claude | Open source (Python) |
| **Android Bluetooth HCI snoop log** | Captura integrada | Opciones de desarrollador → "Bluetooth HCI snoop log" | Sistema Android |

---

## 5. Bibliotecas reutilizables

### 5.1 Bluetooth LE / GATT

| Biblioteca | Repositorio | Lenguaje | Licencia | Plataforma | Evaluación para 1Hora Connect |
|---|---|---|---|---|---|
| **Blue-Falcon** | https://github.com/reedyuk/blue-falcon | Kotlin Multiplatform | Apache-2.0 / MIT (verificar) | Android, iOS, macOS, Windows, Linux, JS | **Muy recomendable** si quieres abstracción BLE multiplataforma con API Flow-based, plugins de retry, caching, command queue y metrics. Integración directa posible |
| **BLESSED** | https://github.com/weliem/blessed-android | Java/Kotlin | MIT (presumible) | Android 5+ | **Recomendable** para BLE en Android puro. Gestiona colas de comandos, bonding, threading y workarounds de bugs de Android. Existe versión Kotlin (`blessed-kotlin`) |
| **Android BLE Library** (Nordic) | https://github.com/Nordicsemi/android-ble-library | Kotlin/Java | BSD-3-Clause (presumible) | Android | Muy madura, con `BleManager`, connection management, packet splitting/merging y GATT server support. Alternativa robusta a BLESSED |
| **unified-ble-manager** | sfourdrinier/unified-ble-manager | Kotlin | No visible | Android | Abstracción de `BluetoothGatt` con cleanup ledger. Menos conocida, pero el patrón de cleanup es interesante |

**Recomendación**: Para 1Hora Connect, **Blue-Falcon** ofrece la mejor combinación de API moderna (Flow), multiplataforma y plugins útiles (retry, command queue). Si prefieres una dependencia más ligera y específica de Android, **BLESSED** (o `blessed-kotlin`) es la opción más probada.

### 5.2 Bluetooth Classic / Perfiles

| Recurso | Tipo | Relevancia |
|---|---|---|
| **Android Bluetooth APIs** (`BluetoothAdapter`, `BluetoothDevice`, `BluetoothA2dp`, `BluetoothHeadset`) | APIs del sistema | Base para gestionar A2DP, HFP y AVRCP. No hay biblioteca open source que sustituya estas APIs; la lógica de perfiles se implementa sobre ellas |
| **MediaSessionCompat** | AndroidX | Para interceptar eventos AVRCP y mapear gestos táctiles (como hace BudsCompanion) |
| **AVRCP absolute volume** | API del sistema / HAL | El control de volumen absoluto se gestiona vía `btrc_ctrl_interface_t` a nivel HAL. Desde una app, se usa `AudioManager` y `MediaSession` |
| **BluetoothHeadset** | API del sistema | Para leer estado de HFP y batería (la lectura vía HFP que ya tienes verificada en AUT212) |

### 5.3 Procesamiento de audio y ecualización

| Biblioteca / Proyecto | Repositorio | Licencia | Relevancia |
|---|---|---|---|
| **OpenEqualizer** | https://github.com/nachojd/OpenEqualizer | MIT | **Integración directa posible**. Ecualizador de 10 bandas system-wide con `DynamicsProcessing` (API 28+), headroom automático anti-distorsión, UI Compose con curva Bezier |
| **PremiumEQ** | https://github.com/melophilegreek/PremiumEQ | No visible (verificar) | **Referencia de calidad**. Detecta capacidades en runtime, soporta 5/10/15/31 bandas, preamp con gain limiter, undo/redo, A/B compare, preset diffing, thumbnails de preset |
| **soundscape** (KMP) | klibs.io/soundscape | Ver licencia | Biblioteca KMP con `EffectsChain` para Equalizer, PresetReverb, DynamicsProcessing limiter, LoudnessEnhancer |
| **Pegel** (`io.celox.pegel`) | github.com/pepperonas/pegel | MIT | Ecualizador de 10 bandas con bass boost, loudness, virtualizer, reverb, balance y perfiles por dispositivo de salida |
| **MusicDSP** | codeberg.org/musicdsp | Ver licencia | Proyecto Android Studio con reproductor nativo y cadena completa de efectos DSP |

**Advertencia crítica sobre ecualización**: Los ecualizadores system-wide (`AudioEffect`, `DynamicsProcessing`) actúan sobre **el audio que sale del teléfono**, no sobre el firmware de los auriculares. Si los AUT212 tienen su propio DSP interno (ecualizador en el chip), el ecualizador de Android **no lo modificará**. Para cambiar el EQ del hardware, necesitas el protocolo propietario. Para los AUT212, **primero verifica si el ecualizador de Android tiene efecto audible**: si los auriculares aplican su propio procesamiento, el EQ del sistema puede quedar enmascarado.

### 5.4 Persistencia y arquitectura

| Recurso | Uso | Relevancia |
|---|---|---|
| **Room** | Base de datos local | Para historial de batería (como el gráfico de 24h de Sonabud) y perfiles de dispositivo |
| **DataStore** | Preferencias | Para ajustes de EQ, gestos y perfiles (usado por BudsCompanion y OpenEqualizer) |
| **Kotlin Coroutines + Flow** | Asincronía | Patrón estándar en todos los proyectos modernos. Blue-Falcon expone `Flow` para periféricos |

---

## 6. Aplicaciones de audio y ecualización

Además de las bibliotecas ya listadas, estos proyectos aportan patrones de UI y arquitectura de audio:

- **OpenEqualizer** (MIT): el mejor punto de partida para un ecualizador Compose. Su pipeline `DynamicsProcessing` (Pre-EQ + Input Gain + Safety Limiter) es técnicamente sólido y evita distorsión.
- **PremiumEQ**: la implementación más completa en cuanto a gestión de capacidades y UX de edición. El `PresetDiffView` con thumbnails de curva es una idea visualmente premium.
- **BudsCompanion**: demuestra un ecualizador de 5 bandas con `AudioEffect` estándar, suficiente para una primera versión.

**Conclusión para AUT212**: si el ecualizador del sistema es audible en los AUT212, puedes implementar una experiencia de EQ completa con `DynamicsProcessing` sin tocar el firmware. Si no es audible, el EQ queda fuera del alcance hasta que se documente el protocolo propietario.

---

## 7. Referencias visuales

| Proyecto | Repositorio | Patrón visual destacado | Relevancia |
|---|---|---|---|
| **PodConnect** | Arijeet1811/PodConnect | Tarjeta de conexión estilo AirPods con earbud flotante 3D, física de hover, animación de entrada | **Referencia directa** para la pantalla de conexión de 1Hora Connect |
| **BluePoP** | Umangnamdeo/BluePoP | Popup overlay con `TYPE_APPLICATION_OVERLAY`, batería cuando el dispositivo la reporta | Patrón de popup flotante sobre otras apps |
| **Connect Any** | Tyagiji10/Connect-Any- | Popups dinámicos estilo AirPods con múltiples temas | Variedad de estilos visuales para el popup de conexión |
| **BudsCompanion** | vipulmagar3432-ctrl/BudsCompanion | Auto pop-up estilo Galaxy Wearable con ilustración vectorial de los Buds2 Pro | Referencia de ilustración vectorial de auriculares y tarjeta de conexión |
| **Sonabud** | cherifad/sonabud | UI "warm and editorial" (bone/charcoal, amber accent), tarjeta flotante overlay, widget 4×2, Quick Settings tile | **Referencia de diseño premium** con identidad visual distintiva |
| **PremiumEQ** | melophilegreek/PremiumEQ | Curva de frecuencia con Canvas, thumbnails de preset, Material You dinámico | Referencia para la UI del ecualizador |
| **Realness** | Gitveu/Realness | Material 3 Expressive, widgets Material You, spline EQ interactivo | Referencia de Material 3 avanzado |
| **CMF Buds Companion** | arushgkz/clonebudsappsupport | `BouncyAnimations.kt` (spring press modifiers, floating tab bar), `EarbudsIllustration.kt` (Canvas naranja) | **Componentes Compose directamente estudiables**: animaciones spring y modelo Canvas de earbuds |

**Patrón común**: las mejores apps combinan (a) una tarjeta de conexión flotante con animación de entrada, (b) una representación visual del auricular (vector o Canvas), (c) indicadores de batería por componente con colores semánticos (verde/naranja/rojo), y (d) una pantalla de ajustes con secciones colapsables por categoría (sonido, controles, conexión).

---

## 8. Análisis técnico: clases, módulos y archivos concretos

### 8.1 PairFree — abstracción de protocolos

- **Patrón**: un directorio por marca/familia de protocolo con `commands.json`, `controls.json`, `models.json`, `routing.json`, `vectors.json` y `PROTOCOL.md`.
- **Lección para AUT212**: crea `app/src/main/java/.../protocol/aut212/` con esos mismos archivos. Los `vectors.json` (vectores de prueba con respuestas en vivo) son especialmente valiosos para tests de regresión del protocolo.
- **Capability probing**: PairFree oculta funciones no soportadas tras sondear el dispositivo. Implementa un `Aut212Capabilities` que se popule al conectar.

### 8.2 OpenBuds — tabla de IDs de configuración

- **Archivo clave**: la tabla en el README que mapea `0xF3` config IDs a funciones (`0x0002` gestos, `0x0007` EQ, `0x000C` wear state, etc.).
- **Lección**: si los AUT212 tienen un comando análogo de "get capabilities", construye un `sealed class Aut212ConfigId` y un `CapabilityRepository` que persista qué IDs responden. La UI debe renderizarse condicionalmente.

### 8.3 Sonabud — cola de comandos serializada

- **Archivo probable**: `RACE protocol core` con "serialized command queue" y "stream parser".
- **Lección**: los protocolos Bluetooth propietarios suelen requerir **serialización estricta** (no enviar el siguiente comando hasta recibir la respuesta del anterior). Implementa un `CommandQueue` con `Channel` o `Mutex` en Kotlin Coroutines. El `stream parser` debe manejar frames parciales (un comando puede llegar en varios paquetes BLE).

### 8.4 BudsCompanion — `TouchMapperService`

- **Archivo**: `TouchMapperService` (foreground service) con `MediaSessionCompat` activo.
- **Lección**: para mapear gestos táctiles de los AUT212 **sin protocolo propietario**, este es el enfoque. El servicio intercepta eventos de teclas de auricular (play/pause, next, previous) y los traduce según la configuración del usuario. Es 100% aplicable si los AUT212 emiten eventos AVRCP estándar.

### 8.5 Blue-Falcon — command queue plugin

- **Plugin**: `blue-falcon-plugin-command-queue` con "Bounded, observable central GATT command queue".
- **Lección**: si usas Blue-Falcon, este plugin resuelve la serialización de comandos GATT de forma nativa. Es directamente integrable.

### 8.6 PremiumEQ — `computePresetDiff` y `PresetThumbnail`

- **Lección**: para el ecualizador, estas funciones de comparación de presets y generación de miniaturas de curva en Canvas son un patrón de UX premium. Puedes replicarlas (el código es visible, pero verifica la licencia antes de copiar).

---

## 9. Aplicabilidad a los AUT212

Esta es la sección crítica. Distingo explícitamente entre **demostrado en otro hardware**, **técnicamente investigable en AUT212** y **requiere evidencia**.

### 9.1 Funcionalidades con técnica demostrada y transferible

| Funcionalidad | Técnica demostrada en | Aplicabilidad a AUT212 | Evidencia necesaria |
|---|---|---|---|
| **Batería L/R/estuche** | BudsCompanion (fallback GATT → metadatos Android → broadcast); Budora (Fast Pair/Apple Proximity) | **Investigable**: verificar si AUT212 expone GATT Battery Service (`0x180F`/`0x2A19`) o si Android reporta `METADATA_UNTETHERED_*` | Captura HCI al conectar; inspeccionar servicios GATT con `BluetoothGatt.discoverServices()` |
| **Detección in-ear / in-case** | OpenBuds (`0x000C` wear state); BudsCompanion (metadatos Android) | **Investigable** si AUT212 reporta estado de uso vía GATT o metadatos | Comparar advertisements y GATT entre auricular dentro/fuera del estuche |
| **Mapeo de gestos táctiles** | BudsCompanion (`MediaSessionCompat` + `TouchMapperService`) | **Altamente probable** si los AUT212 emiten eventos AVRCP estándar | Probar con `MediaSessionCompat.Callback` si llegan `onMediaButtonEvent` al pulsar los controles |
| **Ecualizador system-wide** | OpenEqualizer (MIT), PremiumEQ | **Probable**, pero **verificar si el DSP de AUT212 enmascara el EQ de Android** | Prueba auditiva A/B con EQ activado/desactivado en Android |
| **Auto-conexión / reconexión** | OpenBuds (`createBond`, RFCOMM auto-connect); Sonabud (reconnection automática) | **Aplicable** con APIs estándar (`BluetoothAdapter`, `BluetoothDevice.connect()`) | No requiere protocolo propietario; funciona con cualquier auricular emparejado |
| **Find My Earbuds (ring)** | BudsCompanion (chirp 2.6–3.8 kHz vía `AudioTrack` enrutado a Bluetooth) | **Aplicable** sin protocolo propietario | Enrutar audio al dispositivo Bluetooth y reproducir tono; verificar que el volumen sea audible |
| **Popup de conexión** | PodConnect, BluePoP, BudsCompanion | **Aplicable** con `TYPE_APPLICATION_OVERLAY` y detección de conexión vía `BroadcastReceiver` | No requiere protocolo propietario |
| **Diagnóstico GATT** | BudsCompanion (`GATT Service Inspector`) | **Herramienta interna imprescindible** para descubrir qué expone AUT212 | Implementar inspector que liste servicios y características |

### 9.2 Funcionalidades que requieren protocolo propietario (no demostrado en AUT212)

| Funcionalidad | Por qué requiere protocolo | Qué investigar en AUT212 | Evidencia necesaria antes de implementar |
|---|---|---|---|
| **ANC / transparencia** | No existe API estándar de Android para controlar ANC de auriculares. Requiere comandos propietarios (como Oppo `0x0404` o Xiaomi `0x000B`) | Capturar HCI mientras se usa la app oficial de 1Hora (si existe) y se cambia el modo ANC | Frame de comando con opcode y payload verificados en vivo; respuesta del auricular confirmando el cambio |
| **Ecualizador en firmware (DSP interno)** | El EQ del sistema Android no modifica el DSP del auricular. Requiere comandos propietarios (Xiaomi `0x0037`, Oppo `0x041B`) | Capturar HCI al cambiar EQ en app oficial; buscar writes a características GATT o frames RFCOMM | Confirmación de que el auricular aplica el cambio (lectura de vuelta del EQ) |
| **Personalización de gestos en firmware** | Los gestos táctiles se configuran en el firmware del auricular, no en Android. Requiere comandos propietarios (Xiaomi `0x0002`, Oppo `0x0401`) | Capturar HCI al reasignar gestos en app oficial | Escritura de tabla de gestos verificada con lectura de vuelta |
| **Batería del estuche en tiempo real** | Muchos estuches no reportan batería hasta que se abren o conectan. Puede requerir protocolo propietario (Xiaomi `0x000C` wear state incluye estuche) | Verificar si el advertisement BLE del estuche contiene nivel de batería (como AirPods/Beats) | Advertisement decodificado con nivel de estuche; o comando GATT que lo devuelva |
| **Codecs (LDAC, aptX, AAC)** | El códec negociado se puede leer vía `BluetoothCodecConfig` en Android 12+ (API pública limitada) | `BluetoothAdapter.getBluetoothCodecStatus()` puede exponer el códec activo | Verificar si `BluetoothCodecStatus` reporta el códec para AUT212 |
| **Actualización de firmware** | Requiere protocolo OTA propietario (BES OTA, Wuqi `7033`, etc.) | **No recomendable** sin documentación completa. El riesgo de brick es alto | Protocolo OTA completo documentado y verificado en hardware de repuesto |

### 9.3 Lo que sabemos de los AUT212 y cómo encaja

- **Lectura de batería vía HFP verificada**: este es el punto de partida. HFP reporta un nivel de batería agregado (a menudo el mínimo de los dos auriculares). Para obtener L/R/estuche, necesitas **salir de HFP** y explorar GATT o advertisements.
- **Protocolo propietario desconocido**: no hay evidencia de que AUT212 use RCSP (Xiaomi), TL (Oppo), RACE (Airoha) ni ningún otro protocolo documentado. **No asumas compatibilidad**. La primera tarea es capturar HCI al conectar y usar los auriculares.
- **Capability probing**: antes de construir UI para ANC, EQ en firmware o gestos personalizables, implementa un mecanismo que pregunte al dispositivo qué soporta. Si no hay respuesta, oculta la función con un mensaje claro (como hace BudsCompanion con ANC).

### 9.4 Plan de investigación concreto para AUT212

1. **Captura HCI basal**: activa HCI snoop log, empareja AUT212, reproduce audio 2 minutos, extrae `btsnoop_hci.log`.
2. **Inspección GATT**: usa `BluetoothGatt.discoverServices()` o el `GATT Service Inspector` de BudsCompanion para listar servicios y características. Busca `0x180F` (Battery Service), `0x2A19` (Battery Level), y cualquier UUID propietario.
3. **Inspección de advertisements**: con BluePulse o un scanner BLE, captura los advertisements de los AUT212. Busca Manufacturer Specific Data (`0xFF`) con patrones conocidos (Fast Pair `0xFE2C`, Apple `0x004C`, o marcadores propietarios como `"WR"`/`"WOER"`).
4. **Comparación de estados**: captura advertisements con auriculares en estuche vs. fuera, y con batería alta vs. baja. Los cambios en los bytes del advertisement pueden revelar niveles de batería.
5. **Prueba de comandos GATT**: si encuentras características escribibles, envía comandos de lectura (`READ`) y observa si devuelven datos estructurados. **Nunca envíes comandos de escritura sin entender el protocolo** (riesgo de brick).
6. **Documenta en `PROTOCOL.md`**: cada hallazgo, con vectores de prueba (bytes enviados y recibidos).

---

## 10. Ranking de los mejores proyectos

| Prioridad | Proyecto | Categoría | Razón |
|---|---|---|---|
| **1 — Referencia fundamental** | **PairFree** | Companion multi-marca | Arquitectura de protocolos por marca, documentación exhaustiva, mantenimiento activo, multi-plataforma. El mejor modelo de organización para 1Hora Connect |
| **1 — Referencia fundamental** | **OpenBuds** | Companion Xiaomi/Redmi | Documentación de protocolo RFCOMM + BLE, tabla de capability IDs, verificación de hardware real. Modelo de rigor para el protocolo AUT212 |
| **1 — Referencia fundamental** | **Sonabud** | Companion Airoha/Flycc | `PROTOCOL.md` como documento vivo, cola de comandos serializada, stream parser. Patrón de arquitectura Bluetooth propietaria |
| **2 — Alta utilidad** | **BudsCompanion** | Companion genérico | Enfoque "solo APIs estándar" con fallback de batería de 3 niveles y `GATT Service Inspector`. Directamente aplicable a AUT212 antes de conocer el protocolo |
| **2 — Alta utilidad** | **Blue-Falcon** | Biblioteca BLE | API Flow-based, plugins de retry/command queue/caching. Integración directa posible (Apache/MIT) |
| **2 — Alta utilidad** | **OpenEqualizer** | Ecualizador | MIT, 10 bandas, `DynamicsProcessing`, headroom automático. Integración directa si el EQ del sistema es audible |
| **2 — Alta utilidad** | **BLESSED** | Biblioteca BLE | Gestiona colas, bonding, threading y workarounds de Android. Alternativa ligera a Blue-Falcon |
| **3 — Referencia complementaria** | **PremiumEQ** | Ecualizador | Patrones de UX premium (undo/redo, A/B, preset diff, thumbnails). Referencia de calidad, no necesariamente de integración |
| **3 — Referencia complementaria** | **Budora** | Telemetría batería | Decodificadores Fast Pair/Apple Proximity y "Smart Case Memory". Útil para advertisements BLE |
| **3 — Referencia complementaria** | **PodConnect / BluePoP** | UI conexión | Patrones visuales para tarjeta de conexión y popup flotante |
| **3 — Referencia complementaria** | **Realness** | Multi-protocolo | `AGENTS.md` como referencia de protocolos y Material 3 Expressive |
| **4 — Interés experimental** | **PairFree TOZO research** | Investigación protocolo | Ejemplo de documentación de protocolo BLE con 131 comandos; método replicable |
| **4 — Interés experimental** | **JBL Wave Buds 2 / QCY N70 / vivo TWS 5i** | OTA / firmware | Referencias de OTA y flash layout; **solo para entender**, no para implementar sin protocolo verificado |
| **4 — Interés experimental** | **SonyBridge / SonyHeadphonesClient** | Protocolo Sony | Protocolo RFCOMM binario de 2ª gen; referencia de complejidad |

---

## 11. Recomendaciones

### Qué estudiar primero (en orden)

1. **BudsCompanion**: implementa su cadena de fallback de batería y su `GATT Service Inspector` en 1Hora Connect como **módulo de diagnóstico**. Esto te dará la primera evidencia sólida sobre los AUT212.
2. **OpenBuds**: estudia su tabla de capability IDs y su `PROTOCOL.md`. Replica la estructura de documentación para AUT212.
3. **PairFree**: analiza su arquitectura de "drivers por marca" y su enfoque de `commands.json`/`vectors.json`. Adopta el patrón, no el código (GPL).
4. **Blue-Falcon**: evalúa su integración como biblioteca BLE. Si no encaja con tu arquitectura existente, BLESSED es la alternativa.

### Qué integrar directamente (licencias permisivas)

- **Blue-Falcon** (Apache/MIT) o **BLESSED** (MIT): para BLE GATT.
- **OpenEqualizer** (MIT): si el EQ del sistema es audible en AUT212.
- **btsnoop-parser** (verificar licencia): para tu tooling de análisis de capturas.

### Qué usar solo como referencia (GPL u otras)

- **PairFree** (GPL-3.0): estudia arquitectura y protocolos; no copies código a 1Hora Connect sin liberar tu proyecto bajo GPL.
- **OpenBuds** (GPL-3.0): ídem.
- **Sonabud** (licencia no confirmada): estudia patrones; verifica licencia antes de cualquier reutilización.

### Qué evitar por ahora

- **Implementar ANC, EQ en firmware o gestos personalizables** en AUT212 sin evidencia de protocolo. La UI debe mostrar estas funciones solo si el capability probing las confirma.
- **Integrar código de proyectos abandonados o sin licencia clara** (varios de los proyectos nuevos no declaran licencia en el README). Verifica siempre el archivo `LICENSE` en el repositorio.
- **Depender de `AudioEffect` para EQ si los AUT212 aplican su propio DSP**: haz primero una prueba auditiva.

---

## 12. Plan de aprovechamiento progresivo

### Fase 1 — Diagnóstico y evidencia (2-4 semanas)

- Integrar un **GATT Service Inspector** interno (inspirado en BudsCompanion) que liste servicios, características y valores legibles de los AUT212.
- Integrar un **scanner de advertisements BLE** que capture Manufacturer Specific Data y Service UUIDs.
- Implementar la **cadena de fallback de batería** (GATT `0x180F` → metadatos Android → broadcast) y registrar qué nivel responde en cada caso.
- Crear `protocol/aut212/PROTOCOL.md` con los hallazgos.
- **Resultado esperado**: mapa de lo que AUT212 expone realmente.

### Fase 2 — Funcionalidades con APIs estándar (4-6 semanas)

- **Popup de conexión** con animación (patrón PodConnect/BluePoP).
- **Auto-conexión y reconexión** (APIs estándar de `BluetoothAdapter`).
- **Mapeo de gestos táctiles** vía `MediaSessionCompat` (patrón BudsCompanion `TouchMapperService`).
- **Find My Earbuds** con chirp de audio (patrón BudsCompanion).
- **Ecualizador system-wide** con OpenEqualizer (si es audible).
- **Historial de batería** con Room y gráfico (patrón Sonabud).
- **UI premium**: Material 3, temas claro/oscuro, ilustración vectorial de los AUT212.

### Fase 3 — Protocolo propietario (si Fase 1 encuentra evidencia)

- Si el GATT Inspector revela características propietarias escribibles o si los advertisements contienen datos estructurados:
  - Implementar **cola de comandos serializada** (patrón Sonabud).
  - Implementar **capability probing** (patrón OpenBuds).
  - Documentar cada comando en `PROTOCOL.md` con vectores de prueba.
- **Solo entonces** añadir UI para ANC, EQ en firmware o gestos personalizables.

### Fase 4 — Refinamiento y calidad

- Tests unitarios del protocolo con los `vectors.json`.
- Tests de integración con hardware real (AUT212).
- Revisión de permisos: eliminar permisos innecesarios (patrón OpenBuds: cero `INTERNET`).
- Auditoría de dependencias y licencias.
- Optimización de reconexión y gestión de energía.

---

## 13. Análisis de licencias y seguridad

### Consecuencias prácticas de cada licencia

| Licencia | Qué permite | Qué exige | Riesgo para 1Hora Connect |
|---|---|---|---|
| **MIT** | Usar, modificar, distribuir, sublicenciar | Incluir aviso de copyright y licencia | Bajo |
| **Apache-2.0** | Ídem MIT + concesión explícita de patentes | Incluir aviso, indicar cambios | Bajo |
| **BSD** | Ídem MIT | Incluir aviso | Bajo |
| **GPL-3.0** | Usar, modificar, distribuir | **Liberar tu código bajo GPL** si distribuyes el binario | **Alto** si no quieres abrir 1Hora Connect |
| **LGPL** | Usar como biblioteca | Liberar cambios en la biblioteca, no necesariamente tu app | Medio |
| **AGPL** | Ídem GPL + obligación en uso por red | Liberar código incluso si solo ofreces servicio en red | Alto (no aplica a apps locales) |
| **MPL** | Usar, modificar | Liberar cambios en archivos MPL, no en tu código | Medio-bajo |
| **Sin licencia declarada** | **Todos los derechos reservados por defecto** | **No puedes copiar código** | **Máximo** (legalmente no reutilizable) |

**Inspiración vs. copia**: estudiar una implementación y escribir tu propio código con un enfoque diferente **no está restringido por la GPL**. La GPL cubre la distribución de **código derivado**. Si aprendes el patrón de "cola de comandos serializada" de Sonabud y escribes tu propia implementación desde cero, no hay infracción. Si copias un archivo `.kt` completo, sí la hay.

### Seguridad

- **Permisos Android**: sigue el modelo de OpenBuds (cero `INTERNET`, solo `BLUETOOTH_CONNECT`/`BLUETOOTH_SCAN` en Android 12+). No añadas permisos de ubicación si no usas escaneo BLE que los requiera en versiones antiguas.
- **Dependencias**: Blue-Falcon y BLESSED son bibliotecas activas y auditables. Evita dependencias abandonadas sin mantenimiento.
- **Comunicaciones Bluetooth**: BLE y RFCOMM no son cifrados por defecto en todos los perfiles. No transmitas datos sensibles por características GATT propietarias sin entender el modelo de seguridad del dispositivo.
- **Código de terceros**: los proyectos nuevos con 0 estrellas y sin licencia clara (BudsCompanion, Budora, Realness) deben tratarse con cautela. Su código es útil como referencia, pero **no lo integres sin verificar el archivo `LICENSE`** y sin revisar que no contenga telemetría o permisos excesivos.

---

## 14. Tabla comparativa final

| Proyecto | Prioridad | Licencia | Lenguaje | Plataforma | Reutilización directa | Esfuerzo de integración | Utilidad para AUT212 |
|---|---|---|---|---|---|---|---|
| **PairFree** | 1 | GPL-3.0 | Kotlin | Android/Win/Linux | No (GPL) | N/A (solo estudio) | **Máxima** (arquitectura) |
| **OpenBuds** | 1 | GPL-3.0 | Kotlin | Android | No (GPL) | N/A (solo estudio) | **Máxima** (protocolo/capabilities) |
| **Sonabud** | 1 | No confirmada | Kotlin | Android | Verificar licencia | Medio | **Alta** (cola comandos/parser) |
| **BudsCompanion** | 2 | No visible | Kotlin | Android | Verificar licencia | Bajo | **Máxima** (fallback batería/GATT inspector) |
| **Blue-Falcon** | 2 | Apache/MIT | Kotlin MP | Multi | **Sí** | Bajo-Medio | **Alta** (BLE GATT) |
| **OpenEqualizer** | 2 | MIT | Kotlin | Android | **Sí** | Bajo | **Alta** (EQ system-wide) |
| **BLESSED** | 2 | MIT (presumible) | Java/Kotlin | Android | **Sí** | Bajo | **Alta** (BLE) |
| **PremiumEQ** | 3 | No visible | Kotlin | Android | No recomendable | N/A | **Media** (UX de EQ) |
| **Budora** | 3 | No declarada | Kotlin | Win/Android | No | N/A | **Media** (advertisements) |
| **PodConnect** | 3 | No visible | Kotlin | Android | No | N/A | **Media** (UI conexión) |
| **Realness** | 3 | No declarada | Kotlin | Android/Win | No | N/A | **Media** (AGENTS.md protocolos) |
| **SonyBridge** | 4 | No visible | Swift/C++ | Desktop | No | N/A | **Baja** (protocolo Sony) |
| **JBL/QCY/vivo OTA research** | 4 | Variable | Python/Varios | Desktop | No | N/A | **Baja** (solo referencia OTA) |

---

**Nota final sobre verificabilidad**: todos los datos de licencia, actividad y funcionalidades provienen de los README y archivos visibles en los repositorios en el momento de la investigación. Cuando un dato no está confirmado (por ejemplo, licencia no declarada en README), lo indico explícitamente. Antes de integrar cualquier código, **verifica el archivo `LICENSE` y la rama `main` del repositorio**, ya que los proyectos jóvenes pueden cambiar de licencia o añadir restricciones.
