# 1Hora Mind Audio — evidencia, espectros y límites

## Alcance del producto

Mind Audio es una sección de 1Hora Connect para acompañar concentración, descanso, relajación y meditación. El motor genera señales de ruido coloreado en tiempo real en el teléfono mediante PCM y Android `AudioTrack`. No reproduce ni copia el catálogo propietario de Brain.fm.

La aplicación permite elegir cualquiera de los siete perfiles de ruido desde cualquier modo: blanco, rosa, marrón/rojo, azul, violeta, gris y verde. El color modifica la distribución espectral del sonido; no constituye un diagnóstico, tratamiento o protocolo clínico.

## Auditoría de Brain.fm

La página pública de Brain.fm presenta actividades de Focus (Deep Work, Creativity, Learning, Light Work y Motivation), Relax (Unwind, Destress, Recharge y Chill), Sleep (Guided Sleep, Deep Sleep, Sleep and Wake, Wind Down y Power Nap) y Meditate (Guided y Unguided). Sus fichas móviles describen personalización, nivel de estimulación, modos para TDAH, reproducción de música y sesiones/temporizadores.

El enlace individual `/player/yourFirstSession_...` no pudo abrirse desde la consulta; el análisis se basa en las páginas públicas de producto y ciencia, no en una inspección autenticada de esa sesión concreta.

## Evidencia sobre TDAH y atención

### Ruido blanco y rosa

Nigg et al. (2024), *Systematic Review and Meta-Analysis: Do White Noise and Pink Noise Help With Attention in Attention-Deficit/Hyperactivity Disorder?*, Journal of the American Academy of Child & Adolescent Psychiatry 63(8), 778–788. DOI: 10.1016/j.jaac.2023.12.014.

- La síntesis incluyó 13 estudios y 335 niños, adolescentes y jóvenes universitarios con TDAH o síntomas elevados.
- La combinación de ruido blanco y rosa mostró un efecto pequeño en tareas de laboratorio de atención/rendimiento cognitivo: Hedges g = 0.249.
- En grupos sin TDAH o con pocos problemas atencionales, el efecto combinado fue negativo.
- La literatura evaluada se concentra en muestras jóvenes y exposiciones breves; no permite generalizar sin reservas a todos los adultos.
- El análisis no identificó ensayos de ruido marrón para TDAH. El artículo menciona una sola investigación de ruido rosa dentro de la base de estudios de atención.
- La intensidad mínima eficaz y los niveles seguros para uso continuado siguen sin estar establecidos.

**Conclusión de producto:** blanco y rosa son opciones razonables para pruebas personales de atención porque cuentan con cierta evidencia experimental, de efecto pequeño. No se promete que funcionen en una persona concreta. Marrón, azul, violeta, gris y verde se ofrecen por preferencia acústica, sin atribuirles eficacia clínica.\n\n### Música modulada no equivale a ruido modulado\n\nWoods et al. (2024), *Rapid modulation in music supports attention in listeners with attentional difficulties*, Communications Biology, DOI: 10.1038/s42003-024-07026-3, estudió música de fondo con diferentes modulaciones de amplitud (incluidas condiciones de 8, 16 y 32 Hz). Los estímulos eran música, no ruido blanco/rosa/marrón aislado. Aunque la condición con modulación rápida y la condición de 16 Hz aportan una hipótesis interesante, el resultado no valida aplicar 16 Hz a un generador de ruido de esta app. Por rigor, 1Hora Mind Audio **no aplica modulación de 16 Hz al ruido** ni lo presenta como neuroestimulación.

## Evidencia sobre sueño y ruido continuo

### Ruido rosa

La revisión *External Auditory Stimulation as a Non-Pharmacological Sleep Aid* (Sensors, 2022) describe algunos estudios pequeños de ruido rosa y latencia de sueño, por ejemplo una muestra de cuatro estudiantes jóvenes, y otros experimentos pequeños en adultos sanos. No son ensayos clínicos que demuestren reducción de la latencia de sueño en adultos con TDAH.

