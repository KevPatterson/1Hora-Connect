# 1HORA CONNECT — Brand & Android Design System

**Versión:** 3.0 · **Estado:** Nueva dirección visual aprobada e implementada en la pantalla Dispositivo  
**Plataforma:** Android nativo · Kotlin · Jetpack Compose · Material 3  
**Dispositivo objetivo inicial:** Samsung Galaxy S24 FE · 1Hora AUT212

> **AUDIO, MADE TANGIBLE.**  
> La tecnología de tus auriculares, presentada con carácter y datos honestos.

Este documento sustituye la dirección visual anterior «Instrumento mineral». La estética anterior deja de ser una restricción. La verdad funcional, la accesibilidad, los patrones nativos de Android y el comportamiento técnico siguen siendo obligatorios.

## 1. Posicionamiento

1Hora Connect es la companion app de los auriculares 1Hora AUT212. Su trabajo es conectar, leer y explicar el estado observable del dispositivo, además de ofrecer las funciones de sonido y autonomía que la app realmente puede ejecutar.

**Personalidad:** audaz, precisa, sensorial, técnica y cuidada.  
**Promesa:** «Tus auriculares, bajo control. Cada dato con su origen».

La experiencia debe sentirse como una aplicación de audio comercial premium, no como un panel de diagnóstico ni una imitación de Sony Sound Connect. Sound Connect es referencia de calidad de interacción y movimiento, no una plantilla para copiar.

## 2. Nuevo mundo visual: Nocturne Copper

La dirección se inspira en fotografía de producto de estudio: negro anodizado, grafito, metal, reflejos cálidos y una iluminación cobre que revela la forma sin competir con ella.

**Firma visual:** los dos AUT212 negros fotografiados por separado, suspendidos sobre una atmósfera oscura de estudio. Su entrada coreografiada es el elemento memorable de la pantalla Dispositivo.

El cobre se reserva para acentos, luz y acciones; el jade/verde identifica estados válidos o conectados; el rojo queda para errores. No utilizar glow neón, gradientes arcoíris ni partículas como sustituto de dirección artística.

### Paleta

| Token | HEX | Uso |
|---|---|---|
| Nocturne Black | #090C0F | Fondo oscuro principal |
| Carbon Surface | #0C1013 | Fondo general |
| Graphite Panel | #141A1E | Superficie |
| Alloy Raised | #1D252A | Superficie elevada |
| Graphite Edge | #303A40 | Bordes |
| Porcelain White | #F2F0EA | Texto principal oscuro |
| Silver Mist | #B3BEC3 | Texto secundario oscuro |
| Muted Alloy | #859198 | Metadatos |
| Copper Signal | #D58D67 | Acento de marca |
| Copper Highlight | #F0AE87 | Acento destacado |
| Connected Jade | #95CBAF | Estado positivo |
| Alloy Cyan | #9BBFC9 | Información secundaria |
| Warning Amber | #E1AD79 | Advertencias |
| Chalk Silver | #F1F4F5 | Fondo claro |
| Light Alloy | #E9EFF1 | Superficie clara |
| Ink Carbon | #1A2226 | Texto claro |

Los colores se centralizan en roles de tema Material 3. Los componentes comunes deben consumir la paleta y evitar hex sueltos cuando exista un token semántico equivalente. El hero puede usar colores de arte específicos porque es una composición de fotografía, no un control.

## 3. Tipografía

La jerarquía es editorial y de producto, con cifras grandes cuando aportan lectura inmediata y etiquetas contenidas para contexto.

- Utilizar los roles tipográficos Material 3 y unidades sp.
- La fuente de sistema Android es el fallback actual; no empaquetar fuentes nuevas sin verificar licencia, renderizado y atribución.
- Los números principales pueden crecer y usar peso semibold.
- El texto explicativo debe conservar legibilidad con escalas de fuente del sistema.
- Ningún dato crítico debe depender de metadatos pequeños.

Escala de referencia, no valores rígidos por componente:
- Dato principal: 48–56 sp.
- Título de superficie: 28–32 sp.
- Título de sección: 18–20 sp.
- Cuerpo: 14–16 sp.
- Etiquetas y metadatos: 12 sp como mínimo, sin usarlos para instrucciones críticas.

## 4. Geometría y ritmo

Escala espacial base de 4 dp.

