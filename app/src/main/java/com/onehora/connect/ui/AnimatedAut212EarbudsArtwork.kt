package com.onehora.connect.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.onehora.connect.R
import kotlin.math.roundToInt

/**
 * Entrada cinematográfica de los AUT212 reales.
 *
 * Usa recortes PNG con transparencia real (sin máscaras geométricas) derivados de la fotografía
 * original del producto. Cada auricular entra con trayectoria, rotación, escala y sombra propias.
 * La animación se ejecuta una vez y termina en reposo; con Reducir movimiento queda estática.
 */
@Composable
internal fun AnimatedAut212EarbudsArtwork(modifier: Modifier = Modifier) {
    val reduceMotion = LocalReduceMotion.current
    val leftBitmap = ImageBitmap.imageResource(id = R.drawable.aut212_left_earbud)
    val rightBitmap = ImageBitmap.imageResource(id = R.drawable.aut212_right_earbud)
    val hasPlayed = rememberSaveable { mutableStateOf(reduceMotion) }
    val entrance = remember { Animatable(if (reduceMotion || hasPlayed.value) 1f else 0f) }

    LaunchedEffect(reduceMotion, hasPlayed.value) {
        if (reduceMotion || hasPlayed.value) {
            entrance.snapTo(1f)
        } else if (entrance.value < 1f) {
            entrance.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 1650, easing = FastOutSlowInEasing)
            )
            hasPlayed.value = true
        }
    }

    val progress = entrance.value
    Canvas(
        modifier = modifier.semantics {
            contentDescription =
                "Dos auriculares 1Hora AUT212 negros, fotografía real del producto sin el estuche."
        }
    ) {
        val leftAspect = leftBitmap.width.toFloat() / leftBitmap.height.toFloat()
        val rightAspect = rightBitmap.width.toFloat() / rightBitmap.height.toFloat()

        val leftWidth = size.width * 0.50f
        val leftHeight = leftWidth / leftAspect
        val rightWidth = size.width * 0.48f
        val rightHeight = rightWidth / rightAspect

        fun drawEarbud(
            bitmap: ImageBitmap,
            width: Float,
            height: Float,
            x: Float,
            y: Float,
            entry: Float,
            initialX: Float,
            initialY: Float,
            initialRotation: Float,
            finalRotation: Float,
            initialScale: Float
        ) {
            val travel = 1f - entry
            val left = x + initialX * travel
            val top = y + initialY * travel
            val rotation = initialRotation + (finalRotation - initialRotation) * entry
            val scaleFactor = initialScale + (1f - initialScale) * entry

            // Sombra de contacto: más difusa y baja durante la entrada, más definida al asentarse.
            val shadowAlpha = 0.10f + (0.14f * entry)
            val shadowScaleX = 0.82f + (0.10f * (1f - entry))
            val shadowScaleY = 0.55f + (0.20f * (1f - entry))
            val shadowOffsetY = height * (0.06f + (0.05f * (1f - entry)))
            drawOval(
                color = Color(0xFF000000).copy(alpha = shadowAlpha),
                topLeft = Offset(
                    left + width * ((1f - shadowScaleX) / 2f) + width * 0.06f,
                    top + height - shadowOffsetY
                ),
                size = Size(width * shadowScaleX * 0.78f, height * 0.14f * shadowScaleY)
            )

            withTransform({
                translate(left, top)
                rotate(rotation, pivot = Offset(width / 2f, height / 2f))
                scale(scaleFactor, scaleFactor, pivot = Offset(width / 2f, height / 2f))
            }) {
                drawImage(
                    image = bitmap,
                    srcOffset = IntOffset.Zero,
                    srcSize = IntSize(bitmap.width, bitmap.height),
                    dstOffset = IntOffset.Zero,
                    dstSize = IntSize(width.roundToInt(), height.roundToInt())
                )
            }
        }

        // Desfase: el izquierdo aterriza primero; el derecho entra después.
        val leftEntry = FastOutSlowInEasing.transform((progress / 0.82f).coerceIn(0f, 1f))
        val rightEntry = FastOutSlowInEasing.transform(((progress - 0.16f) / 0.84f).coerceIn(0f, 1f))

        drawEarbud(
            bitmap = leftBitmap,
            width = leftWidth,
            height = leftHeight,
            x = size.width * 0.03f,
            y = size.height * 0.30f,
            entry = leftEntry,
            initialX = -size.width * 0.22f,
            initialY = -size.height * 0.58f,
            initialRotation = -34f,
            finalRotation = -10f,
            initialScale = 0.72f
        )
        drawEarbud(
            bitmap = rightBitmap,
            width = rightWidth,
            height = rightHeight,
            x = size.width * 0.50f,
            y = size.height * 0.24f,
            entry = rightEntry,
            initialX = size.width * 0.22f,
            initialY = size.height * 0.50f,
            initialRotation = 36f,
            finalRotation = 11f,
            initialScale = 0.70f
        )
    }
}
