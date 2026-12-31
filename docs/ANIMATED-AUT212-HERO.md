# Rediseño de inicio y hero animado del 1Hora AUT212

**Rama:** feature/aut212-animated-earbuds-hero  
**PR:** #4 (draft)  
**Pantalla:** Dispositivo / `DeviceHero`  
**Tecnología:** Kotlin + Jetpack Compose Canvas  
**Identidad:** Nocturne Copper

## Objetivo

Reemplazar la presentación anterior de la pantalla Dispositivo por una composición visual de audio premium y hacer que los dos auriculares AUT212 sean los protagonistas. Sound Connect se utiliza como referencia de calidad y coreografía de entrada, no como diseño que se deba copiar.

El rediseño cambia la jerarquía, el tratamiento de la fotografía, la paleta global, los elementos del hero y la lectura de batería. No modifica el comportamiento Bluetooth ni las funciones de negocio.

## Arte de producto

**Fuente original:** `app/src/main/res/drawable-nodpi/aut212_product.png`  
**Dimensiones de origen:** 720 × 720 px  
**Tipo:** fotografía real del AUT212 negro en fondo blanco; en la toma original también aparece el estuche.

Recursos usados por el hero:
- `app/src/main/res/drawable-nodpi/aut212_left_earbud.png` (recorte con transparencia real)
- `app/src/main/res/drawable-nodpi/aut212_right_earbud.png` (recorte con transparencia real)

Los recortes se generan a partir de la fotografía original, excluyendo el estuche y conservando los píxeles originales del producto (forma, superficie y antialiasado de borde). El código dibuja estos PNG directamente con `drawImage`; no usa máscaras geométricas `Path` para simular el contorno del producto.

No se añaden luces, puertos, sensores, LED ni piezas que no existan en la fotografía original. El asset original se conserva.

### Validación de recorte

La generación de los PNG se realizó por script local (PowerShell/.NET, máscara por luminancia + región de recorte) porque el entorno no disponía de Pillow/OpenCV. Esto resuelve la exigencia estructural de usar recortes con alfa real en lugar de siluetas geométricas, pero **el contorno debe revisarse visualmente en un render real** (emulador/dispositivo) sobre fondo negro, gris, blanco y sobre el hero oscuro. Si aparece halo, borde blanco o fragmento residual del estuche, hay que refinar los PNG.

## Coreografía

La secuencia se ejecuta una vez al entrar en la pantalla Dispositivo:

1. El auricular izquierdo entra desde arriba/izquierda con escala reducida y rotación propia.
2. El derecho entra desde abajo/derecha con trayectoria, escala y rotación independientes.
3. El inicio del derecho tiene desfase respecto al izquierdo.
4. Ambos desaceleran y se asientan en su posición final.
5. La sombra de contacto se ajusta durante el aterrizaje (más suave al inicio, más definida al final).
6. El arte queda estático al terminar; no hay flotación ni parallax permanente.

Duración nominal actual: 1,65 s. La animación se dibuja en `Canvas` y no bloquea la interacción del resto de la pantalla.

Política de reproducción: se reproduce una vez por entrada y no se reinicia en cambios de configuración (estado guardado con `rememberSaveable`). Si el usuario sale y regresa a la pantalla y la composición se recrea sin estado guardado, la entrada puede reproducirse de nuevo; no se fuerza reinicio en rotación.

## Composición de la pantalla Dispositivo

- Hero de estudio oscuro (380 dp) con grafito, iluminación cobre y el modelo AUT212.
- Estado CONECTADO/DESCONECTADO basado en el estado real del monitor Bluetooth.
- Lectura principal de batería tipográfica en gran formato.
- Fuente HFP, estado sin lectura y marca de actualización visibles cuando corresponden.
- Indicador lineal discreto; no se usa el anillo decorativo anterior.
- Se conservan permisos, sesiones de autonomía, estimación, seguimiento, datos de conexión, estado del estuche y gestos identificados.

La pantalla no presenta la batería del estuche como disponible. Tampoco inventa lecturas separadas izquierda/derecha.

## Sistema visual

Identidad global Nocturne Copper:
- Negro/grafito como base.
- Cobre para acento y luz de producto.
- Plata/frío para texto y superficies claras.
- Verde jade para estado positivo.
- Ámbar para advertencias.

El tema claro y oscuro permanecen soportados. Las superficies y controles compartidos usan componentes Material 3; los colores pasan por `OneHoraPalette`. Se ajustaron tokens de contraste en modo claro (texto terciario y acento) para cumplir WCAG AA en texto normal.

## Accesibilidad

- `LocalReduceMotion` se alimenta de `ANIMATOR_DURATION_SCALE == 0f`.
- Con Reduce Motion / escala de animación en cero, el hero aparece directamente en posición final.
- El `Canvas` expone descripción TalkBack de los dos auriculares.
- El estado de conexión se comunica mediante texto y color, no solo color.
- Los controles operativos siguen siendo componentes nativos Material 3.
- Se añadió `FlowRow` para los chips de gestos y se limitaron líneas en textos del hero para reducir cortes en fuentes grandes.

## Rendimiento

- Los bitmaps son locales (`drawable-nodpi`) y no requieren red.
- No se añadieron dependencias.
- No se usa GIF ni vídeo en bucle.
- La animación termina en reposo (sin bucles infinitos).
- No se ejecutan escaneos Bluetooth adicionales ni cambios de telemetría.

## Límites técnicos

Este PR es un rediseño visual. No modifica protocolo Bluetooth, lectura HFP, sesiones, estimaciones, permisos ni servicio de seguimiento.

La fuente HFP disponible no permite atribuir una batería a cada lado. La caja continúa en estado "En estudio" hasta descubrir un protocolo verificable.

## Validación realizada en este entorno

- [x] Revisión estática de código Kotlin/Compose (hero, tema, pantallas, navegación, permisos).
- [x] Verificación de que la animación no bloquea interacción (solo `Canvas`, sin overlay modal).
- [x] Verificación de política de Reduce Motion / animator duration scale en código (`Theme.kt` + `AnimatedAut212EarbudsArtwork.kt`).
- [x] Cálculo WCAG de pares de color principales (texto normal >= 4.5:1 en los tokens corregidos).
- [x] Generación de recortes PNG con alfa real y comprobación de distribución de transparencia (bordes semitransparentes presentes).
- [x] Comprobación de presencia de recursos y referencias (`R.drawable.aut212_left_earbud` / `aut212_right_earbud`).
- [ ] Ejecutar `testDebugUnitTest` (no disponible: no hay Gradle/Java/Android SDK en PATH en este entorno).
- [ ] Ejecutar `assembleDebug` (no disponible en este entorno).
- [ ] Ejecutar `lintDebug` (no disponible en este entorno).
- [ ] Confirmar CI verde del último commit en GitHub Actions tras los cambios locales.
- [ ] Inspeccionar el recorte y el fotograma final en emulador.
- [ ] Verificar primer arranque, regreso a Dispositivo y Reduce Motion en dispositivo/emulador.
- [ ] Revisar modo claro/oscuro y escala de fuente grande en capturas reales.
- [ ] Instalar en Galaxy S24 FE y comprobar fluidez y composición.

No se declara validación visual en hardware/emulador ni ejecución de Gradle/CI para estos cambios locales porque el entorno no disponía de las herramientas necesarias.
