# 1Hora Mind Audio — evidencia, producto y límites

## Alcance

Mind Audio es una sección integrada en 1Hora Connect para acompañar tareas de concentración, descanso, relajación y meditación. La primera implementación genera paisajes sonoros originales mediante síntesis PCM local en Android; no reproduce ni copia el catálogo propietario de Brain.fm.

## Auditoría de Brain.fm

La página pública de Brain.fm presenta cuatro grandes estados mentales: Focus, Relax, Sleep y Meditate. Focus se subdivide en Deep Work, Creativity, Learning, Light Work y Motivation; Relax en Recharge, Destress, Chill y Unwind; Sleep en Wind Down, Sleep and Wake, Deep Sleep, Power Nap y Guided Sleep; Meditate en Guided y Unguided. También promociona streams largos sin letras, personalización del nivel de estimulación, temporizador de cuenta atrás, cronómetro e intervalos tipo Pomodoro, y una experiencia de reproducción sencilla. Su página científica enlaza publicaciones revisadas por pares y describe experimentos EEG/fMRI y controles placebo.

El enlace individual `/player/yourFirstSession_...` no pudo abrirse desde la herramienta de consulta; el análisis se basa en las páginas públicas completas de producto, ciencia, Google Play y App Store, no en una inspección autenticada de esa sesión concreta.

## Evidencia científica utilizada

1. Woods et al. (2024), *Rapid modulation in music supports attention in listeners with attentional difficulties*, Communications Biology 7, 1376. DOI: 10.1038/s42003-024-07026-3. Estudia modulaciones de amplitud añadidas a música y su relación con atención sostenida, EEG, fMRI y síntomas de TDAH. Los resultados sugieren que las modulaciones beta ayudaron más a participantes con más síntomas de TDAH en tareas estudiadas; no demuestran tratamiento del TDAH ni validan automáticamente este generador.
2. Mendes et al. (2021), *Does Music Listening Affect Attention? A Literature Review*, Developmental Neuropsychology 46(3), 192–212. DOI: 10.1080/87565641.2021.1905816. La revisión encuentra resultados potencialmente positivos, pero destaca heterogeneidad metodológica y la necesidad de más investigación antes de inferir uso clínico.
3. Jespersen et al. (2022), Cochrane Review CD010459, *Listening to music for insomnia in adults*. Incluyó 13 estudios y 1.007 participantes. Evidencia de certeza moderada para mejora de calidad subjetiva del sueño; evidencia insuficiente para afirmar reducción clara de gravedad de insomnio o despertares.
4. NCCIH, *Sleep Disorders and Complementary Health Approaches*. Resume la evidencia y advierte que el volumen elevado puede contribuir a pérdida auditiva inducida por ruido.
5. WHO, *Deafness and hearing loss: Safe listening* (6 marzo 2026). La exposición elevada y prolongada al sonido puede causar daño auditivo.

## Decisiones de producto

- Concentración: fondos instrumentales sin voz, armónicos estables y pocas transiciones.
- Modo de estimulación para atención: modulación de amplitud opcional alrededor de 16 Hz como experimento inspirado por la literatura, con intensidad limitada. No se etiqueta como «neuroestimulación», no se afirma sincronización EEG y no se asume que 16 Hz sea óptimo para todos.
- Dormir: ruido marrón filtrado y drones armónicos lentos; temporizador. No se usan tonos delta ni se afirma que el audio induzca ondas delta.
- Relajación: textura rosa filtrada y envolvente lenta.
- Meditación: pad armónico simple y discreto, sin voz en esta primera entrega.
- Volumen: límite de software conservador y aviso de escucha segura.
- Audio local, sin permiso de Internet, micrófono ni telemetría.

## Límites de esta entrega

- Los paisajes sonoros son síntesis algorítmica original, no grabaciones de naturaleza ni composiciones humanas grabadas.
- No hay validación clínica ni ensayo controlado del audio generado por esta app.
- La reproducción puede continuar al navegar dentro de la app, pero la reproducción prolongada con pantalla apagada/proceso en segundo plano necesita un servicio foreground de tipo `mediaPlayback` y su notificación persistente; no se debe prometer todavía como comportamiento garantizado.
- La duración, mezcla, respuesta individual y compatibilidad de audio deben probarse en el Samsung Galaxy S24 FE y otros Android.
- La interfaz inicial requiere una ronda adicional de revisión visual y pruebas de usabilidad.

## Fuentes

- Brain.fm producto: https://www.brain.fm/
- Brain.fm ciencia: https://www.brain.fm/science
- Brain.fm TDAH: https://go.brain.fm/adhd
- Woods et al. (2024): https://www.nature.com/articles/s42003-024-07026-3
- Mendes et al. (2021): https://pubmed.ncbi.nlm.nih.gov/33813988/
- Cochrane (2022): https://www.cochrane.org/evidence/CD010459_music-insomnia-adults
- NCCIH: https://www.nccih.nih.gov/health/sleep-disorders-and-complementary-health-approaches
- WHO safe listening: https://www.who.int/news-room/questions-and-answers/item/deafness-and-hearing-loss-safe-listening
