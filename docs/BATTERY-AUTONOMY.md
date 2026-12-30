# Autonomía, duración y tendencia de batería

## Objetivo

1Hora Connect debe ayudar a entender cuánto dura la batería de los AUT212 en condiciones reales y detectar cambios de autonomía a lo largo del tiempo. La función se divide en tres conceptos que no deben confundirse:

1. **Autonomía restante estimada:** proyección basada en la tasa de descarga observada en una sesión.
2. **Duración real de uso:** tiempo medido entre el inicio y el final de una sesión comparable.
3. **Tendencia de conservación de autonomía:** comparación de sesiones completas a lo largo de semanas o meses. Es un indicador de comportamiento, no una medición electroquímica de SOH.

## Evidencia AUT212 disponible

Las capturas HCI del Galaxy S24 FE han demostrado el mensaje HFP `AT+IPHONEACCEV=1,1,N` enviado por el auricular al teléfono:

- `N=9` → 100 %, observado en las primeras capturas.
- `N=8` → 90 %, observado en la prueba del auricular derecho; el usuario confirmó que Samsung Settings mostraba 90 %.

Android/AOSP transforma el indicador discreto 0..9 en porcentajes 10..100. La escala tiene pasos de aproximadamente diez puntos, por lo que las estimaciones no deben aparentar una precisión superior a la fuente.

El usuario confirmó que, al conectar un solo auricular, el porcentaje de Ajustes Bluetooth corresponde al auricular conectado. El mensaje HFP no contiene un campo que identifique izquierda/derecha. Cuando ambos están conectados, la semántica exacta del único indicador reportado aún no está caracterizada por separado.

## Implementación actual

### Persistencia local

`BatteryAutonomyTracker` guarda muestras de porcentaje y timestamp en SharedPreferences privadas de la aplicación:

- No guarda dirección MAC ni identificadores Bluetooth.
- Mantiene como máximo 500 muestras y 30 días.
- Descarta porcentajes fuera de 0..100 y timestamps no crecientes.
- Evita duplicar lecturas idénticas.
- Los datos permanecen en el teléfono; no se sincronizan ni se envían a ningún servidor.

### Estimación

`BatteryAutonomyCalculator.estimate`:

1. Considera muestras de las últimas 12 horas.
2. Ordena por timestamp y elimina duplicados.
3. Exige al menos dos lecturas separadas por 15 minutos.
4. Calcula la caída neta de porcentaje por hora entre la primera y última muestra.
5. Si no hay caída medible, devuelve `INSUFFICIENT` y no muestra un tiempo inventado.
6. Proyecta minutos restantes como porcentaje actual / tasa de descarga.

Confianza:
- Insuficiente: datos no válidos, insuficientes o sin descarga medible.
- Baja: dos o más lecturas con caída medible.
- Moderada: al menos cuatro lecturas y una hora observada.
- Buena: al menos seis lecturas y dos horas observadas.

La versión inicial utiliza una tasa lineal simple. No compensa todavía volumen, códec, llamadas, temperatura, envejecimiento, uso mono/estéreo ni cambios bruscos de carga. Debe interpretarse como estimación aproximada, no como promesa de duración.

### Interfaz

La pantalla Dispositivo incluye una tarjeta «Autonomía inteligente». Hasta disponer de suficientes lecturas, informa que está aprendiendo y muestra cuántas muestras locales se han guardado. Cuando puede calcular una tasa válida, muestra tiempo restante, consumo por hora, número de muestras y nivel de confianza.

## Seguimiento en segundo plano

Se añadió `BatteryTrackingService`, un foreground service Android de tipo `connectedDevice`, activable por el usuario desde la tarjeta «Registrar batería en segundo plano».

