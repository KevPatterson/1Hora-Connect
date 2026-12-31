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
import kotlin.math.sin
import kotlin.math.roundToInt

/**
 * Ilustración animada de los dos AUT212 originales.
 *
 * Los PNG conservan su relación de aspecto y se dibujan dentro de un área segura calculada
 * usando el bounding box rotado. Los desplazamientos iniciales también se limitan al espacio
 * disponible, de modo que ningún fotograma se salga del Canvas, incluso en pantallas estrechas.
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
        // El tamaño queda limitado tanto por anchura como por altura: evita que se solapen
        // y deja espacio suficiente para las rotaciones y el movimiento de entrada.
        val maxImageWidth = size.width * 0.38f
        val maxImageHeight = size.height * 0.42f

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

            // Sombra de contacto separada del PNG para no crear halos alrededor del producto.
            drawOval(
                color = Color.Black.copy(alpha = 0.08f + 0.10f * entry),
                topLeft = Offset(
                    animatedCenter.x - width * 0.31f,
                    animatedCenter.y + height * 0.34f
                ),
                size = Size(width * 0.62f, height * 0.09f)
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

        // El auricular izquierdo aterriza primero; el derecho lo sigue con un pequeño desfase.
        val leftEntry = FastOutSlowInEasing.transform(
            (progress / 0.88f).coerceIn(0f, 1f)
        )
        val rightEntry = FastOutSlowInEasing.transform(
            ((progress - 0.12f) / 0.88f).coerceIn(0f, 1f)
        )

        // Se usa el ángulo máximo de toda la animación, no solo el ángulo final.
        val leftBounds = rotatedHalfBounds(leftSize.width, leftSize.height, 20f)
        val rightBounds = rotatedHalfBounds(rightSize.width, rightSize.height, 20f)
        val horizontalMargin = size.width * 0.035f
        val verticalMargin = size.height * 0.04f

        val leftCenterX = maxOf(
            size.width * 0.27f,
            leftBounds.width + horizontalMargin
        )
        val rightCenterX = minOf(
            size.width * 0.73f,
            size.width - rightBounds.width - horizontalMargin
        )
        val centerY = size.height * 0.50f

        // El desplazamiento inicial se limita al espacio libre real en cada eje.
        val leftTravelX = safeEarbudTravel(
            requested = size.width * 0.045f,
            available = leftCenterX - leftBounds.width - horizontalMargin
        )
        val rightTravelX = safeEarbudTravel(
            requested = size.width * 0.045f,
            available = size.width - rightCenterX - rightBounds.width - horizontalMargin
        )
        val leftTravelY = safeEarbudTravel(
            requested = size.height * 0.08f,
            available = centerY - leftBounds.height - verticalMargin
        )
        val rightTravelY = safeEarbudTravel(
            requested = size.height * 0.08f,
            available = size.height - centerY - rightBounds.height - verticalMargin
        )

        drawEarbud(
            bitmap = leftBitmap,
            imageSize = leftSize,
            center = Offset(leftCenterX, centerY + size.height * 0.01f),
            entry = leftEntry,
            travelX = -leftTravelX,
            travelY = -leftTravelY,
            initialRotation = -19f,
            finalRotation = -5f,
            initialScale = 0.82f
        )
        drawEarbud(
            bitmap = rightBitmap,
            imageSize = rightSize,
            center = Offset(rightCenterX, centerY - size.height * 0.01f),
            entry = rightEntry,
            travelX = rightTravelX,
            travelY = rightTravelY,
            initialRotation = 20f,
            finalRotation = 5f,
            initialScale = 0.82f
        )
    }
}

/**
 * Limita un desplazamiento solicitado al espacio libre disponible.
 * Devuelve siempre un valor no negativo; el sentido se aplica al llamar al dibujo.
 */
internal fun safeEarbudTravel(requested: Float, available: Float): Float =
    min(abs(requested), available.coerceAtLeast(0f))
