# Experiencia de producto y dirección visual

## Referencia de producto

Sony Sound Connect es la referencia funcional y de calidad mínima. Su aplicación organiza el estado del dispositivo, la representación visual del producto, los niveles de batería, los controles de sonido, el ecualizador y otras funciones del modelo compatible. La propia Sony aclara que las opciones disponibles cambian según el modelo de auricular.

Referencias oficiales:
- https://www.sony.com/electronics/support/wireless-headphones-bluetooth-headphones/linkbuds-s/software/00269130
- https://www.sony-asia.com/electronics/support/audio-video/articles/00186711

La interfaz de 1Hora Connect debe igualar o superar la sensación de producto terminado, la claridad, la jerarquía y la calidad de interacción. No debe copiar el logotipo, renders, ilustraciones, textos, iconografía, código ni distribución exacta de Sony.

## Objetivo visual

Crear una app de audio de gama alta, con identidad 1Hora:
- Estética oscura, tecnológica y sobria.
- Fondos azul noche/grafito y superficies en capas.
- Acentos azul eléctrico y cian para información activa.
- Estados positivos en verde y estados pendientes en ámbar.
- Tipografía de alta legibilidad y jerarquía clara.
- Radios amplios, espacios generosos, contraste suficiente y microinteracciones discretas.
- Render/ilustración original del producto, identificada como ilustrativa hasta disponer de un modelo visual exacto autorizado.
- Animaciones suaves, sin perjudicar rendimiento, autonomía ni accesibilidad.
- Diseño mobile-first para pantallas Android pequeñas y grandes.

## Estructura de navegación

### Dispositivo
- Nombre del producto, estado de conexión y representación visual.
- Batería del auricular conectado, con porcentaje y hora de actualización.
- Fuente de lectura identificada como HFP.
- Estado de conexión y perfil observado.
- Batería del estuche separada y marcada como no disponible hasta verificar telemetría.
- Acciones/gestos observados, distinguiendo comandos AVRCP de la personalización física que todavía no está implementada.

### Sonido
- Espacio visual para la futura experiencia de ecualización.
- No presentar sliders ni presets como funcionales hasta implementar un motor real.
- Diferenciar ecualización local Android de escritura de parámetros al DSP interno.
- ANC, sonido ambiente y modo gaming deben seguir marcados como no verificados hasta demostrar que AUT212 los soporta y que existe una API/protocolo de control válido.

### Sistema
- Estado HFP y última lectura de batería.
- Protocolos vistos en las capturas, etiquetados como hallazgos de investigación, no como telemetría en vivo si no existe esa medición.
- Diagnóstico exportable sin direcciones MAC ni datos privados del sistema.
- Información transparente del estado de investigación.

## UI entregada en la rama

La primera evolución visual incluye:
- Tema oscuro con paleta noche, azul y cian.
- Cabecera de marca 1HORA CONNECT y estado de conexión.
- Hero de dispositivo con arte vectorial original y texto que lo identifica como ilustrativo.
- Tarjeta de batería con anillo de progreso y fuente HFP.
- Tarjeta de conexión, estado del estuche y gestos encontrados.
- Pestañas Dispositivo, Sonido y Sistema.
- Pantalla de sonido que comunica los límites del ecualizador/DSP sin mostrar controles falsos.
- Diagnóstico de protocolos y acción real para copiar un informe técnico sin direcciones MAC.
- Animación de estado y navegación.

Esta es una base de diseño y no el cierre visual. Antes de producción deben hacerse capturas en el Galaxy S24 FE, revisar tamaños de fuente, contraste, áreas táctiles, navegación gestual, recortes, teclado y barras del sistema, además de iterar detalles de acabado.

## Criterios de calidad visual

- No mostrar datos que el protocolo no proporciona.
- No usar el mismo estado visual para funciones activas y experimentales.
- No mostrar botones que no ejecutan acciones.
- Jerarquía: dispositivo y batería primero; configuración y diagnóstico después.
- La pantalla principal debe comunicar el estado en pocos segundos.
- El porcentaje no debe aparecer como lectura actual hasta recibir un evento válido en la sesión.
- Mantener una experiencia coherente al desconectar auriculares y al denegar permisos.
- Verificar escalado del sistema, alto contraste, TalkBack y objetivos táctiles.
