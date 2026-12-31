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
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.onehora.connect.R
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Entrada cinematográfica de los AUT212 reales.
 *
 * Mantiene la proporción de los PNG originales, reserva un margen para el bounding box rotado
 * y utiliza filtrado de alta calidad al escalar. La animación termina en reposo y respeta
 * Reduce Motion; no modifica el estado ni el comportamiento Bluetooth.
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
                animationSpec = tween(
                    durationMillis = 1450,
                    easing = FastOutSlowInEasing
                )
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
        // Cada imagen se ajusta dentro de una caja segura sin deformar su relación de aspecto.
        val maxImageWidth = size.width * 0.42f
        val maxImageHeight = size.height * 0.66f

        fun fittedSize(bitmap: ImageBitmap): Size {
            val scale = min(
                maxImageWidth / bitmap.width.toFloat(),
                maxImageHeight / bitmap.height.toFloat()
            )
            return Size(bitmap.width * scale, bitmap.height * scale)
        }

        val leftSize = fittedSize(leftBitmap)
        val rightSize = fittedSize(rightBitmap)

        fun rotatedHalfBounds(width: Float, height: Float, rotation: Float): Size {
            val radians = Math.toRadians(rotation.toDouble())
            val c = abs(cos(radians)).toFloat()
            val s = abs(sin(radians)).toFloat()
            return Size(
                width = (width * c + height * s) / 2f,
                height = (height * c + width * s) / 2f
            )
        }

        fun drawEarbud(
            bitmap: ImageBitmap,
            imageSize: Size,
            center: Offset,
            entry: Float,
            travelX: Float,
            travelY: Float,
            initialRotation: Float,
            finalRotation: Float,
            initialScale: Float
        ) {
            val width = imageSize.width
            val height = imageSize.height
            val rotation = initialRotation + (finalRotation - initialRotation) * entry
            val scaleFactor = initialScale + (1f - initialScale) * entry
            val travel = 1f - entry
            val animatedCenter = Offset(
                x = center.x + travelX * travel,
                y = center.y + travelY * travel
            )

            // Sombra de contacto independiente: no se dibuja sobre los bordes del PNG.
            val shadowAlpha = 0.08f + 0.12f * entry
            drawOval(
                color = Color.Black.copy(alpha = shadowAlpha),
                topLeft = Offset(
                    animatedCenter.x - width * 0.34f,
                    animatedCenter.y + height * 0.34f
                ),
                size = Size(width * 0.68f, height * 0.10f)
            )

            withTransform({
                translate(
                    left = animatedCenter.x - width / 2f,
                    top = animatedCenter.y - height / 2f
                )
                rotate(
                    degrees = rotation,
                    pivot = Offset(width / 2f, height / 2f)
                )
                scale(
                    scaleX = scaleFactor,
                    scaleY = scaleFactor,
                    pivot = Offset(width / 2f, height / 2f)
                )
            }) {
                drawImage(
                    image = bitmap,
                    srcOffset = IntOffset.Zero,
                    srcSize = IntSize(bitmap.width, bitmap.height),
                    dstOffset = IntOffset.Zero,
                    dstSize = IntSize(width.roundToInt(), height.roundToInt()),
                    filterQuality = FilterQuality.High
                )
            }
        }

        // Desfase corto entre ambos aterrizajes, sin enviar los PNG fuera del área visible.
        val leftEntry = FastOutSlowInEasing.transform(
            (progress / 0.88f).coerceIn(0f, 1f)
        )
        val rightEntry = FastOutSlowInEasing.transform(
            ((progress - 0.12f) / 0.88f).coerceIn(0f, 1f)
        )

        val leftRotation = -5f
        val rightRotation = 5f
        // Reservamos el peor caso de la coreografía (20°) para que tampoco se recorte
        // ningún píxel durante la entrada, cuando la imagen aún está rotada.
        val leftBounds = rotatedHalfBounds(leftSize.width, leftSize.height, 20f)
        val rightBounds = rotatedHalfBounds(rightSize.width, rightSize.height, 20f)

        // Los centros se calculan con la extensión real tras rotar cada imagen.
        // Así el auricular derecho nunca queda cortado por el límite del Canvas.
        val horizontalMargin = size.width * 0.035f
        val leftCenterX = maxOf(
            size.width * 0.275f,
            leftBounds.width + horizontalMargin
        )
        val rightCenterX = minOf(
            size.width * 0.725f,
            size.width - rightBounds.width - horizontalMargin
        )
        val centerY = size.height * 0.49f

        drawEarbud(
            bitmap = leftBitmap,
            imageSize = leftSize,
            center = Offset(leftCenterX, centerY + size.height * 0.015f),
            entry = leftEntry,
            travelX = -size.width * 0.12f,
            travelY = -size.height * 0.22f,
            initialRotation = -19f,
            finalRotation = leftRotation,
            initialScale = 0.82f
        )
        drawEarbud(
            bitmap = rightBitmap,
            imageSize = rightSize,
            center = Offset(rightCenterX, centerY - size.height * 0.015f),
            entry = rightEntry,
            travelX = size.width * 0.12f,
            travelY = size.height * 0.20f,
            initialRotation = 20f,
            finalRotation = rightRotation,
            initialScale = 0.82f
        )
    }
}
