package com.onehora.connect.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
internal fun BatteryRing(percent: Int?) {
    val palette = LocalOneHoraPalette.current
    val reduceMotion = LocalReduceMotion.current
    val target = (percent ?: 0).coerceIn(0, 100) / 100f
    val sweep by animateFloatAsState(
        targetValue = target,
        animationSpec = if (reduceMotion) snap() else tween(650, easing = FastOutSlowInEasing),
        label = "batterySweep"
    )
    val description = if (percent != null) {
        "Batería HFP al $percent por ciento"
    } else {
        "Sin lectura de batería"
    }
    Box(
        modifier = Modifier
            .size(126.dp)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 9.dp.toPx()
            val inset = stroke / 2f
            val arcSize = Size(size.width - stroke, size.height - stroke)
            drawArc(
                color = palette.line,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(stroke, cap = StrokeCap.Round)
            )
            if (percent != null) {
                drawArc(
                    brush = Brush.sweepGradient(
                        listOf(palette.cyan, palette.accent, palette.accentStrong, palette.cyan)
                    ),
                    startAngle = -90f,
                    sweepAngle = 360f * sweep,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(stroke, cap = StrokeCap.Round)
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                percent?.let { "$it%" } ?: "—",
                color = palette.textPrimary,
                fontSize = 28.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-1).sp
            )
            Text("HFP", color = palette.textSecondary, fontSize = 12.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
internal fun EarbudsArtwork(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val centerY = size.height * 0.45f
        val scale = size.height / 170f

        fun bud(centerX: Float, centerYLocal: Float, rotation: Float, sizeScale: Float) {
            rotate(rotation, pivot = Offset(centerX, centerYLocal)) {
                val bodyWidth = 48f * scale * sizeScale
                val bodyHeight = 70f * scale * sizeScale
                drawRoundRect(
                    brush = Brush.linearGradient(
                        listOf(Color(0xFFF0F5FF), Color(0xFF8FA4C8), Color(0xFF536783)),
                        start = Offset(centerX - bodyWidth, centerYLocal - bodyHeight),
                        end = Offset(centerX + bodyWidth, centerYLocal + bodyHeight)
                    ),
                    topLeft = Offset(centerX - bodyWidth * 0.48f, centerYLocal - bodyHeight * 0.43f),
                    size = Size(bodyWidth * 0.96f, bodyHeight * 0.86f),
                    cornerRadius = CornerRadius(bodyWidth * 0.45f)
                )
                drawRoundRect(
                    color = Color(0xFF35445D),
                    topLeft = Offset(centerX - bodyWidth * 0.19f, centerYLocal + bodyHeight * 0.18f),
                    size = Size(bodyWidth * 0.38f, bodyHeight * 0.58f),
                    cornerRadius = CornerRadius(bodyWidth * 0.19f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0xFF15243A), Color(0xFF7086A8)),
                        center = Offset(centerX, centerYLocal - bodyHeight * 0.07f),
                        radius = bodyWidth * 0.29f
                    ),
                    radius = bodyWidth * 0.24f,
                    center = Offset(centerX, centerYLocal - bodyHeight * 0.07f)
                )
                drawCircle(
                    Color(0xFFAEC9FF).copy(alpha = 0.75f),
                    radius = bodyWidth * 0.065f,
                    center = Offset(centerX - bodyWidth * 0.12f, centerYLocal - bodyHeight * 0.2f)
                )
            }
        }

        bud(size.width * 0.40f, centerY, -24f, 0.92f)
        bud(size.width * 0.62f, centerY - 6f * scale, 22f, 1.02f)
    }
}

@Composable
internal fun EqualizerArtwork(modifier: Modifier = Modifier, levels: List<Int>? = null) {
    val palette = LocalOneHoraPalette.current
    Canvas(modifier) {
        val values = if (levels.isNullOrEmpty()) {
            listOf(0.26f, 0.42f, 0.58f, 0.76f, 0.9f, 0.7f, 0.54f, 0.37f, 0.22f)
        } else {
            levels.take(12).map { level ->
                val min = levels.minOrNull() ?: level
                val max = levels.maxOrNull() ?: level
                val normalized = if (max == min) 0.5f else (level - min).toFloat() / (max - min)
                (0.18f + normalized * 0.72f)
            }
        }
        if (values.isEmpty()) return@Canvas
        val count = values.size
        val barWidth = size.width / (count * 2.55f)
        val gap = barWidth * 1.25f
        val totalWidth = count * barWidth + (count - 1) * gap
        val start = (size.width - totalWidth) / 2f
        values.forEachIndexed { index, value ->
            val height = size.height * value
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(palette.cyan, palette.accent, palette.glow)),
                topLeft = Offset(start + index * (barWidth + gap), (size.height - height) / 2f),
                size = Size(barWidth, height),
                cornerRadius = CornerRadius(barWidth)
            )
        }
    }
}
