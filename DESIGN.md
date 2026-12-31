# 1HORA CONNECT — Brand & Android Design System

**Versión:** 2.1 · **Estado:** Directriz de producto y diseño aprobada  
**Plataforma:** Android nativo · Kotlin · Jetpack Compose · Material 3  
**Dispositivo objetivo inicial:** Samsung Galaxy S24 FE · 1Hora AUT212

> **SIGNAL, MADE TANGIBLE.**  
> Convertir señales técnicas invisibles en información clara, útil y honesta.

Este documento es la fuente de verdad de marca, UX y UI. Toda implementación nueva o rediseño debe respetarlo y mantener la verdad técnica del producto.

## 1. Posicionamiento

1Hora Connect es una herramienta de precisión para comprender el estado, la energía y el comportamiento observable de los auriculares 1Hora AUT212. No es un reproductor musical, un panel de laboratorio ni una copia de Sony Sound Connect.

**Personalidad:** precisa, serena, táctil, técnicamente rigurosa y humana.  
**Promesa:** «Entiende lo que tus auriculares hacen. Distingue lo que todavía no sabemos».

La calidad premium nace de la composición, el detalle, el comportamiento y la honestidad. No de añadir brillos, animaciones, tarjetas o controles sin función.

## 2. Concepto de arte: Instrumento mineral

El lenguaje visual combina grafito anodizado, cerámica técnica, metal satinado y una señal mineral. La interfaz debe sentirse como un instrumento de audio de ingeniería fina: sobrio, exacto y agradable de tocar.

### Firma propietaria: Signal Rail
Trazo lineal segmentado que representa conexión, progreso o evolución de una medición. Solo aparece cuando existe un estado real que comunicar. No se anima en bucle ni se usa como decoración repetitiva.

### Firma de datos: Precision Index
Los datos principales utilizan cifras tabulares, unidades diferenciadas y contexto. Una estimación siempre debe identificarse como estimación e indicar ventana de observación y confianza. Nunca mostrar precisión decimal si la fuente HFP solo informa pasos discretos del 10 %.

### Composición
- Un foco dominante por pantalla.
- Asimetría controlada y alineación óptica.
- Espacio negativo intencional, sin desperdiciar área útil.
- Agrupación por proximidad; no envolver cada dato en una tarjeta.
- Bordes y tonos antes que sombras.
- Composiciones específicas para la tarea de cada pantalla, con una gramática visual común.

## 3. Identidad cromática

Paleta propietaria derivada de materiales minerales. No usar azul eléctrico, violeta, cian neón, gradientes multicolor ni glow.

| Token | HEX | Uso |
|---|---|---|
| Night Carbon | #111719 | Fondo oscuro |
| Deep Slate | #192225 | Superficie |
| Machined Graphite | #222D30 | Superficie elevada |
| Graphite Edge | #354144 | Bordes |
| Porcelain Text | #E9E7DF | Texto principal oscuro |
| Mineral Mist | #AEB9B4 | Texto secundario oscuro |
| Signal Jade | #9BCDBB | Acción positiva y estado válido |
| Signal Jade Deep | #315E51 | Acento sobre tema claro |
| Fired Clay | #C98770 | Advertencia |
| Chalk Mineral | #E7E8E1 | Fondo claro |
| Ceramic Surface | #F3F3ED | Superficie clara |
| Ink Carbon | #1B2526 | Texto principal claro |
| Muted Stone | #66736E | Texto secundario claro |

**Reglas:** Signal Jade es escaso y significativo; Fired Clay nunca indica éxito; rojo solo para error grave/destructivo. No comunicar estado solo con color. Contraste WCAG AA mínimo. El modo oscuro es la expresión principal; el claro se diseña como cerámica mate, no como inversión automática.

## 4. Tipografía

Dirección tipográfica: grotesca técnica abierta para lectura y monoespaciada para mediciones. La firma del logotipo será lettering vectorial original.

