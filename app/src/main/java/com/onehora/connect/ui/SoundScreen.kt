package com.onehora.connect.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onehora.connect.audio.EqBandState
import com.onehora.connect.audio.EqProfile
import com.onehora.connect.audio.EqSavedPreset
import com.onehora.connect.audio.EqState

@Composable
internal fun SoundScreen(
    state: EqState,
    onRetry: () -> Unit,
    onToggleEnabled: (Boolean) -> Unit,
    onToggleHeadroom: (Boolean) -> Unit,
    onSelectProfile: (EqProfile) -> Unit,
    onSetBand: (Int, Int) -> Unit,
    onSavePreset: (String) -> Boolean,
    onApplySavedPreset: (String) -> Boolean,
    onDeleteSavedPreset: (String) -> Boolean
) {
    val palette = LocalOneHoraPalette.current
    var showSavePreset by rememberSaveable { mutableStateOf(false) }
    var presetName by rememberSaveable { mutableStateOf("") }
    var pendingDeletePresetId by rememberSaveable { mutableStateOf<String?>(null) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            SectionEyebrow("AUDIO LOCAL")
            Text(
                "Tu ecualizador.\nEn el teléfono.",
                color = palette.textPrimary,
                fontSize = 34.sp,
                lineHeight = 37.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-1).sp
            )
            Text(
                "Un ecualizador local de Android para este teléfono. No escribe ajustes en el DSP interno de los AUT212. Los perfiles son curvas genéricas, no una calibración AutoEQ medida para este modelo.",
                color = palette.textSecondary,
                fontSize = 14.sp,
                lineHeight = 20.sp
            )
        }

        PanelSurface(tint = palette.panelSoft) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    SectionEyebrow("ECUALIZADOR LOCAL")
                    Text(
                        "Perfiles y bandas",
                        color = palette.textPrimary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 18.sp
                    )
                }
                Spacer(Modifier.size(10.dp))
                StatusPill(
                    when {
                        !state.available -> "NO DISPONIBLE"
                        state.enabled -> "ACTIVO"
                        else -> "DESACTIVADO"
                    },
                    when {
                        !state.available -> palette.warning
                        state.enabled -> palette.positive
                        else -> palette.textSecondary
                    }
                )
            }

            if (!state.available) {
                Text(
                    state.reason ?: "Android no expuso un ecualizador global en esta sesión de audio.",
                    color = palette.textSecondary,
                    fontSize = 12.sp,
                    lineHeight = 18.sp
                )
                Text(
                    "Puede ocurrir en algunos fabricantes o cuando la salida Bluetooth usa un procesador de audio dedicado. La app no simula un ecualizador que no puede aplicar.",
                    color = palette.textTertiary,
                    fontSize = 12.sp,
                    lineHeight = 15.sp
                )
                SecondaryButton(label = "Reintentar", onClick = onRetry)
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            "Activar ecualizador local",
                            color = palette.textPrimary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp
                        )
                        Text(
                            "El cambio se aplica al audio del teléfono y se guarda en este dispositivo.",
                            color = palette.textSecondary,
                            fontSize = 12.sp,
                            lineHeight = 15.sp
                        )
                    }
                    Spacer(Modifier.size(10.dp))
                    Switch(
                        checked = state.enabled,
                        onCheckedChange = onToggleEnabled,
                        modifier = Modifier.semantics { contentDescription = "Activar ecualizador local" }
                    )
                }

                EqualizerArtwork(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(92.dp),
                    levels = state.bands.map { it.levelMb }
                )

                Hairline()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            "Compensación de headroom",
                            color = palette.textPrimary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp
                        )
                        Text(
                            "Reserva margen reduciendo la ganancia global equivalente al mayor realce de la curva. No es un limitador dinámico.",
                            color = palette.textSecondary,
                            fontSize = 12.sp,
                            lineHeight = 15.sp
                        )
                    }
                    Spacer(Modifier.size(10.dp))
                    Switch(
                        checked = state.headroomEnabled,
                        onCheckedChange = onToggleHeadroom,
                        modifier = Modifier.semantics {
                            contentDescription = "Activar compensación de headroom del ecualizador"
                        }
                    )
                }
                if (state.headroomEnabled && state.headroomReductionMb > 0) {
                    Text(
                        "Atenuación preventiva aplicada: ${formatDecibels(-state.headroomReductionMb)}",
                        color = palette.accentStrong,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Text(
                    "PERFIL",
                    color = palette.accent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.6.sp
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    EqProfile.values().forEach { profile ->
                        ProfileChip(
                            label = profileLabel(profile),
                            selected = state.profile == profile,
                            onClick = { onSelectProfile(profile) }
                        )
                    }
                }

                Hairline()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "AJUSTE POR BANDA",
                        color = palette.accent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.6.sp
                    )
                    Text(
                        if (state.profile == EqProfile.MANUAL) "Personalizado"
                        else "Mover una banda cambia a Manual",
                        color = palette.textTertiary,
                        fontSize = 12.sp
                    )
                }
                state.bands.forEach { band ->
                    BandSlider(
                        band = band,
                        minMb = state.minLevelMb,
                        maxMb = state.maxLevelMb,
                        enabled = state.enabled,
                        onChange = { level -> onSetBand(band.index, level) }
                    )
                }

                Hairline()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            "Tus presets",
                            color = palette.textPrimary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp
                        )
                        Text(
                            "Guarda y recupera curvas en este teléfono.",
                            color = palette.textSecondary,
                            fontSize = 12.sp
                        )
                    }
                }
                if (state.savedPresets.isEmpty()) {
                    Text(
                        "Todavía no has guardado presets personalizados.",
                        color = palette.textTertiary,
                        fontSize = 12.sp,
                        lineHeight = 17.sp
                    )
                } else {
                    state.savedPresets.forEachIndexed { index, preset ->
                        SavedPresetRow(
                            preset = preset,
                            onApply = { onApplySavedPreset(preset.id) },
                            onDelete = { pendingDeletePresetId = preset.id }
                        )
                        if (index != state.savedPresets.lastIndex) Hairline()
                    }
                }
                SecondaryButton(
                    label = "Guardar curva actual como preset",
                    onClick = {
                        presetName = if (state.profile == EqProfile.MANUAL) "Mi ajuste" else profileLabel(state.profile)
                        showSavePreset = true
                    }
                )
                if (!state.enabled) {
                    Text(
                        "Activa el ecualizador para mover las bandas. Puedes elegir un perfil aunque esté desactivado; se aplicará al activarlo.",
                        color = palette.warning,
                        fontSize = 12.sp,
                        lineHeight = 15.sp
                    )
                }
            }
        }

        PanelSurface {
            SectionEyebrow("QUÉ ES Y QUÉ NO ES")
            Text(
                "Procesamiento local, no firmware",
                color = palette.textPrimary,
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp
            )
            Text(
                "Las capturas Bluetooth revisadas no muestran un protocolo para escribir ajustes en el DSP del AUT212. Este ecualizador usa el efecto Equalizer de Android sobre la sesión de audio del teléfono: puede afectar también a otros auriculares conectados y algunas rutas Bluetooth con offload o apps con audio exclusivo pueden ignorarlo.",
                color = palette.textSecondary,
                fontSize = 12.sp,
                lineHeight = 17.sp
            )
            Text(
                "Los ajustes se guardan solo en este teléfono. No se envían a los auriculares, a la nube ni a terceros.",
                color = palette.textTertiary,
                fontSize = 12.sp,
                lineHeight = 15.sp
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionEyebrow("FUNCIONES NO DISPONIBLES")
            FeatureStatusRow(
                title = "Cancelación de ruido y modo ambiente",
                description = "No se ha demostrado un comando compatible con este modelo.",
                tag = "SIN PROTOCOLO"
            )
            FeatureStatusRow(
                title = "Modo gaming / baja latencia",
                description = "Necesita un control verificable y mediciones de latencia.",
                tag = "SIN VALIDAR"
            )
            FeatureStatusRow(
                title = "Perfiles en el DSP de los AUT212",
                description = "No hay una implementación real y comprobable para escribir en el auricular.",
                tag = "NO DISPONIBLE"
            )
        }
        Spacer(Modifier.height(8.dp))
    }

    if (showSavePreset) {
        AlertDialog(
            onDismissRequest = {
                showSavePreset = false
                presetName = ""
            },
            title = {
                Text(
                    "Guardar preset",
                    color = palette.textPrimary,
                    fontWeight = FontWeight.SemiBold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Guarda los niveles actuales del ecualizador en este teléfono. El preset se aplica solo si las bandas del efecto siguen coincidiendo.",
                        color = palette.textSecondary,
                        fontSize = 13.sp,
                        lineHeight = 19.sp
                    )
                    OutlinedTextField(
                        value = presetName,
                        onValueChange = { presetName = it.take(32) },
                        singleLine = true,
                        label = { Text("Nombre del preset") },
                        supportingText = { Text("${presetName.length}/32") }
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = presetName.isNotBlank(),
                    onClick = {
                        if (onSavePreset(presetName)) {
                            showSavePreset = false
                            presetName = ""
                        }
                    }
                ) {
                    Text("Guardar")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showSavePreset = false
                    presetName = ""
                }) {
                    Text("Cancelar")
                }
            }
        )
    }

    pendingDeletePresetId?.let { presetId ->
        val preset = state.savedPresets.firstOrNull { it.id == presetId }
        AlertDialog(
            onDismissRequest = { pendingDeletePresetId = null },
            title = {
                Text(
                    "Eliminar preset",
                    color = palette.textPrimary,
                    fontWeight = FontWeight.SemiBold
                )
            },
            text = {
                Text(
                    "Se eliminará \"${preset?.name ?: "este preset"}\" del almacenamiento local. Esta acción no cambia la curva que está sonando ahora.",
                    color = palette.textSecondary,
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteSavedPreset(presetId)
                    pendingDeletePresetId = null
                }) {
                    Text("Eliminar", color = palette.danger)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeletePresetId = null }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
private fun SavedPresetRow(
    preset: EqSavedPreset,
    onApply: () -> Boolean,
    onDelete: () -> Unit
) {
    val palette = LocalOneHoraPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                preset.name,
                color = palette.textPrimary,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                maxLines = 2
            )
            Text(
                "${preset.levelsMb.size} bandas · ${preset.centerFrequenciesHz.first()}–${preset.centerFrequenciesHz.last()} Hz",
                color = palette.textTertiary,
                fontSize = 12.sp
            )
        }
        TextButton(onClick = { onApply() }, modifier = Modifier.heightIn(min = 48.dp)) {
            Text("Aplicar")
        }
        TextButton(onClick = onDelete, modifier = Modifier.heightIn(min = 48.dp)) {
            Text("Eliminar", color = palette.danger)
        }
    }
}