### Ruido blanco

*Noise as a sleep aid: A systematic review* (2021; PubMed PMID 33007706) evaluó 38 artículos y encontró resultados heterogéneos: el ruido continuo podía mejorar o interrumpir el sueño. La certeza global de la evidencia para mejorar el sueño fue muy baja.

### Ruido continuo en general

Capezuti et al. (2022), *Systematic review: auditory stimulation and sleep*, Journal of Clinical Sleep Medicine 18(6), 1697–1709, examinó 34 estudios y 1.103 participantes. Aunque algunos estudios mostraron resultados positivos, la revisión concluyó que no había evidencia sólida para recomendar de forma general la estimulación auditiva continua como ayuda para dormir. También recomienda considerar sensibilidad individual al ruido y condiciones coexistentes.

### Música para el insomnio

Jespersen et al. (2022), Cochrane Review CD010459, incluyó 13 estudios y 1.007 adultos: halló mejora probable en la calidad subjetiva del sueño con música, pero evidencia insuficiente para establecer efectos concluyentes en gravedad del insomnio, despertares o medidas objetivas.

**Conclusión de producto:** no se etiqueta rosa como clínicamente superior para el sueño de personas con TDAH. Marrón se describe como una opción grave que algunas personas prefieren; su uso como ayuda para dormir es principalmente anecdótico. Blanco para dormir no se presenta como contraindicado, pero tampoco como demostrado. Todos los colores se pueden probar a volumen bajo y detener si molestan.

## Definiciones espectrales de los siete colores

Los colores describen la densidad espectral de potencia (PSD), no una frecuencia cerebral.

| Color | Perfil de PSD | Implementación de esta app | Estado |
|---|---|---|---|
| Blanco | Plana; 0 dB/octava; igual potencia por Hz | Secuencia pseudoaleatoria uniforme | Clásico |
| Rosa | Aproximadamente −3 dB/octava; potencia ∝ 1/f | Filtro IIR de suma de polos estilo Paul Kellet | Clásico |
| Marrón / rojo | Aproximadamente −6 dB/octava; potencia ∝ 1/f² en la región de interés | Integrador con fuga para evitar deriva ilimitada | Clásico |
| Azul | Aproximadamente +3 dB/octava | Diferenciador fraccional FIR de orden 0.5 | Aproximación de banda limitada |
| Violeta | Aproximadamente +6 dB/octava | Diferencia de primera orden de ruido blanco | Clásico, limitado por Nyquist |
| Gris | No hay una curva universal para todas las condiciones | Rosa más shelves graves/agudos suaves como aproximación perceptual | **Aproximación**, no calibración IEC/ISO |
| Verde | Uso informal: énfasis de frecuencias medias; no tiene definición única | Filtro pasa-banda centrado en 500 Hz, Q=0.9 | **Perfil de producto**, no estándar universal |

IEEE describe los perfiles PSD blanco, rosa, marrón, azul y violeta y sus pendientes por octava. La AES Pro Audio Reference describe el ruido gris como ruido rosa sometido a una curva de sonoridad inversa A-weighted. Las definiciones de ruido verde varían y no existe una ley espectral universal. En esta app, gris y verde se etiquetan como aproximaciones explícitas.

ISO 226:2023 especifica contornos normales de igual sonoridad para tonos puros bajo condiciones de escucha definidas. No certifica automáticamente un generador de ruido gris ni compensa las diferencias auditivas individuales. El perfil gris de esta primera versión no afirma cumplir ISO 226 o IEC 61672.

## Detalles DSP

