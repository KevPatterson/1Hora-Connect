package com.onehora.connect.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import com.onehora.connect.mind.MindActivity
import com.onehora.connect.mind.MindAudioEngine
import com.onehora.connect.mind.MindAudioService
import com.onehora.connect.mind.MindMode
import com.onehora.connect.mind.NoiseColor
import java.util.concurrent.TimeUnit

@Composable
internal fun MindAudioScreen(engine: MindAudioEngine) {
    val state by engine.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val palette = LocalOneHoraPalette.current
    val activities = MindActivity.values().filter { it.mode == state.mode }
    val selected = state.activity.takeIf { it.mode == state.mode } ?: activities.first()

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            SectionEyebrow("1HORA · MIND AUDIO")
            Text(
                "Encuentra tu\nritmo mental.",
                color = palette.textPrimary,
                fontSize = 34.sp,
                lineHeight = 37.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-1).sp
            )
            Text(
                "Ruido coloreado generado en el teléfono para acompañar concentración, descanso y bienestar.",
                color = palette.textSecondary,
                fontSize = 14.sp,
                lineHeight = 20.sp
            )
        }

        PanelSurface(tint = palette.heroPanel) {
            SectionEyebrow("ELIGE TU OBJETIVO", color = palette.cyan)
            MindMode.values().toList().chunked(2).forEach { rowModes ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    rowModes.forEach { mode ->
                        val active = state.mode == mode
                        Column(
                            modifier = Modifier.weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (active) palette.accent.copy(alpha = 0.20f) else palette.panelRaised)
                                .selectable(
                                    selected = active,
                                    onClick = { engine.selectMode(mode) },
                                    role = Role.RadioButton
                                )
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                mode.title,
                                color = if (active) palette.accentStrong else palette.textPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(mode.subtitle, color = palette.textSecondary, fontSize = 10.sp, lineHeight = 14.sp)
                        }
                    }
                    if (rowModes.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }

        PanelSurface {
            SectionEyebrow("ACTIVIDAD")
            activities.forEach { activity ->
                val active = selected == activity
                Row(
                    modifier = Modifier.fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (active) palette.panelRaised else palette.panel)
                        .selectable(
                            selected = active,
                            onClick = { engine.selectActivity(activity) },
                            role = Role.RadioButton
                        )
                        .heightIn(min = 48.dp)
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(if (active) palette.accent else palette.line))
                    Spacer(Modifier.size(10.dp))
                    Text(
                        activity.title,
                        color = palette.textPrimary,
                        fontSize = 13.sp,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal
                    )
                }
            }
        }

        PanelSurface {
            SectionEyebrow("COLOR DE RUIDO")
            Text(
                "Elige el espectro que quieres escuchar. Puedes cambiarlo en cualquier categoría.",
                color = palette.textSecondary,
                fontSize = 11.sp,
                lineHeight = 16.sp
            )
            NoiseColor.values().toList().chunked(2).forEach { rowColors ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    rowColors.forEach { color ->
                        val active = state.noiseColor == color
                        Column(
                            modifier = Modifier.weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (active) palette.accent.copy(alpha = 0.16f) else palette.panelRaised)
                                .selectable(
                                    selected = active,
                                    onClick = { engine.selectNoiseColor(color) },
                                    role = Role.RadioButton
                                )
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    Modifier.size(8.dp).clip(CircleShape)
                                        .background(if (active) palette.accent else palette.textTertiary)
                                )
                                Spacer(Modifier.size(7.dp))
                                Text(
                                    color.title,
                                    color = if (active) palette.accentStrong else palette.textPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Text(
                                color.spectrum,
                                color = palette.textSecondary,
                                fontSize = 10.sp,
                                lineHeight = 14.sp
                            )
                            Text(
                                color.sound,
                                color = palette.textTertiary,
                                fontSize = 10.sp,
                                lineHeight = 14.sp
                            )
                        }
                    }
                    if (rowColors.size == 1) Spacer(Modifier.weight(1f))
                }
            }
            Text(
                "La selección se guarda. Cambiar de color detiene la sesión activa para iniciar el nuevo espectro sin mezclar perfiles.",
                color = palette.textTertiary,
                fontSize = 10.sp,
                lineHeight = 15.sp
            )
            Text(
                state.noiseColor.evidence,
                color = palette.textSecondary,
                fontSize = 11.sp,
                lineHeight = 16.sp
            )
        }

        PanelSurface {
            SectionEyebrow("DURACIÓN")
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(15, 25, 50, 90, 0).forEach { minutes ->
                    val label = if (minutes == 0) "∞" else "$minutes′"
                    Text(
                        label,
                        modifier = Modifier.weight(1f)
                            .clip(RoundedCornerShape(11.dp))
                            .background(
                                if (state.durationMinutes == minutes) palette.accent.copy(alpha = 0.22f)
                                else palette.panelRaised
                            )
                            .selectable(
                                selected = state.durationMinutes == minutes,
                                enabled = !state.isPlaying && !state.isPaused,
                                onClick = { engine.setDuration(minutes) },
                                role = Role.RadioButton
                            )
                            .heightIn(min = 48.dp)
                            .padding(vertical = 14.dp),
                        color = palette.textPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            Text("∞ reproduce hasta que detengas la sesión.", color = palette.textSecondary, fontSize = 11.sp)
            if (state.mode == MindMode.SLEEP && state.durationMinutes > 0) {
                Text("El volumen baja gradualmente durante el último minuto para cerrar la sesión con suavidad.", color = palette.textTertiary, fontSize = 10.sp, lineHeight = 14.sp)
            }
        }

        PanelSurface {
            SectionEyebrow("VOLUMEN")
            Slider(value = state.volume, onValueChange = engine::setVolume, valueRange = 0.05f..0.7f)
            Text(
                "El control no mide dB SPL. Mantén un volumen cómodo y bajo: la exposición alta o prolongada puede dañar la audición.",
                color = palette.warning,
                fontSize = 11.sp,
                lineHeight = 16.sp
            )
        }

        PanelSurface(tint = palette.panelSoft) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(76.dp)) {
                    Canvas(Modifier.fillMaxSize()) {
                        drawArc(palette.line, -90f, 360f, false, style = Stroke(5.dp.toPx(), cap = StrokeCap.Round))
                        if (state.isPlaying || state.isPaused) {
                            drawArc(palette.accent, -90f, 270f, false, style = Stroke(5.dp.toPx(), cap = StrokeCap.Round))
                        }
                    }
                    Text(if (state.isPlaying) "●" else "Ⅱ", color = palette.accentStrong, fontSize = 20.sp)
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    SectionEyebrow(
                        if (state.isPlaying) "REPRODUCIENDO"
                        else if (state.isPaused) "EN PAUSA"
                        else "LISTO"
                    )
                    Text(state.noiseColor.title + " · " + selected.title, color = palette.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    Text(
                        state.remainingMillis?.let { formatRemaining(it) } ?: "Sin límite de tiempo",
                        color = palette.textSecondary,
                        fontSize = 12.sp
                    )
                }
            }
            state.error?.let { Text(it, color = palette.warning, fontSize = 12.sp) }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PrimaryButton(
                    label = if (state.isPlaying) "Pausar" else if (state.isPaused) "Continuar" else "Reproducir",
                    onClick = {
                        when {
                            state.isPlaying -> MindAudioService.pause(context)
                            state.isPaused -> MindAudioService.resume(context)
                            else -> MindAudioService.start(
                                context,
                                selected,
                                state.noiseColor,
                                state.durationMinutes,
                                state.volume
                            )
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
                SecondaryButton(
                    "Detener",
                    onClick = { MindAudioService.stop(context) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        PanelSurface {
            SectionEyebrow("BASE CIENTÍFICA Y LÍMITES")
            Text(
                "El ruido blanco y el rosa muestran un efecto pequeño en tareas de atención en estudios con jóvenes con TDAH o síntomas elevados. No se ha demostrado que aplicar una modulación de 16 Hz al ruido generado por esta app produzca ese efecto.",
                color = palette.textSecondary,
                fontSize = 11.sp,
                lineHeight = 17.sp
            )
            Text(
                "El ruido continuo durante el sueño tiene evidencia limitada y resultados contradictorios. Los sonidos se generan en el teléfono; no son grabaciones de Brain.fm, lluvia o cascadas, ni han sido validados clínicamente.",
                color = palette.textTertiary,
                fontSize = 10.sp,
                lineHeight = 15.sp
            )
        }
    }
}

private fun formatRemaining(ms: Long): String {
    val minutes = TimeUnit.MILLISECONDS.toMinutes(ms)
    val seconds = TimeUnit.MILLISECONDS.toSeconds(ms) % 60
    return "%02d:%02d restantes".format(minutes, seconds)
}
