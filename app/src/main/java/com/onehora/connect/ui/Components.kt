package com.onehora.connect.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onehora.connect.bluetooth.Aut212Status

enum class AppSection(val label: String, val number: String) {
    DEVICE("Dispositivo", "01"),
    SOUND("Sonido", "02"),
    HISTORY("Historial", "03"),
    SYSTEM("Sistema", "04")
}

@Composable
internal fun AppBackdrop(modifier: Modifier = Modifier) {
    val palette = LocalOneHoraPalette.current
    Box(
        modifier = modifier.background(
            Brush.linearGradient(
                colors = listOf(palette.bgTop, palette.bgMid, palette.bgBottom),
                start = Offset.Zero,
                end = Offset(900f, 1700f)
            )
        )
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val center = Offset(size.width * 0.88f, size.height * 0.08f)
            val radius = size.width * 0.72f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.glow.copy(alpha = if (palette.isDark) 0.20f else 0.14f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = radius
                ),
                radius = radius,
                center = center
            )
        }
    }
}

@Composable
internal fun AppHeader(status: Aut212Status, isTracking: Boolean) {
    val palette = LocalOneHoraPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .shadow(14.dp, RoundedCornerShape(14.dp), spotColor = palette.accent.copy(alpha = 0.24f))
                    .background(
                        Brush.linearGradient(
                            listOf(palette.accentStrong, palette.accent, palette.glow)
                        ),
                        RoundedCornerShape(14.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text("1H", color = palette.onAccent, fontWeight = FontWeight.Black, fontSize = 15.sp)
            }
            Spacer(Modifier.size(11.dp))
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    "1HORA",
                    color = palette.textPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.4.sp
                )
                Text(
                    "CONNECT",
                    color = palette.textSecondary,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 2.8.sp
                )
            }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isTracking) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .background(palette.accent, CircleShape)
                        .semantics { contentDescription = "Seguimiento en segundo plano activo" }
                )
            }
            StatusPill(
                label = if (status.isConnected) "CONECTADO" else "SIN CONEXIÓN",
                color = if (status.isConnected) palette.positive else palette.textSecondary,
                glowing = status.isConnected
            )
        }
    }
}

@Composable
internal fun StatusPill(
    label: String,
    color: Color,
    modifier: Modifier = Modifier,
    glowing: Boolean = false
) {
    val reduceMotion = LocalReduceMotion.current
    val alpha = if (glowing && !reduceMotion) {
        val transition = rememberInfiniteTransition(label = "statusPulse")
        val animated by transition.animateFloat(
            initialValue = 0.46f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(1250, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "statusAlpha"
        )
        animated
    } else {
        1f
    }
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(color.copy(alpha = 0.12f))
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            Modifier
                .size(6.dp)
                .background(color.copy(alpha = if (glowing) alpha else 1f), CircleShape)
        )
        Text(
            label,
            color = color,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.1.sp,
            maxLines = 1
        )
    }
}

@Composable
internal fun SectionBar(selected: AppSection, onSelect: (AppSection) -> Unit) {
    val palette = LocalOneHoraPalette.current
    Surface(color = palette.navSurface, shadowElevation = 18.dp, tonalElevation = 0.dp) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = 16.dp,
                    end = 16.dp,
                    top = 10.dp,
                    bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 10.dp
                )
                .clip(RoundedCornerShape(20.dp))
                .background(palette.navContainer)
                .padding(5.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            AppSection.values().forEach { item ->
                val active = selected == item
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(15.dp))
                        .background(
                            if (active) {
                                Brush.linearGradient(listOf(palette.accentStrong, palette.accent))
                            } else {
                                Brush.linearGradient(listOf(Color.Transparent, Color.Transparent))
                            }
                        )
                        .selectable(
                            selected = active,
                            role = Role.Tab,
                            onClick = { onSelect(item) }
                        )
                        .padding(vertical = 8.dp, horizontal = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        item.number,
                        color = if (active) palette.onAccent.copy(alpha = 0.66f) else palette.textTertiary,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.1.sp,
                        maxLines = 1
                    )
                    Text(
                        item.label,
                        color = if (active) palette.onAccent else palette.textSecondary,
                        fontSize = 10.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
internal fun PanelSurface(
    modifier: Modifier = Modifier,
    tint: Color? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = LocalOneHoraPalette.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = tint ?: palette.panel,
        border = BorderStroke(1.dp, palette.line.copy(alpha = 0.75f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content
        )
    }
}

@Composable
internal fun SectionEyebrow(text: String, color: Color? = null) {
    val palette = LocalOneHoraPalette.current
    Text(
        text,
        color = color ?: palette.accent,
        fontSize = 9.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.8.sp,
        lineHeight = 12.sp
    )
}

@Composable
internal fun Hairline() {
    val palette = LocalOneHoraPalette.current
    Box(
        Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(palette.line.copy(alpha = 0.8f))
    )
}

@Composable
internal fun PrimaryButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val palette = LocalOneHoraPalette.current
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp),
        shape = RoundedCornerShape(15.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = palette.accent,
            contentColor = palette.onAccent,
            disabledContainerColor = palette.panelRaised,
            disabledContentColor = palette.textTertiary
        )
    ) {
        Text(label, fontWeight = FontWeight.Bold, fontSize = 12.sp)
    }
}

@Composable
internal fun SecondaryButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val palette = LocalOneHoraPalette.current
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp),
        shape = RoundedCornerShape(15.dp),
        border = BorderStroke(1.dp, palette.line),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = palette.panelRaised,
            contentColor = palette.textPrimary,
            disabledContentColor = palette.textTertiary
        )
    ) {
        Text(label, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
    }
}

@Composable
internal fun MiniMetric(label: String, value: String) {
    val palette = LocalOneHoraPalette.current
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, color = palette.textTertiary, fontSize = 8.sp, letterSpacing = 1.sp, maxLines = 1)
        Text(value, color = palette.textPrimary, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

@Composable
internal fun GestureTag(label: String, code: String) {
    val palette = LocalOneHoraPalette.current
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(palette.panelRaised)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(label, color = palette.textPrimary, fontSize = 9.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        Text(code, color = palette.textSecondary, fontSize = 7.sp, maxLines = 1)
    }
}

@Composable
internal fun DiagnosticRow(label: String, value: String, positive: Boolean) {
    val palette = LocalOneHoraPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = palette.textSecondary, fontSize = 11.sp, modifier = Modifier.weight(1f))
        Spacer(Modifier.size(10.dp))
        Text(
            value,
            color = if (positive) palette.positive else palette.warning,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}