- Principal: Azeret Sans Variable, tras verificar licencia, disponibilidad y renderizado Android.
- Datos: Azeret Mono para cifras, tiempos, unidades e identificadores.
- No usar monoespaciada en párrafos.
- No descargar ni empaquetar fuentes sin verificar licencia y registrar atribución.
- Si la fuente no se incorpora todavía, utilizar la fuente de sistema Android mediante roles Material 3. No sustituirla por una fuente genérica sin justificación.

Escala objetivo:
- Dato principal: 40–48 sp, peso 500–600, cifras tabulares.
- Título de pantalla: 28–32 sp, peso 600.
- Sección: 19–21 sp, peso 600.
- Texto principal: 16 sp mínimo.
- Etiquetas: 14 sp.
- Metadatos: 12 sp mínimo y nunca para información crítica.

## 5. Geometría y ritmo

Escala espacial base 4 dp: 4, 8, 12, 16, 20, 24, 32, 40, 48 y 64 dp.

- Margen horizontal: 20–24 dp.
- Separación entre grupos: 24–32 dp.
- Controles: 48 dp de altura o área táctil mínima.
- Radios: 10 dp controles, 16 dp paneles, 22 dp superficie protagonista, pill solo para estados compactos.
- Bordes: 1 dp.
- Evitar tarjetas idénticas y radios exagerados en todos los elementos.

## 6. Arquitectura de información

Modo de producto: **Operate**. La persona entra para consultar o ejecutar una tarea.

Destinos actuales:
1. **Dispositivo** — conexión, batería, sesiones y seguimiento.
2. **Sonido** — ecualización local Android, si el efecto está disponible.
3. **Historial** — sesiones y tendencia de autonomía.
4. **Sistema** — permisos, diagnóstico, apariencia y privacidad.

Usar NavigationBar Material 3 en ancho compacto y NavigationRail/Drawer cuando se soporte ancho expandido. No crear navegación custom que imite iOS. Back de Android y predictive Back deben funcionar.

## 7. Reglas por pantalla

### Dispositivo
Responder en menos de tres segundos: ¿están conectados?, ¿qué lectura existe?, ¿qué puedo hacer?
- Cabecera compacta con nombre AUT212 y estado.
- Representación visual basada en producto real o ilustración declarada como ilustrativa.
- Lectura HFP principal, hora de actualización y precisión real.
- Sesiones con modo elegido explícitamente.
- Autonomía solo si hay muestras suficientes.
- Seguimiento en segundo plano claramente diferenciado de conexión Bluetooth.
- El estuche permanece «En estudio» hasta que haya telemetría verificada.

No inventar porcentaje izquierdo/derecho: el mensaje HFP no etiqueta el lado.

### Sonido
Mostrar solo controles que actúen realmente. Etiquetar claramente el ecualizador como **local de Android**; no sugerir que modifica el DSP interno del AUT212. Mostrar incompatibilidad o indisponibilidad de forma explícita.

### Historial
- Sesiones en orden cronológico.
- Comparar solo sesiones completas, del mismo modo y con calidad suficiente.
- Diferenciar duración registrada y autonomía normalizada.
- Mostrar huecos e interrupciones; no unir datos discontinuos.
- Usar «Tendencia de autonomía», nunca «Salud de batería» o SOH sin medición real.

### Sistema
Permisos, seguimiento, diagnóstico, versión, privacidad y datos locales. Pedir permisos en contexto, no todos al iniciar.

## 8. Componentes

- **Device Status:** nombre, estado textual, señal y acción contextual.
- **Battery Readout:** porcentaje, unidad, etiqueta de origen, indicador discreto y timestamp.
- **Estimate Panel:** tiempo, confianza, ventana observada y explicación.
- **Session Row:** modo, fecha, duración, cambio de batería e integridad.
- **Primary Action:** una acción principal por contexto, estado loading/disabled y feedback.
- **Status:** siempre texto + señal visual; nunca color aislado.
- **Empty/Error:** explicar qué ocurre y cómo recuperarse.

No usar emoji como iconografía. Usar Material Symbols/íconos Android coherentes para acciones estándar. El símbolo de marca y Signal Rail deben ser originales.

## 9. Motion

