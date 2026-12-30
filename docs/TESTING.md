# Plan de pruebas y criterios de aceptación

## 1. Pruebas unitarias

Archivo actual:
`app/src/test/java/com/onehora/connect/battery/IphoneAccevBatteryParserTest.kt`

Cobertura prevista/implementada:
- Payload AUT212 observado `[1,1,9]`.
- Valores comprobados en AUT212: 8 → 90 % y 9 → 100 %.
- Límites 0, 4, 8 y 9.
- Array de cadenas.
- Payload separado por comas.
- Tipo de indicador desconocido.
- Payload vacío, incompleto o fuera de rango.

Compilar el APK debug y ejecutar todas las pruebas unitarias desde la raíz del repositorio:

\`\`\`powershell
.\scripts\build-debug.ps1
\`\`\`

Si Gradle 8.9 ya está instalado, las tareas también se pueden ejecutar por separado:

\`\`\`powershell
gradle testDebugUnitTest
gradle assembleDebug
\`\`\`

## 2. Compilación

Requisitos:
- JDK 17.
- Android SDK Platform 35.
- Gradle 8.9 / AGP 8.7.3.

El APK se genera en:
\`app/build/outputs/apk/debug/app-debug.apk\`

## 3. Validación en Samsung Galaxy S24 FE

| Caso | Procedimiento | Resultado esperado |
|---|---|---|
| Permiso inicial | Instalar y abrir app | Solicita `BLUETOOTH_CONNECT` |
| Permiso denegado | Rechazar permiso | Explica por qué no puede leer Bluetooth |
| Sin auriculares | Abrir app sin AUT212 conectado | Estado desconectado, sin porcentaje |
| Conexión previa | Conectar los AUT212 antes de abrir app | Perfil HFP detectado |
| Evento batería | Abrir app y reconectar auriculares | Se recibe broadcast y aparece porcentaje |
| Izquierdo solo | Guardar derecho en estuche y conectar izquierdo | Lectura del auricular activo, contrastada con Ajustes Samsung |
| Derecho solo | Guardar izquierdo en estuche y conectar derecho | Lectura del auricular activo, contrastada con Ajustes Samsung |
| Desconexión | Apagar/guardar auriculares | Limpia porcentaje anterior |
| Evento de otro dispositivo | Conectar auricular que no sea AUT212 | No actualiza el estado AUT212 |
| App en segundo plano | Salir de la actividad | Monitor detiene receptores en esta fase |
| Diagnóstico | Usar copiar diagnóstico | Texto copiado sin direcciones MAC |

### Prueba de batería derecha al 90 % (ejecutada)

- El derecho fue el único auricular fuera del estuche.
- Ajustes Bluetooth de Samsung mostró 90 %.
- HCI registró `AT+IPHONEACCEV=1,1,8`.
- BTSnoop flags=1 indica controlador → host.
- Resultado esperado del parser: raw 8 → 90 %.

Esta prueba valida el segundo punto real de la escala con el hardware. No valida aún que una aplicación Android de terceros reciba el broadcast HFP en One UI.

### Validación crítica del broadcast

Las capturas HCI prueban que el auricular emite el mensaje. No prueban que una app de terceros reciba el broadcast Android. La aceptación requiere instalar el APK en el Samsung, abrir la app y reconectar el auricular mientras el receptor está registrado.

Si no llega:
1. Verificar acción, categoría Apple Company ID 76 y extras en la versión del stack.
2. Revisar permisos del receiver y restricciones del fabricante.
3. Capturar logcat de la app y del servicio Bluetooth.
4. No recurrir inmediatamente a APIs ocultas ni a leer HCI como solución de producción.
5. Registrar el resultado exacto para decidir una alternativa soportada.

## 4. Pruebas de autonomía y tendencia

Archivo: `app/src/test/java/com/onehora/connect/battery/BatteryAutonomyCalculatorTest.kt`.

- 90 % → 70 % en una hora produce una tasa de 20 puntos/h y 210 minutos restantes.
- No calcula con una sola lectura, sin caída o una ventana inferior a 15 minutos.
- La tendencia de autonomía conservada requiere al menos tres sesiones completas; no equivale a SOH químico.
- En el teléfono, permitir que se registren varios cambios reales de batería. Verificar que la tarjeta permanece en «Aprendiendo» hasta que haya una caída medible.
- Activar «Registrar batería en segundo plano» y comprobar la notificación persistente de Android.
- Cambiar a otra aplicación durante al menos 30 minutos con los AUT212 conectados y en uso; volver y comprobar si se guardaron lecturas HFP.
- Detener el seguimiento desde la tarjeta y verificar que desaparece la notificación.
- Repetir con Bluetooth apagado y auriculares desconectados: no debe inventar porcentajes ni autonomía.
- Probar el comportamiento con el ahorro de batería de One UI activado y documentar pausas/restricciones.
- El foreground service no garantiza que One UI entregue el broadcast HFP en segundo plano; la aceptación requiere prueba real en el Galaxy S24 FE.

## 5. Validación de UI

- Samsung Galaxy S24 FE en resolución/tamaño real.
- Orientación vertical.
- Ajuste de tamaño de fuente del sistema.
- Tema oscuro y contraste.
- Barras de estado/navegación y recortes de pantalla.
- Scroll en pantallas de poca altura.
- Objetivos táctiles y TalkBack.
- Estados de permiso, conexión, batería no disponible y evento recibido.
- Animaciones fluidas y consumo razonable.

## 5. Pruebas de funciones futuras

### Ecualizador
- Precisar si procesa audio propio o de otras aplicaciones.
- Medir latencia y compatibilidad de AudioEffect.
- No anunciar EQ del DSP del AUT212 sin protocolo de escritura demostrado.

### Modo gaming
- Medir latencia con una metodología repetible.
- Identificar un comando de firmware real antes de mostrar un toggle funcional.

### Firmware OTA
- Solo con firmware auténtico, formato verificado, transporte autenticado, validación de integridad, alimentación suficiente y procedimiento de recuperación probado.
