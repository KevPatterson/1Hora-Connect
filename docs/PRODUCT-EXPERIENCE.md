# Experiencia de producto y dirección visual

## Referencia de producto

Sony Sound Connect es la referencia funcional y de calidad mínima. Su aplicación organiza el estado del dispositivo, la representación visual del producto, los niveles de batería, los controles de sonido, el ecualizador y otras funciones del modelo compatible. La propia Sony aclara que las opciones disponibles cambian según el modelo de auricular.

Referencias oficiales:
- https://www.sony.com/electronics/support/wireless-headphones-bluetooth-headphones/linkbuds-s/software/00269130
- https://www.sony-asia.com/electronics/support/audio-video/articles/00186711

La interfaz de 1Hora Connect debe igualar o superar la sensación de producto terminado, la claridad, la jerarquía y la calidad de interacción. No debe copiar el logotipo, renders, ilustraciones, textos, iconografía, código ni distribución exacta de Sony.

## Dirección visual

- App de audio de gama alta con identidad 1Hora propia.
- Tema oscuro por defecto (azul noche/grafito, superficies en capas, acentos azul eléctrico y cian, verde para positivo, ámbar para pendiente) y tema claro con contraste equivalente.
- Tipografía con jerarquía editorial: titulares grandes con tracking negativo, etiquetas de sección en versalitas espaciadas, métricas compactas.
- Radios amplios, espacios generosos, hairlines en lugar de bordes pesados y sombras discretas.
- Ilustración vectorial original de los auriculares marcada como «visualización ilustrativa» hasta disponer de un modelo exacto autorizado.
- Animaciones sutiles: fundido entre secciones, barrido del anillo de batería, pulso del indicador de conexión. Se desactivan si el usuario tiene las animaciones del sistema a cero (`LocalReduceMotion`).
- Mobile-first para pantallas Android pequeñas y grandes; sin rejillas repetitivas de tarjetas idénticas: se alternan hero, paneles destacados, métricas y listas.

## Navegación y contenido

### Dispositivo
- Hero ilustrativo con nombre `1HORA-AUT212` y estado de perfil HFP.
- Anillo de batería con porcentaje real, hora de actualización y etiqueta «LECTURA REAL» o «SIN LECTURA».
- Permiso `BLUETOOTH_CONNECT` solicitado con explicación si falta.
- Sesiones de autonomía: elección explícita de modo (Izquierdo / Derecho / Ambos), inicio y finalización con confirmación, duración en vivo, lecturas y aviso de interrupción.
- Autonomía restante estimada con confianza y número de lecturas, o estado «APRENDIENDO» honesto.
- Seguimiento continuo en segundo plano: estado real (ACTIVO / INICIANDO / PAUSADO), explicación del consumo, solicitud de permiso de notificaciones en Android 13+ y confirmación antes de detener.
- Estado del estuche como «EN ESTUDIO» (sin telemetría verificada).
- Gestos AVRCP observados (Play 0x44, Pausa 0x46, Siguiente 0x4B, Anterior 0x4C) como evidencia, no como personalización funcional.

### Sonido
- Ecualizador local de Android: interruptor, perfiles (Plano, Graves, Voz, Brillo, Manual), visualización de barras reactiva a los niveles reales y sliders por banda con las frecuencias reales que informa el dispositivo.
- Si el efecto no está disponible, estado honesto con motivo y botón «Reintentar», sin sliders falsos.
- Texto explícito de que es procesamiento local del teléfono, no del DSP de los AUT212, y de que puede no aplicarse en todas las rutas Bluetooth.
- Tarjetas informativas para ANC/ambiente, modo gaming y perfiles en el DSP marcadas como no disponibles o sin protocolo.

### Mente
- Cinco objetivos: Concentración, Atención · TDAH, Dormir, Relajarse y Meditar.
- Actividades agrupadas por objetivo y temporizadores de 15, 25, 50, 90 minutos o continuo.
- Selector de siete perfiles espectrales independiente de cada objetivo; la preferencia se guarda por modo.
- El modo de sueño reduce el nivel digital durante el último minuto de una sesión temporizada.
- La evidencia sobre ruido blanco/rosa para atención es modesta y se concentra en muestras jóvenes; no se anuncia eficacia clínica.
- La sección genera ruido coloreado localmente. Los ambientes grabados de lluvia, viento, olas o bosque aún no se empaquetan; su biblioteca CC0 está documentada por separado.
- No se aplica modulación de 16 Hz al ruido: el estudio de música modulada no valida esa extrapolación.

### Historial
- Selector de modo comparable (Izquierdo / Derecho / Ambos).
- Panel de tendencia: porcentaje de autonomía retenida frente a la línea base personal, línea base, reciente, sesiones válidas y confianza; estado de aprendizaje con progreso 0–3 cuando faltan sesiones.
- Explicación clara de que es autonomía y no SOH.
- Lista de sesiones (más recientes primero) con fecha, modo, integridad, duración, batería inicio → fin, autonomía estimada, confianza o interrupciones.
- Estado vacío con pasos concretos para registrar la primera sesión.

### Sistema
- Selector de tema Automático / Claro / Oscuro.
- Estado actual: conexión, perfil HFP, batería y hora, seguimiento, sesiones guardadas.
- Permiso de notificaciones en Android 13+ con acción para concederlo.
- Protocolos observados en capturas, incluido BLE/GATT y OTA como no identificados.
- Nota de privacidad: sin MAC, sin permiso de Internet, sin BLE, sin envío de datos; copias excluidas.
- Acción real para copiar un diagnóstico técnico sin direcciones MAC.

## Criterios de calidad

- No mostrar datos que el protocolo no proporciona.
- No usar el mismo estado visual para funciones activas y experimentales.
- No mostrar botones que no ejecutan acciones.
- Jerarquía: dispositivo y batería primero; configuración y diagnóstico después.
- La pantalla principal comunica el estado en pocos segundos.
- Mind Audio presenta el espectro activo y el estado real del reproductor, sin simular grabaciones de lluvia/naturaleza ni eficacia clínica.
- El porcentaje no aparece como lectura actual hasta recibir un evento HFP válido.
- Experiencia coherente al desconectar auriculares, denegar permisos, rotar, falta de notificaciones o ecualizador no disponible.
- Verificar en dispositivo: escalado de fuente, contraste en ambos temas, TalkBack, objetivos táctiles ≥ 44 dp y animaciones reducidas.

## Pendiente de revisión visual real

La UI se ha escrito y revisado estáticamente, pero no se han podido capturar pantallas en el Galaxy S24 FE en esta auditoría si no consta en [AUDIT-REPORT.md](AUDIT-REPORT.md). Antes de producción deben revisarse en pantalla real tamaños de fuente, contraste, áreas táctiles, navegación gestual, recortes y barras del sistema.