@Composable
private fun RowScope.ProfileChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val palette = LocalOneHoraPalette.current
    Box(
        modifier = Modifier
            .weight(1f)
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(13.dp))
            .background(if (selected) palette.accent.copy(alpha = 0.16f) else palette.panelRaised)
            .border(
                width = 1.dp,
                color = if (selected) palette.accent else palette.line,
                shape = RoundedCornerShape(13.dp)
            )
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            color = if (selected) palette.accentStrong else palette.textSecondary,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1
        )
    }
}

@Composable
private fun BandSlider(
    band: EqBandState,
    minMb: Int,
    maxMb: Int,
    enabled: Boolean,
    onChange: (Int) -> Unit
) {
    val palette = LocalOneHoraPalette.current
    var dragging by remember { mutableStateOf(false) }
    var local by remember(band.index) { mutableFloatStateOf(band.levelMb.toFloat()) }
    LaunchedEffect(band.levelMb) {
        if (!dragging) local = band.levelMb.toFloat()
    }
    val low = minOf(minMb, maxMb)
    val high = if (maxMb > minMb) maxMb else minMb + 100
    Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(formatBandHz(band.centerHz), color = palette.textSecondary, fontSize = 12.sp)
            Text(formatDecibels(local.toInt()), color = palette.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
        Slider(
            value = local.coerceIn(low.toFloat(), high.toFloat()),
            onValueChange = {
                dragging = true
                local = it
            },
            onValueChangeFinished = {
                dragging = false
                onChange(local.toInt())
            },
            valueRange = low.toFloat()..high.toFloat(),
            enabled = enabled,
            colors = SliderDefaults.colors(
                thumbColor = palette.accent,
                activeTrackColor = palette.accent,
                inactiveTrackColor = palette.line,
                disabledThumbColor = palette.textTertiary,
                disabledActiveTrackColor = palette.line,
                disabledInactiveTrackColor = palette.line
            ),
            modifier = Modifier.semantics {
                contentDescription = "Ganancia de la banda ${formatBandHz(band.centerHz)}"
            }
        )
    }
}

@Composable
private fun FeatureStatusRow(title: String, description: String, tag: String) {
    val palette = LocalOneHoraPalette.current
    PanelSurface {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(title, color = palette.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Text(description, color = palette.textSecondary, fontSize = 12.sp, lineHeight = 16.sp)
            }
            Spacer(Modifier.size(10.dp))
            StatusPill(tag, palette.warning)
        }
    }
}

private fun profileLabel(profile: EqProfile): String = when (profile) {
    EqProfile.FLAT -> "Plano"
    EqProfile.BASS -> "Graves"
    EqProfile.VOCAL -> "Voz"
    EqProfile.BRIGHT -> "Brillo"
    EqProfile.MANUAL -> "Manual"
}

private fun formatDecibels(levelMb: Int): String =
    String.format(java.util.Locale.getDefault(), "%+.1f dB", levelMb / 100.0)
