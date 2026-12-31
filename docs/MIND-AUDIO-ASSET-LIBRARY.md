# 1Hora Mind Audio — biblioteca de grabaciones reales

## Estado

**No hay todavía grabaciones de campo integradas en el APK.** El reproductor actual genera los siete colores de ruido mediante DSP local; las metáforas «lluvia», «viento», «cascada» y «truenos» describen similitudes tímbricas y no son archivos grabados.

Esta lista identifica fuentes candidatas con licencias que permiten reutilización. No se debe presentar ninguna como disponible en la app hasta que el archivo haya sido descargado, inspeccionado, transformado, medido, empaquetado y verificado en Android.

## Fuentes candidatas verificadas por metadatos y licencia

| Ambiente propuesto | Archivo original | Duración / tamaño original | Licencia declarada | Uso previsto |
|---|---|---:|---|---|
| Lluvia con truenos lejanos | Light Rain Distant Thunder July 5th 2016.wav | 1:50 / 40.34 MB | CC0 1.0 | Dormir, marrón/rojo como capa ambiental opcional |
| Olas de lago | Waves.ogg | 4:47 / 16.6 MB | Dominio público, liberado por su autor | Relajación y descanso |
| Bosque, viento y aves | 20090610 0 ambience.ogg | 2:03 / 3.31 MB | Dominio público según PDSounds y Commons | Relajación, meditación |
| Lluvia | Rain (1).ogg | 0:45 / 572 KB | Dominio público según PDSounds y Commons | Lluvia breve para prueba y edición de loop |

Fuentes y licencias:
- Lluvia y truenos: https://commons.wikimedia.org/wiki/File:Light_Rain_Distant_Thunder_July_5th_2016.wav
- Olas: https://commons.wikimedia.org/wiki/File:Waves.ogg
- Bosque: https://commons.wikimedia.org/wiki/File:20090610_0_ambience.ogg
- Lluvia breve: https://commons.wikimedia.org/wiki/File:Rain_(1).ogg
- CC0 1.0: https://creativecommons.org/publicdomain/zero/1.0/
- PDSounds: https://www.pdsounds.org/

Los tamaños y descripciones proceden de las fichas públicas de Wikimedia Commons. No equivalen a un análisis de calidad acústica. Aunque CC0 y dominio público permiten adaptar y redistribuir, se conservará la procedencia y autoría en un manifiesto interno por trazabilidad.

## Pipeline obligatorio antes de empaquetar

1. Descargar el archivo original desde la ficha de origen.
2. Verificar que el archivo es audio real y que su hash coincide con el registro de ingestión.
3. Inspeccionar duración, canales, sample rate, bit depth, codec y clipping con ffprobe.
4. Escuchar el principio, centro y final del original; descartar ruido de manipulación, picos inesperados, voces o eventos no deseados para el modo.
5. Medir loudness integrado, true peak, RMS, crest factor, espectro y rango dinámico con FFmpeg y una herramienta de análisis espectral.
6. Elegir un segmento estable y diseñar un loop con crossfade; conservar los eventos naturales que sean deliberados (por ejemplo, truenos distantes) y no ocultar picos peligrosos.
7. Exportar Ogg Vorbis/Opus estéreo o mono a 48 kHz, comparando calidad perceptual y tamaño. No convertir todo a WAV sin comprimir dentro del APK.
8. Validar continuidad con FFT y análisis de transitorios en el punto de loop.
9. Escuchar el recurso final con auriculares normales y AUT212, a volumen bajo.
10. Incorporar autor, URL de origen, licencia, URL de licencia, modificaciones, hash y métricas en un manifiesto de atribución.

## Criterios de audio

- Ningún audio debe anunciar «mejora el TDAH», «induce sueño profundo» o una consecuencia clínica.
- Los ambientes reales serán una capa opcional separada del selector de ruido coloreado.
- Las grabaciones no deben sustituir la señal matemática del ruido rosa/marrón: una lluvia grabada no tiene PSD exactamente rosa, y una cascada no es automáticamente ruido marrón.
- Mantener el selector de colores y el selector de ambientes como controles independientes para poder escuchar ruido solo, ambiente solo o una mezcla.
- Normalizar el nivel digital de cada clip para coherencia de catálogo sin afirmar dB SPL. No usar una normalización que elimine la dinámica natural o aumente picos repentinos.
- Ofrecer controles independientes de nivel ambiente y ruido; limitar la suma para evitar clipping.
- Emplear loop con crossfade y fade-out suave al finalizar sesiones de sueño.
- Los sonidos agudos o transitorios deben tener advertencias o quedar fuera de los modos nocturnos.

## Integración Android propuesta

- Empaquetar los audios finales en app/src/main/res/raw/.
- Usar un reproductor local de recursos; no añadir permiso INTERNET ni streaming remoto.
- La reproducción ambiental debe compartir el ciclo de vida del servicio mediaPlayback.
- Debe coexistir con Audio Focus y detenerse correctamente ante llamada, pérdida permanente de foco, botón Detener, final del temporizador y cierre del servicio.
- El reproductor debe exponer pista activa y nivel ambiente real en el estado de UI.
- No usar URLs remotas ni hotlinking de Wikimedia/Pixabay desde la app.

## Por qué aún no se han añadido los binarios

La integración disponible para GitHub permite escribir archivos de texto y contenido base64, pero la sesión de trabajo no pudo descargar los binarios desde Wikimedia Commons. No se ha inventado ni sustituido un archivo real por una señal generada. Cuando los originales estén disponibles localmente, deben pasar el pipeline de arriba y añadirse al repositorio con su manifiesto.