- Margen horizontal base: 20 dp.
- Separación entre bloques: 16–24 dp.
- Controles táctiles: mínimo 48×48 dp y al menos 8 dp entre objetivos.
- Superficie de producto: radio amplio y propio; evitar que todo el contenido se convierta en la misma tarjeta.
- Superficies de información: agrupar por tarea, no por decoración.
- En dispositivos estrechos, los datos deben reorganizarse verticalmente y no recortarse.

## 5. Arquitectura de información

Modo de producto: **Operate**. La persona entra para consultar o ejecutar una tarea.

Destinos:
1. **Dispositivo** — conexión, batería, sesiones y seguimiento.
2. **Sonido** — ecualización local Android, si el efecto está disponible.
3. **Historial** — sesiones y tendencia de autonomía.
4. **Sistema** — permisos, diagnóstico, apariencia y privacidad.

Usar NavigationBar Material 3 en ancho compacto y NavigationRail/Drawer si se soporta ancho expandido. Back de Android y predictive Back deben funcionar. No copiar navegación iOS.

## 6. Reglas por pantalla

### Dispositivo

La primera pantalla debe resolver en segundos: ¿qué modelo tengo conectado?, ¿qué lectura está disponible?, ¿qué acción puedo realizar?

Orden visual:
1. Hero de producto AUT212 con fotografía real de ambos auriculares.
2. Estado de conexión textual y claramente identificable.
3. Lectura de batería disponible, origen HFP y hora de actualización.
4. Sesiones y estimación de autonomía cuando existan datos suficientes.
5. Seguimiento, estado de conexión detallado, estuche y gestos identificados.

El hero puede dominar el primer viewport, pero nunca bloquear acciones ni ocultar los datos operativos importantes. La pantalla debe seguir siendo usable con texto ampliado y en tamaños compactos.

### Sonido

Mostrar solo controles que actúen realmente. Etiquetar el ecualizador como **local de Android**; no sugerir que modifica el DSP interno del AUT212. Mostrar incompatibilidad o indisponibilidad explícitamente.

### Historial

- Sesiones en orden cronológico.
- Comparar solo sesiones completas, del mismo modo y con calidad suficiente.
- Diferenciar duración registrada y autonomía normalizada.
- Mostrar huecos e interrupciones; no unir datos discontinuos.
- Usar «Tendencia de autonomía», nunca «Salud de batería» o SOH sin medición real.

### Sistema

Permisos, seguimiento, diagnóstico, versión, privacidad, apariencia y datos locales. Pedir permisos en contexto, no todos al iniciar.

## 7. Datos y límites técnicos

- La lectura actual de batería procede del indicador recibido por el perfil HFP.
- No afirmar que HFP identifica el auricular izquierdo o derecho cuando el evento no incluye esa identificación.
- No presentar porcentajes independientes por auricular.
- La batería del estuche permanece «En estudio» hasta verificar un protocolo que permita leerla.
- La autonomía es una estimación basada en muestras, no una especificación del fabricante.
- El estado Bluetooth, el seguimiento en segundo plano y la sesión de autonomía son conceptos distintos y deben conservar etiquetas diferentes.

La estética jamás justifica simular sensores, porcentajes, emparejamiento, latencia, ANC, codec, volumen interno ni funciones no verificadas.

## 8. Componentes

- **Product Hero:** fotografía auténtica, sin el estuche, sin modificar la identidad física del producto.
- **Device Status:** nombre, estado textual y acción contextual.
- **Battery Readout:** porcentaje únicamente cuando existe, fuente, timestamp y precisión real.
- **Estimate Panel:** tiempo, confianza, ventana observada y explicación.
- **Session Panel:** modo elegido, duración, lecturas e integridad.
- **Primary Action:** acción principal del contexto, estados disabled/loading y feedback.
- **Status:** texto + señal visual; nunca color aislado.
- **Empty/Error:** explicar qué ocurre y cómo recuperarse.

No usar emoji como iconografía. Utilizar iconos Material/Android coherentes para las acciones estándar. Las firmas de producto deben ser propias.

## 9. Motion

El movimiento debe hacer visible el producto y reforzar la comprensión.

### Entrada del AUT212
- Dos auriculares independientes, fotografiados en la imagen local del producto.
- El izquierdo y el derecho comienzan fuera de su posición definitiva.
- Cada uno utiliza trayectoria, escala y rotación propias.
- La entrada tiene un pequeño desfase para que se perciban como dos objetos distintos.
- La secuencia termina en reposo; no mantiene flotación o parallax infinitos.
- La duración actual del arte es de aproximadamente 1,65 s.
- El resto de la pantalla y sus acciones permanecen utilizables durante la animación.
- La secuencia se reproduce una vez por entrada a la pantalla y no se reinicia en cambios de configuración.
- Con Reduce Motion o Animator duration scale igual a cero, el hero aparece directamente en su posición final.

