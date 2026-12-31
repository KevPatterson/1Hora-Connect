
package com.onehora.connect.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.onehora.connect.R
import kotlin.math.roundToInt

/**
 * A one-shot entrance for the genuine black AUT212 photograph.
 *
 * The source image also contains the charging case. The two earbud regions are independently
 * cropped and traced against their photographed contours; the case is never part of either
 * source region. No synthetic product geometry or network-loaded artwork is used.
 */
@Composable
internal fun AnimatedAut212EarbudsArtwork(modifier: Modifier = Modifier) {
    val reduceMotion = LocalReduceMotion.current
    // imageResource is itself composable; keep it in the composition rather than in remember{}.
    val bitmap = ImageBitmap.imageResource(id = R.drawable.aut212_product)
    val entrance = remember { Animatable(if (reduceMotion) 1f else 0f) }

    LaunchedEffect(reduceMotion) {
        if (reduceMotion) {
            entrance.snapTo(1f)
        } else if (entrance.value < 1f) {
            entrance.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 1560, easing = FastOutSlowInEasing)
            )
        }
    }

    val progress = entrance.value
    Canvas(
        modifier = modifier.semantics {
            contentDescription =
                "Dos auriculares 1Hora AUT212 negros, fotografiados por separado y sin el estuche."
        }
    ) {
        val sourceScaleX = bitmap.width / 720f
        val sourceScaleY = bitmap.height / 720f

        // Tight source windows around the original photographed earbuds.
        val leftSource = IntOffset(
            (180f * sourceScaleX).roundToInt(),
            (132f * sourceScaleY).roundToInt()
        )
        val leftSourceSize = IntSize(
            (166f * sourceScaleX).roundToInt(),
            (140f * sourceScaleY).roundToInt()
        )
        val rightSource = IntOffset(
            (366f * sourceScaleX).roundToInt(),
            (184f * sourceScaleY).roundToInt()
        )
        val rightSourceSize = IntSize(
            (158f * sourceScaleX).roundToInt(),
            (146f * sourceScaleY).roundToInt()
        )

        val leftWidth = size.width * 0.475f
        val leftHeight = leftWidth * 0.84f
        val rightWidth = size.width * 0.455f
        val rightHeight = rightWidth * 0.91f

        val leftPath = Path().apply {
            moveTo(leftWidth * 0.12f, leftHeight * 0.055f)
            cubicTo(
                leftWidth * 0.31f, -leftHeight * 0.018f,
                leftWidth * 0.64f, leftHeight * 0.018f,
                leftWidth * 0.82f, leftHeight * 0.19f
            )
            cubicTo(
                leftWidth * 0.99f, leftHeight * 0.35f,
                leftWidth * 1.015f, leftHeight * 0.58f,
                leftWidth * 0.89f, leftHeight * 0.77f
            )
            cubicTo(
                leftWidth * 0.76f, leftHeight * 0.96f,
                leftWidth * 0.50f, leftHeight * 1.015f,
                leftWidth * 0.30f, leftHeight * 0.90f
            )
            cubicTo(
                leftWidth * 0.12f, leftHeight * 0.80f,
                leftWidth * 0.025f, leftHeight * 0.61f,
                leftWidth * 0.012f, leftHeight * 0.42f
            )
            cubicTo(
                -leftWidth * 0.002f, leftHeight * 0.24f,
                leftWidth * 0.025f, leftHeight * 0.12f,
                leftWidth * 0.12f, leftHeight * 0.055f
            )
            close()
        }

        val rightPath = Path().apply {
            moveTo(rightWidth * 0.27f, rightHeight * 0.018f)
            cubicTo(
                rightWidth * 0.53f, -rightHeight * 0.012f,
                rightWidth * 0.83f, rightHeight * 0.12f,
                rightWidth * 0.96f, rightHeight * 0.34f
            )
            cubicTo(
                rightWidth * 1.02f, rightHeight * 0.52f,
                rightWidth * 0.92f, rightHeight * 0.75f,
                rightWidth * 0.75f, rightHeight * 0.90f
            )
            cubicTo(
                rightWidth * 0.58f, rightHeight * 1.02f,
                rightWidth * 0.36f, rightHeight * 0.99f,
                rightWidth * 0.21f, rightHeight * 0.84f
            )
            cubicTo(
                rightWidth * 0.07f, rightHeight * 0.70f,
                rightWidth * 0.006f, rightHeight * 0.52f,
                rightWidth * 0.035f, rightHeight * 0.34f
            )
            cubicTo(
                rightWidth * 0.065f, rightHeight * 0.16f,
                rightWidth * 0.15f, rightHeight * 0.055f,
                rightWidth * 0.27f, rightHeight * 0.018f
            )
            close()
        }

        fun drawEarbud(
            source: IntOffset,
            sourceSize: IntSize,
            width: Float,
            height: Float,
            x: Float,
            y: Float,
            entry: Float,
            initialX: Float,
            initialY: Float,
            initialRotation: Float,
            finalRotation: Float,
            initialScale: Float,
            silhouette: Path
        ) {
            val travel = 1f - entry
            val left = x + initialX * travel
            val top = y + initialY * travel
            val rotation = initialRotation + (finalRotation - initialRotation) * entry
            val scaleFactor = initialScale + (1f - initialScale) * entry

            drawOval(
                color = Color(0x26000000),
                topLeft = Offset(left + width * 0.15f, top + height * 0.82f),
                size = Size(width * 0.70f, height * 0.105f)
            )

            withTransform({
                translate(left, top)
                rotate(rotation, pivot = Offset(width / 2f, height / 2f))
                scale(scaleFactor, scaleFactor, pivot = Offset(width / 2f, height / 2f))
            }) {
                clipPath(silhouette) {
                    drawImage(
                        image = bitmap,
                        srcOffset = source,
                        srcSize = sourceSize,
                        dstOffset = IntOffset.Zero,
                        dstSize = IntSize(width.roundToInt(), height.roundToInt())
                    )
                }
            }
        }

        val leftEntry = FastOutSlowInEasing.transform((progress / 0.88f).coerceIn(0f, 1f))
        val rightEntry = FastOutSlowInEasing.transform(((progress - 0.12f) / 0.88f).coerceIn(0f, 1f))

        drawEarbud(
            source = leftSource,
            sourceSize = leftSourceSize,
            width = leftWidth,
            height = leftHeight,
            x = size.width * 0.035f,
            y = size.height * 0.285f,
            entry = leftEntry,
            initialX = -size.width * 0.19f,
            initialY = -size.height * 0.52f,
            initialRotation = -46f,
            finalRotation = -15f,
            initialScale = 0.64f,
            silhouette = leftPath
        )
        drawEarbud(
            source = rightSource,
            sourceSize = rightSourceSize,
            width = rightWidth,
            height = rightHeight,
            x = size.width * 0.515f,
            y = size.height * 0.255f,
            entry = rightEntry,
            initialX = size.width * 0.19f,
            initialY = size.height * 0.47f,
            initialRotation = 49f,
            finalRotation = 16f,
            initialScale = 0.62f,
            silhouette = rightPath
        )
    }
}
