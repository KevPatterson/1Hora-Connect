# Rediseño de inicio y hero animado del 1Hora AUT212

**Rama:** feature/aut212-animated-earbuds-hero  
**PR:** #4 · draft  
**Pantalla:** Dispositivo · DeviceHero  
**Tecnología:** Kotlin + Jetpack Compose Canvas  
**Identidad:** Nocturne Copper

## Objetivo

Reemplazar la presentación anterior de la pantalla Dispositivo por una composición visual de audio premium y hacer que los dos auriculares AUT212 sean los protagonistas. Sound Connect se utiliza como referencia de calidad y coreografía de entrada, no como diseño que se deba copiar.

El rediseño cambia la jerarquía, el tratamiento de la fotografía, la paleta global, los elementos del hero y la lectura de batería. No modifica el comportamiento Bluetooth ni las funciones de negocio.

## Arte de producto

**Asset local:** app/src/main/res/drawable-nodpi/aut212_product.png  
**Dimensiones de origen:** 720 × 720 px  
**Tipo:** fotografía real negra del AUT212 en fondo blanco, en la que también aparece el estuche.

El componente no dibuja la fotografía completa. Extrae dos ventanas independientes del bitmap —una por auricular— y limita cada dibujo mediante un trazado Path. La ventana izquierda comienza en x=180, y=132, y usa 166×140 px; la derecha comienza en x=366, y=184, y usa 158×146 px. Las coordenadas se escalan con las dimensiones reales del bitmap.

Los Paths limitan cada zona a una silueta redondeada. Esta técnica conserva el detalle fotográfico del producto, pero las máscaras son trazados manuales y no alfa original. Es obligatorio revisar el recorte visualmente para detectar bordes blancos, halos, fragmentos del estuche, partes omitidas o deformaciones. Si aparece alguno, el siguiente ajuste debe producir cut-outs alfa independientes a partir de la fotografía original, no ampliar los trazados geométricos a ciegas.

No se añaden luces, puertos, sensores, LED ni piezas que no existan en la fotografía original.

## Coreografía

La secuencia se ejecuta una sola vez al entrar en composición:

1. El auricular izquierdo parte fuera de su posición final, desde arriba/izquierda, con escala reducida y giro propio.
2. El derecho entra desde abajo/derecha, con giro, escala y trayectoria independientes.
3. El inicio del auricular derecho tiene un desfase breve frente al izquierdo.
4. Ambos reducen la rotación y la escala hasta quedar asentados en el hero.
5. El arte queda estático al terminar; no hay flotación o parallax permanente.

Duración nominal actual: 1,56 s. El progreso se dibuja desde Canvas y no bloquea conexión, navegación ni controles.

## Composición de la pantalla Dispositivo

- Hero de estudio oscuro de 358 dp con grafito, iluminación cobre y el modelo AUT212.
- Estado CONECTADO/DESCONECTADO basado en el estado real del monitor Bluetooth.
- Lectura principal de batería tipográfica en gran formato.
- Fuente HFP, estado sin lectura y timestamp visibles cuando corresponda.
- Indicador lineal discreto; no se usa el anillo decorativo anterior.
- Se conservan permisos, sesiones de autonomía, estimación, seguimiento, datos de conexión, estado del estuche y gestos identificados.

La pantalla no presenta la batería del estuche como disponible. Tampoco inventa lecturas separadas izquierda/derecha.

## Sistema visual

La identidad global pasa a Nocturne Copper:
- Negro/grafito como base.
- Cobre para acento y luz de producto.
- Plata fría para texto y superficies claras.
- Verde jade para estado positivo.
- Ámbar para advertencias.

El tema claro y oscuro permanecen soportados. Las superficies y controles compartidos siguen usando componentes Material 3; los colores pasan por OneHoraPalette.

## Accesibilidad

- Reduce Motion usa LocalReduceMotion.
- Animator duration scale igual a cero salta a la composición final.
- El Canvas expone una descripción TalkBack de los dos auriculares.
- El estado de conexión se comunica mediante texto y color, no solo color.
- Los controles operativos siguen siendo componentes nativos.
- Las instrucciones y explicaciones tienen tamaños superiores a la versión anterior.

## Rendimiento

- El bitmap se empaqueta localmente y no requiere red.
- No se añaden dependencias ni SDK de imagen.
- No se añade un GIF o vídeo en bucle.
- El bitmap se carga como recurso Compose; la animación se limita al Canvas del hero.
- No se ejecutan escaneos Bluetooth adicionales ni cambios de telemetría.

## Límites técnicos

Este PR es un rediseño visual. No modifica protocolo Bluetooth, lectura HFP, sesiones, estimaciones, permisos ni servicio de seguimiento.

La fuente HFP disponible no permite atribuir una batería a cada lado. La caja continúa en estado «En estudio» hasta descubrir un protocolo verificable.

## Validación requerida

Pendiente de completar después del rediseño:
- [ ] Ejecutar testDebugUnitTest.
- [ ] Ejecutar assembleDebug.
- [ ] Ejecutar lintDebug.
- [ ] Inspeccionar el recorte y el fotograma final en emulador.
- [ ] Verificar el primer arranque y Reduce Motion.
- [ ] Revisar modo claro/oscuro y escala de fuente grande.
- [ ] Instalar en Galaxy S24 FE y comprobar fluidez, composición y gestos reales.

No declarar la calidad final de los recortes ni la fluidez en hardware hasta disponer de esas capturas y pruebas.