### Resto de la interfaz
- Feedback: 100–140 ms.
- Cambio de estado: 180–240 ms.
- Cambio de destino: 220–280 ms.
- Sin pulsos infinitos, partículas, rebotes ni movimiento decorativo continuo.

## 10. Android nativo y accesibilidad

Material 3 gobierna estructura, navegación, controles y comportamiento. El mundo visual propio se expresa mediante roles de tema, tipografía, formas, fotografía y motion; no se importan patrones de iOS.

- Kotlin + Jetpack Compose.
- NavigationBar/NavigationRail Material 3.
- 48×48 dp mínimo para objetivos táctiles y al menos 8 dp entre controles.
- Insets de status/navigation/IME y Back nativo.
- sp, escalado de fuente y layouts adaptables.
- TalkBack, semántica, orden de foco y descripciones.
- Contraste WCAG AA y estado no dependiente solo del color.
- Tema claro/oscuro de primera clase.
- Reducir movimiento cuando el sistema lo solicita.

## 11. Rendimiento y calidad de assets

- Preferir fotografía local optimizada; nada de descargas remotas en el arranque.
- Evitar blur de pantalla completa, transparencias extensas y sombras pesadas.
- Evitar recomposiciones innecesarias.
- No hacer polling ni scans Bluetooth agresivos.
- Mantener servicios activos solo por solicitud explícita.
- Verificar en emulador y teléfono real; Preview no demuestra rendimiento.

**Nota de implementación del arte actual:** el recurso `aut212_product.png` (720×720) es la fotografía original del producto y se conserva como fuente. Para el hero se generaron dos recortes PNG con transparencia real (`aut212_left_earbud.png` y `aut212_right_earbud.png`) a partir de esa fotografía, separando los dos auriculares y excluyendo el estuche. El código dibuja estos PNG directamente (sin máscaras geométricas de Path) y conserva proporción, píxeles y antialiasado originales. La validación final de contorno debe hacerse en un render real sobre fondos oscuro, gris, blanco y el hero definitivo; si se detecta halo o fragmento residual, el recorte debe refinarse.

## 12. Uso de las dos skills

### Apple Design Skill
Repositorio: https://github.com/dickwu/apple-design-skill  
Skill del repositorio: .opencode/skills/apple-design/.

Usar principios de propósito, agencia, responsabilidad, familiaridad, flexibilidad, simplicidad, craft y delight. En Android aplicar fundamentos de accesibilidad, tipografía, color, layout y motion; no importar convenciones visuales iOS. Contrastar las decisiones de plataforma con Material 3.

### Impeccable
Repositorio: https://github.com/pbakaus/impeccable  
Skill: .opencode/skills/impeccable/.

Usar sus guías de craft, Android nativo, accesibilidad, animación, layout y polish. El criterio de un rediseño permite reemplazar el mundo visual anterior, no la verdad del producto ni las convenciones de Android.

## 13. Criterios de aceptación

- [ ] La identidad Nocturne Copper se mantiene coherente entre destinos.
- [ ] El hero utiliza la fotografía real del AUT212 y muestra solo los dos auriculares.
- [ ] No hay fragmentos visibles del estuche, halos blancos ni deformación del producto.
- [ ] La entrada tiene movimiento diferenciado, termina en reposo y respeta Reduce Motion.
- [ ] La conexión y la lectura de batería son datos reales con su origen.
- [ ] No se inventa porcentaje por lado ni batería del estuche.
- [ ] Tema oscuro y claro revisados.
- [ ] Roles Material 3 y navegación nativa preservados.
- [ ] TalkBack, contraste AA, fuente ampliada y targets 48 dp verificados.
- [ ] Build, pruebas y lint ejecutados después del rediseño.
- [ ] Capturas verificables de emulador y Galaxy S24 FE.
- [ ] Revisión de Apple Design Skill y de Impeccable documentada.

**Criterio final:** 1Hora Connect debe sentirse como una companion app de audio premium, reconocible por su presentación del AUT212, sin sacrificar confianza, claridad ni comportamiento Android nativo.
