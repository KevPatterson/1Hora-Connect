# Hero animado del 1Hora AUT212

**Estado:** implementado en `feature/aut212-animated-earbuds-hero`  
**Pantalla:** Dispositivo · `DeviceHero`  
**Tecnología:** Kotlin + Jetpack Compose Canvas  
**Asset:** `app/src/main/res/drawable-nodpi/aut212_product.png` (fotografía local ya existente)

## Referencia visual

El GIF de Sound Connect muestra dos auriculares separados, suspendidos sobre un fondo limpio. La entrada combina desplazamiento, giro y asentamiento en una composición final. La implementación conserva esa lectura visual, pero utiliza la identidad mineral/porcelana de 1Hora Connect.

## Tratamiento de la fotografía

La fotografía AUT212 existente muestra los auriculares junto al estuche. El hero no dibuja la imagen completa: extrae dos regiones independientes del bitmap y aplica una máscara de silueta a cada una. El resultado visible contiene únicamente los dos auriculares negros; el estuche queda fuera de la composición.

- Imagen original empaquetada en la aplicación.
- Sin descarga remota, SDK de imágenes ni permiso de Internet adicional.
- No se generan porcentajes, LED, sensores o piezas del producto que no aparezcan en la fotografía.
- El arte se presenta como fotografía real del producto, no como render 3D.

## Secuencia de entrada

1. El auricular izquierdo entra desde arriba/izquierda, reduce su giro y escala hasta la posición final.
2. El derecho entra desde abajo/derecha con trayectoria y rotación independientes.
3. Ambos terminan en una composición estática. No existe animación infinita, pulso ni parallax permanente.

La secuencia dura aproximadamente 1,12 s y usa una curva de desaceleración. El resto de la pantalla no espera a que termine: conexión, navegación y controles siguen disponibles.

## Accesibilidad y rendimiento

- Se consulta `LocalReduceMotion`; con movimiento reducido la composición aparece directamente en su estado final.
- El Canvas expone una descripción semántica de los dos auriculares.
- No se usa vídeo/GIF en bucle ni se decodifica contenido de red.
- La imagen se carga una vez mediante `remember`.
- El hero mantiene un contraste alto: producto negro sobre superficie porcelana.
- El Signal Rail conserva significado de estado real de conexión; no se anima como adorno.

## Límites técnicos preservados

Esta mejora es visual. No cambia el protocolo Bluetooth, la lectura HFP, las sesiones, las estimaciones ni la información de batería. No representa ni simula la batería del estuche o porcentajes independientes izquierdo/derecho.

## Validación pendiente

El cambio debe pasar `testDebugUnitTest`, `assembleDebug` y `lintDebug` mediante el workflow Android CI. La inspección final de recorte, siluetas, escala y secuencia debe hacerse en un emulador y en el Galaxy S24 FE; no se declara validación visual física hasta realizarla.