- Frecuencia de muestreo: 48 kHz.
- Formato de reproducción: PCM 16-bit estéreo; el mismo canal de ruido se envía a L/R para una imagen centrada.
- Blanco: PRNG xorshift32 con semilla por sesión.
- Rosa: filtro IIR de suma de polos, con estado independiente por sesión.
- Marrón: integrador con fuga, para evitar una caminata browniana ilimitada.
- Azul: diferenciador fraccional FIR de orden 0.5, que aproxima una PSD proporcional a f en la banda útil. Violeta: diferenciador discreto de primer orden, cuya PSD aumenta aproximadamente como f². Ambos quedan limitados por la frecuencia de Nyquist.
- Gris: ruido rosa con compensación shelf moderada de graves y agudos; deliberadamente no se etiqueta como un inverso exacto de A-weighting.
- Verde: biquad pasa-banda a 500 Hz, Q=0.9.
- Se limita el pico digital de la señal y el control de volumen Android. La app no mide dB SPL: el nivel acústico real depende del teléfono, DAC, firmware, auricular, sellado, volumen Android y ajuste físico.

## Diseño de la experiencia

- Cualquier color puede seleccionarse en concentración, modo de atención/TDAH, dormir, relajarse o meditar.\n- La preferencia de color se guarda por separado para cada modo (Concentración, Atención, Dormir, Relajarse y Meditar).\n- Las sesiones de dormir reducen el nivel digital durante los últimos 60 segundos del temporizador para terminar suavemente; no se afirma que esto mejore el sueño.
- La elección se guarda localmente.
- Cambiar el color detiene la sesión activa para que la nueva señal empiece desde un generador limpio y sin fundir perfiles accidentalmente.
- El temporizador ofrece 15, 25, 50, 90 minutos o reproducción continua.
- El servicio foreground `mediaPlayback` mantiene la reproducción con controles de notificación.
- No se aplica modulación de amplitud de 16 Hz al ruido. La investigación de Woods et al. examinó música modulada y no permite trasladar ese resultado a ruido coloreado aislado.
- Las sesiones se generan localmente sin red, micrófono ni telemetría.

## Seguridad auditiva y limitaciones

- El control de volumen no es un medidor SPL ni una garantía de exposición segura.
- Empieza con el volumen Android bajo y aumenta solo si es necesario.
- Los ruidos azul y violeta concentran más energía en agudos y pueden resultar molestos; la interfaz recomienda comenzar muy bajo.
- No uses sonidos continuos a volumen alto ni si causan dolor, zumbidos, presión o incomodidad.
- La aplicación no diagnostica TDAH, no trata insomnio ni ansiedad y no sustituye evaluación o tratamiento clínico.
- Las pruebas JVM calculan espectros por FFT (Welch-style) y comprueban las pendientes por octava para ruido blanco, rosa, marrón, azul y violeta, además de la concentración de la banda verde. Esto valida el generador matemático en software, no la respuesta acústica final de los auriculares. Aún deben medirse la sonoridad percibida, la salida real de los AUT212, consumo, reproducción en pantalla apagada, Doze y diferentes dispositivos.

## Fuentes

- Brain.fm producto: https://www.brain.fm/
- Brain.fm ciencia: https://www.brain.fm/science
- Brain.fm TDAH: https://go.brain.fm/adhd
- Nigg et al. (2024), revisión y metaanálisis de ruido blanco/rosa y TDAH: https://pmc.ncbi.nlm.nih.gov/articles/PMC11283987/
- Nigg et al. (2024), PubMed: https://pubmed.ncbi.nlm.nih.gov/38428577/
- Capezuti et al. (2022), revisión de estimulación auditiva y sueño: https://pmc.ncbi.nlm.nih.gov/articles/PMC9163611/
- *Noise as a sleep aid: A systematic review* (2021): https://pubmed.ncbi.nlm.nih.gov/33007706/
- *External Auditory Stimulation as a Non-Pharmacological Sleep Aid* (2022): https://www.mdpi.com/1424-8220/22/3/1264
- Jespersen et al. (2022), Cochrane: https://www.cochrane.org/evidence/CD010459_music-insomnia-adults
- IEEE, Colored noise: https://technav.ieee.org/topic/colored-noise/
- AES, Pro Audio Reference: https://aes.org/resources/par/
- ISO 226:2023: https://www.iso.org/standard/83117.html
- WHO, escucha segura: https://www.who.int/news-room/questions-and-answers/item/deafness-and-hearing-loss-safe-listening
