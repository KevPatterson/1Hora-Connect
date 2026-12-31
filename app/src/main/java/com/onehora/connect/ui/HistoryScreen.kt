package com.onehora.connect.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onehora.connect.battery.BatteryAutonomyCalculator
import com.onehora.connect.battery.BatterySession
import com.onehora.connect.battery.Confidence
import com.onehora.connect.battery.EarbudMode
import com.onehora.connect.battery.EnduranceTrend
import com.onehora.connect.battery.SessionIntegrity

@Composable
internal fun HistoryScreen(sessions: List<BatterySession>) {
    val palette = LocalOneHoraPalette.current
    var filterName by rememberSaveable { mutableStateOf(EarbudMode.BOTH.name) }
    val filter = runCatching { EarbudMode.valueOf(filterName) }.getOrDefault(EarbudMode.BOTH)
    val sorted = remember(sessions) { sessions.sortedByDescending { it.startedAtMillis } }
    val trend = remember(sessions, filter) {
        BatteryAutonomyCalculator.sessionEnduranceTrend(sessions, filter)
    }
    val usableCount = remember(sessions, filter) {
        sessions.count { it.mode == filter && it.isUsableForTrend }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(bottom = 12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SectionEyebrow("HISTORIAL")
                Text(
                    "Tu autonomía,\nen perspectiva.",
                    color = palette.textPrimary,
                    fontSize = 34.sp,
                    lineHeight = 37.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-1.1).sp
                )
                Text(
                    "Solo las sesiones completas, sin interrupciones y del mismo modo alimentan la tendencia. Nunca llamamos a esto salud de batería (SOH).",
                    color = palette.textSecondary,
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                )
            }
        }
        item { TrendPanel(trend = trend, filter = filter, usableCount = usableCount) }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                EarbudMode.values().forEach { mode ->
                    FilterChip(
                        label = modeLabel(mode),
                        selected = mode == filter,
                        onClick = { filterName = mode.name }
                    )
                }
            }
        }
        item {
            Text(
                "SESIONES REGISTRADAS (${sorted.size})",
                color = palette.textTertiary,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.6.sp
            )
        }
        if (sorted.isEmpty()) {
            item { EmptySessionsPanel() }
        } else {
            items(sorted, key = { it.id }) { session -> SessionCard(session) }
        }
    }
}

@Composable
private fun TrendPanel(trend: EnduranceTrend, filter: EarbudMode, usableCount: Int) {
    val palette = LocalOneHoraPalette.current
    PanelSurface(tint = palette.heroPanel) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f)) {
                SectionEyebrow("TENDENCIA DE AUTONOMÍA")
                Text(
                    "Modo ${modeLabel(filter)}",
                    color = palette.textPrimary,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 17.sp
                )
            }
            Spacer(Modifier.size(10.dp))
            if (trend.retainedPercent != null) {
                StatusPill(
                    "CONFIANZA ${confidenceLabel(trend.confidence).uppercase()}",
                    when (trend.confidence) {
                        Confidence.MODERATE, Confidence.GOOD -> palette.positive
                        Confidence.LOW -> palette.warning
                        Confidence.INSUFFICIENT -> palette.textSecondary
                    }
                )
            } else {
                StatusPill("SIN TENDENCIA", palette.warning)
            }
        }

        if (trend.retainedPercent != null) {
            Text(
                "${trend.retainedPercent}%",
                color = palette.cyan,
                fontSize = 40.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-1.4).sp
            )
            Text(
                "Autonomía reciente retenida frente a tu línea base personal.",
                color = palette.textSecondary,
                fontSize = 11.sp,
                lineHeight = 16.sp
            )
            Hairline()
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                MiniMetric("LÍNEA BASE", formatMinutes(trend.baselineMinutes))
                MiniMetric("RECIENTE", formatMinutes(trend.recentMinutes))
                MiniMetric("SESIONES VÁLIDAS", trend.completedSessions.toString())
            }
        } else {
            Text(
                "Aún no hay suficiente historial comparable en modo ${modeLabel(filter).lowercase()}.",
                color = palette.textPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                lineHeight = 20.sp
            )
            Text(
                "Sesiones válidas: $usableCount de 3 mínimas. Cada sesión debe durar al menos 30 minutos, bajar 20 puntos o más y completarse sin interrupciones.",
                color = palette.textSecondary,
                fontSize = 11.sp,
                lineHeight = 16.sp
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                repeat(3) { index ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(if (index < usableCount) palette.accent else palette.line)
                    )
                }
            }
        }
        Text(
            "La duración de cada sesión se normaliza linealmente a 100 puntos de batería porque el indicador HFP llega en pasos de 10. Es una referencia de autonomía, no capacidad química ni SOH.",
            color = palette.textSecondary,
            fontSize = 10.sp,
            lineHeight = 15.sp
        )
    }
}