- Android mantiene una notificación persistente mientras el seguimiento está activo.
- El servicio mantiene abierto el monitor HFP y persiste lecturas válidas mediante `BatteryAutonomyTracker`.
- El usuario puede detenerlo desde la misma tarjeta.
- El servicio usa `START_STICKY` para permitir que Android lo recree tras una terminación de proceso; esto no garantiza ejecución ininterrumpida y el usuario puede detenerlo desde el sistema.
- La aplicación no solicita ubicación ni escanea BLE.
- El seguimiento puede aumentar el consumo energético del teléfono.
- La entrega del broadcast HFP a este servicio sigue pendiente de prueba real en One UI. El servicio no demuestra por sí mismo que el fabricante permita la entrega en segundo plano.
- Android puede restringir o detener servicios por ahorro de batería, políticas del fabricante o intervención del usuario. Los huecos de observación no deben interpolarse como si fueran datos reales.

La pantalla todavía mantiene su monitor de primer plano para presentar el estado en vivo; el servicio de seguimiento persistente es opt-in y escribe las lecturas observadas en el mismo almacén local.

## Duración real e historial de sesiones: siguiente etapa

Para medir duración completa de forma fiable se necesita detectar inicio y fin de sesión y registrar, como mínimo:
- instante de inicio y final;
- porcentaje inicial y final, si se recibió;
- modo de uso declarado: izquierdo solo, derecho solo o ambos;
- si la sesión estuvo monitorizada continuamente;
- interrupciones, llamadas y periodos de carga.

La aplicación actual todavía no captura ciclos completos de descarga ni mide tiempo de reproducción de forma continua. No debe mostrar un histórico de autonomía real hasta implementar y validar ese ciclo.

## Identificación individual y modo ambos

- **Auricular izquierdo o derecho por separado:** el usuario puede realizar sesiones mono, pero el protocolo no etiqueta el lado. Una futura opción de perfil manual puede registrar qué auricular se está probando; no debe deducirse por MAC o nombre porque las capturas muestran la misma identidad Bluetooth lógica.
- **Ambos auriculares:** se puede medir la duración de una sesión estéreo como escenario de uso, pero no se deben inventar porcentajes individuales si HFP solo entrega un indicador.
- **Estuche:** no se ha encontrado telemetría verificable del estuche. No calcular autonomía, salud ni duración del estuche hasta obtener una lectura real.

## Salud / desgaste

No existe una lectura directa de capacidad en mAh, resistencia interna, temperatura de celda ni ciclos de carga expuesta en el protocolo observado. Por tanto, la aplicación no puede medir el SOH químico real.

Una futura métrica válida será «autonomía conservada» o «tendencia de duración», comparando varias sesiones completas realizadas en condiciones similares con una línea base personal. Debe:
- exigir al menos tres sesiones completas válidas para una primera tendencia;
- preferir ocho o más sesiones antes de mostrar confianza moderada;
- comparar sesiones de modo de uso equivalente (mono izquierdo, mono derecho o ambos);
- excluir sesiones interrumpidas, con datos incompletos o uso muy distinto;
- explicar que volumen, códec, llamadas, temperatura y hábitos influyen;
- evitar afirmar «salud 82 %» como SOH de batería.

## Pruebas

Pruebas unitarias cubren:
- ejemplo 90 % → 70 % en una hora = 20 puntos/h y 3 h 30 min estimadas al 70 %;
- una sola lectura;
- ausencia de caída;
- ventana demasiado corta;
- tendencia con varias sesiones;
- rechazo de tendencia con menos de tres sesiones.

## Próximos hitos

1. Validar que One UI entrega el broadcast HFP a una app de terceros.
2. Medir el comportamiento real de actualizaciones HFP y su granularidad.
3. Añadir segmentación de sesiones y perfiles de uso mono/estéreo con selección explícita.
4. Evaluar monitorización en segundo plano mediante foreground service y su coste.
5. Recopilar suficientes ciclos comparables antes de mostrar tendencia de desgaste.
6. Investigar por separado el estuche; mantenerlo como no disponible mientras no haya telemetría.
