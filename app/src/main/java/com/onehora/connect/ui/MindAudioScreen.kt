package com.onehora.connect.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onehora.connect.mind.MindActivity
import com.onehora.connect.mind.MindAudioEngine
import com.onehora.connect.mind.MindMode
import java.util.concurrent.TimeUnit

@Composable
internal fun MindAudioScreen(engine: MindAudioEngine) {
    val state by engine.state.collectAsState()
    val palette = LocalOneHoraPalette.current
    val activities = MindActivity.values().filter { it.mode == state.mode }
    val selected = if (state.activity.mode == state.mode) state.activity else activities.first()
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
                "Paisajes sonoros originales para acompañar tu concentración, descanso y bienestar.",
                color = palette.textSecondary,
                fontSize = 14.sp,
                lineHeight = 20.sp
            )
        }
        PanelSurface(tint = palette.heroPanel) {
            SectionEyebrow("ELIGE TU OBJETIVO", color = palette.cyan)
            val modes = MindMode.values()
            modes.chunked(2).forEach { rowModes ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    rowModes.forEach { mode ->
                        val active = state.mode == mode
                        Column(
                            modifier = Modifier.weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (active) palette.accent.copy(alpha = 0.20f) else palette.panelRaised)
                                .clickable { engine.stop() }
                                .padding(12.dp)
                                .clickable { /* mode selection handled below by selection action */ },
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(mode.title, color = if (active) palette.accentStrong else palette.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            Text(mode.subtitle, color = palette.textSecondary, fontSize = 10.sp, lineHeight = 14.sp)
                        }
                    }
                    if (rowModes.size == 1) Spacer(Modifier.weight(1f))
                }
            }
            Text(
                "Selecciona una actividad y pulsa reproducir para comenzar.",
                color = palette.textTertiary,
                fontSize = 11.sp
            )
        }
        PanelSurface {
            SectionEyebrow("ACTIVIDAD")
            activities.forEach { activity ->
                val active = selected == activity
                Row(
                    modifier = Modifier.fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (active) palette.panelRaised else palette.panel)
                        .clickable { engine.stop() }
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(if (active) palette.accent else palette.line))
                    Spacer(Modifier.size(10.dp))
                    Text(activity.title, color = palette.textPrimary, fontSize = 13.sp, fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal)
                }
            }
        }
        PanelSurface {
            SectionEyebrow("DURACIÓN")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(15, 25, 50, 90, 0).forEach { minutes ->
                    val label = if (minutes == 0) "∞" else "$minutes′"
                    Text(
                        label,
                        modifier = Modifier.weight(1f).clip(RoundedCornerShape(11.dp))
                            .background(palette.panelRaised).padding(vertical = 12.dp),
                        color = palette.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold
                    )
                }
            }
            Text("Elige una duración antes de iniciar. ∞ reproduce hasta que detengas la sesión.", color = palette.textSecondary, fontSize = 11.sp)
        }
        PanelSurface {
            SectionEyebrow("INTENSIDAD DE TEXTURA")
            Text("La modulación rítmica es experimental y opcional; no equivale a estimulación cerebral ni a tratamiento del TDAH.", color = palette.textSecondary, fontSize = 11.sp, lineHeight = 16.sp)
            Slider(
                value = state.intensity,
                onValueChange = { /* applied on next session */ },
                valueRange = 0f..0.18f
            )
            SectionEyebrow("VOLUMEN")
            Slider(value = state.volume, onValueChange = engine::setVolume, valueRange = 0.05f..0.7f)
            Text("Mantén un volumen cómodo y bajo. La exposición alta o prolongada puede dañar la audición.", color = palette.warning, fontSize = 11.sp)
        }
        PanelSurface(tint = palette.panelSoft) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(76.dp)) {
                    Canvas(Modifier.fillMaxSize()) {
                        drawArc(palette.line, -90f, 360f, false, style = Stroke(5.dp.toPx(), cap = StrokeCap.Round))
                        if (state.isPlaying || state.isPaused) drawArc(palette.accent, -90f, 270f, false, style = Stroke(5.dp.toPx(), cap = StrokeCap.Round))
                    }
                    Text(if (state.isPlaying) "●" else "Ⅱ", color = palette.accentStrong, fontSize = 20.sp)
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    SectionEyebrow(if (state.isPlaying) "REPRODUCIENDO" else if (state.isPaused) "EN PAUSA" else "LISTO")
                    Text(state.activity.title, color = palette.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    Text(state.remainingMillis?.let { formatRemaining(it) } ?: "Sin límite de tiempo", color = palette.textSecondary, fontSize = 12.sp)
                }
            }
            if (state.error != null) Text(state.error!!, color = palette.warning, fontSize = 12.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PrimaryButton(
                    label = if (state.isPlaying) "Pausar" else if (state.isPaused) "Continuar" else "Reproducir",
                    onClick = {
                        when {
                            state.isPlaying -> engine.pause()
                            state.isPaused -> engine.resume()
                            else -> engine.start(selected, 25, state.intensity, state.volume)
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
                SecondaryButton("Detener", onClick = engine::stop, modifier = Modifier.weight(1f))
            }
        }
        PanelSurface {
            SectionEyebrow("QUÉ SABEMOS")
            Text(
                "La investigación sugiere que ciertas modulaciones de música pueden influir en tareas de atención en algunas personas. La respuesta varía y no demuestra que cualquier audio modulado mejore el TDAH. La música puede ayudar a la calidad subjetiva del sueño, aunque no se ha demostrado que cure el insomnio.",
                color = palette.textSecondary, fontSize = 11.sp, lineHeight = 17.sp
            )
            Text("Las pistas de esta primera versión se sintetizan en el teléfono. No son grabaciones de Brain.fm ni han sido validadas clínicamente.", color = palette.textTertiary, fontSize = 10.sp, lineHeight = 15.sp)
        }
    }
}

private fun formatRemaining(ms: Long): String {
    val minutes = TimeUnit.MILLISECONDS.toMinutes(ms)
    val seconds = TimeUnit.MILLISECONDS.toSeconds(ms) % 60
    return "%02d:%02d restantes".format(minutes, seconds)
}