@Composable
private fun RowScope.FilterChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val palette = LocalOneHoraPalette.current
    Box(
        modifier = Modifier
            .weight(1f)
            .heightIn(min = 44.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) palette.accent.copy(alpha = 0.16f) else palette.panelRaised)
            .border(
                width = 1.dp,
                color = if (selected) palette.accent else palette.line,
                shape = RoundedCornerShape(14.dp)
            )
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            color = if (selected) palette.accentStrong else palette.textSecondary,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1
        )
    }
}

@Composable
private fun SessionCard(session: BatterySession) {
    val palette = LocalOneHoraPalette.current
    val integrityColor = when (session.integrity) {
        SessionIntegrity.COMPLETE -> palette.positive
        SessionIntegrity.INTERRUPTED -> palette.danger
        SessionIntegrity.INCOMPLETE -> palette.warning
        SessionIntegrity.ACTIVE -> palette.accent
    }
    val batteryText = when {
        session.startBatteryPercent != null && session.endBatteryPercent != null ->
            "${session.startBatteryPercent}% → ${session.endBatteryPercent}%"
        session.startBatteryPercent != null -> "${session.startBatteryPercent}% → —"
        else -> "—"
    }
    val detail = when {
        session.interruptions.isNotEmpty() ->
            "Interrupciones: " + session.interruptions.joinToString(", ") { interruptionLabel(it.kind) }
        session.integrity == SessionIntegrity.COMPLETE ->
            "Confianza: ${confidenceLabel(session.confidence)} · ${session.samples.size} lecturas"
        session.integrity == SessionIntegrity.ACTIVE ->
            "Sesión abierta · ${session.samples.size} lecturas"
        else ->
            "No cuenta para la tendencia: falta caída (mínimo 20 puntos) o duración (mínimo 30 minutos)."
    }

    PanelSurface {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    formatDateTime(session.startedAtMillis),
                    color = palette.textPrimary,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp
                )
                Text(
                    "Modo ${modeLabel(session.mode)}",
                    color = palette.textSecondary,
                    fontSize = 10.sp
                )
            }
            Spacer(Modifier.size(10.dp))
            StatusPill(integrityLabel(session.integrity).uppercase(), integrityColor)
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            MiniMetric("DURACIÓN", formatDurationMillis(session.durationMillis))
            MiniMetric("BATERÍA", batteryText)
            MiniMetric("AUTONOMÍA EST.", formatMinutes(session.estimatedFullRuntimeMinutes))
        }
        Text(detail, color = palette.textSecondary, fontSize = 10.sp, lineHeight = 15.sp)
    }
}

@Composable
private fun EmptySessionsPanel() {
    val palette = LocalOneHoraPalette.current
    PanelSurface(tint = palette.panelSoft) {
        Text(
            "Todavía no hay sesiones",
            color = palette.textPrimary,
            fontWeight = FontWeight.SemiBold,
            fontSize = 17.sp
        )
        Text(
            "1. Conecta los AUT212 y espera una lectura de batería.\n2. En Dispositivo elige el modo y pulsa Iniciar sesión.\n3. Usa los auriculares con normalidad hasta que la batería baje al menos 20 puntos.\n4. Finaliza la sesión para guardarla.",
            color = palette.textSecondary,
            fontSize = 12.sp,
            lineHeight = 19.sp
        )
        Text(
            "Para uso prolongado en segundo plano, activa el seguimiento continuo desde Dispositivo.",
            color = palette.textTertiary,
            fontSize = 10.sp,
            lineHeight = 15.sp,
            textAlign = TextAlign.Start
        )
    }
}