Movimiento funcional, breve y cancelable:
- Feedback: 100–140 ms.
- Cambio de estado: 180–240 ms.
- Cambio de destino: 220–280 ms.
- Respetar Remove animations/Animator duration scale.
- Sin pulso infinito, partículas, parallax constante, rebotes ni ondas decorativas.
- Una lectura nueva puede cambiar suavemente, sin contar desde cero.

### Hero de producto animado

La pantalla Dispositivo muestra los dos AUT212 negros como fotografías separadas, sin estuche. La entrada es una única secuencia breve de desplazamiento, rotación y asentamiento; debe finalizar en reposo, respetar Reduce Motion y no bloquear las acciones de la pantalla. La implementación y los límites de la fotografía están documentados en `docs/ANIMATED-AUT212-HERO.md`.

## 10. Android nativo y accesibilidad

Material 3 gobierna estructura, navegación, controles y comportamiento. La identidad se expresa mediante roles de tema, tipografía, formas y motion. Apple Design Skill se utiliza para elevar el criterio de revisión y craft; no se copian convenciones iOS.

- Kotlin + Jetpack Compose.
- NavigationBar/NavigationRail Material 3.
- 48×48 dp mínimo para objetivos táctiles y al menos 8 dp entre controles.
- Insets de status/navigation/IME y Back nativo.
- sp, escalado de fuente y layouts adaptables.
- TalkBack, semántica, orden de foco y descripciones.
- Contraste AA y estado no dependiente del color.
- Tema claro/oscuro de primera clase.
- Reducir movimiento cuando el sistema lo solicita.

## 11. Rendimiento

No sacrificar rendimiento por apariencia:
- Evitar blur, transparencias extensas y sombras pesadas.
- Evitar recomposiciones innecesarias.
- No hacer polling ni scans Bluetooth agresivos.
- No cargar imágenes pesadas para estados simples.
- Mantener servicios activos solo por solicitud explícita.
- Verificar en teléfono real; Preview no demuestra rendimiento.

## 12. Uso de las dos skills

### Apple Design Skill
Repositorio: https://github.com/dickwu/apple-design-skill  
Skill instalada localmente en .opencode/skills/apple-design/.

Usar sus principios de propósito, agencia, responsabilidad, familiaridad, flexibilidad, simplicidad, craft y delight. Para Android, aplicar fundamentos de accesibilidad, tipografía, color y layout; no importar patrones visuales de iOS. Leer references/cross-platform.md y referencias relevantes antes de auditar. Las recomendaciones de plataforma se contrastan con Material 3.

### Impeccable
Repositorio: https://github.com/pbakaus/impeccable  
Skill y comando instalados en .opencode/skills/impeccable/ y .opencode/commands/impeccable.md.

Usar /impeccable init, shape, critique, audit, typeset, layout, distill, polish, harden y optimize según el trabajo. Para app nativa Android, seguir reference/android.md y reference/audit.native.md; el detector HTML/CSS y el modo browser-live no sustituyen la auditoría de Compose. Mantener PRODUCT.md y este documento como contexto compartido.

## 13. Criterios de aceptación

- [ ] Identidad reconocible sin mostrar el nombre.
- [ ] Wordmark y símbolo vectorial originales.
- [ ] Icono adaptativo Android coherente.
- [ ] Tema oscuro y claro completos.
- [ ] Roles Material 3 centralizados; no colores arbitrarios por pantalla.
- [ ] NavigationBar/NavigationRail nativas.
- [ ] Todas las pantallas y estados vacíos/error/permiso revisados.
- [ ] Sin funciones, datos ni precisión inventados.
- [ ] Contraste AA, TalkBack, fuente ampliada y targets 48 dp verificados.
- [ ] Reduce Motion respetado.
- [ ] Capturas de emulador/dispositivo real.
- [ ] Audit y critique de Impeccable documentados.
- [ ] Revisión de Apple Design Skill documentada, traducida a Android.
- [ ] Build y pruebas ejecutados después de los cambios.

**Criterio final:** la app debe sentirse como un instrumento de audio premium propio. Cada porcentaje tiene origen, cada estimación tiene incertidumbre explícita y cada control hace exactamente lo que promete.
