package com.onehora.connect.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.onehora.connect.R
import kotlin.math.roundToInt

/**
 * One-shot product entrance built from the genuine black AUT212 product photograph.
 *
 * The source photograph contains the charging case as well as both earbuds. Each earbud is
 * drawn from its own source rectangle and clipped to its photographed silhouette, so the case
 * never appears in this hero. The asset stays local; no network permission or remote image
 * loading is introduced.
 */
@Composable
internal fun AnimatedAut212EarbudsArtwork(modifier: Modifier = Modifier) {
    val reduceMotion = LocalReduceMotion.current
    val bitmap = remember { ImageBitmap.imageResource(id = R.drawable.aut212_product) }
    val entrance = remember { Animatable(if (reduceMotion) 1f else 0f) }

    LaunchedEffect(reduceMotion) {
        if (reduceMotion) {
            entrance.snapTo(1f)
        } else if (entrance.value < 1f) {
            entrance.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 1120, easing = FastOutSlowInEasing)
            )
        }
    }

    val progress = entrance.value
    Canvas(
        modifier = modifier.semantics {
            contentDescription =
                "Dos auriculares 1Hora AUT212 negros, mostrados por separado y sin el estuche de carga."
        }
    ) {
        val sourceScaleX = bitmap.width / 720f
        val sourceScaleY = bitmap.height / 720f

        val leftSource = IntOffset(
            (154f * sourceScaleX).roundToInt(),
            (112f * sourceScaleY).roundToInt()
        )
        val leftSourceSize = IntSize(
            (202f * sourceScaleX).roundToInt(),
            (166f * sourceScaleY).roundToInt()
        )
        val rightSource = IntOffset(
            (352f * sourceScaleX).roundToInt(),
            (178f * sourceScaleY).roundToInt()
        )
        val rightSourceSize = IntSize(
            (210f * sourceScaleX).roundToInt(),
            (178f * sourceScaleY).roundToInt()
        )

        val budWidth = size.width * 0.39f
        val budHeight = size.height * 0.78f
        val leftFinalX = size.width * 0.095f
        val rightFinalX = size.width * 0.515f
        val leftFinalY = size.height * 0.105f
        val rightFinalY = size.height * 0.13f

        fun drawBud(
            source: IntOffset,
            sourceSize: IntSize,
            x: Float,
            y: Float,
            startOffsetX: Float,
            startOffsetY: Float,
            startRotation: Float,
            finalRotation: Float,
            startScale: Float,
            silhouette: Path
        ) {
            val offsetX = startOffsetX * (1f - progress)
            val offsetY = startOffsetY * (1f - progress)
            val rotation = startRotation + (finalRotation - startRotation) * progress
            val scaleFactor = startScale + (1f - startScale) * progress
            val left = x + offsetX
            val top = y + offsetY

            drawOval(
                color = androidx.compose.ui.graphics.Color(0x16000000),
                topLeft = Offset(left + budWidth * 0.16f, top + budHeight * 0.82f),
                size = Size(budWidth * 0.68f, budHeight * 0.10f)
            )

            withTransform({
                translate(left, top)
                rotate(rotation, pivot = Offset(budWidth / 2f, budHeight / 2f))
                scale(scaleFactor, scaleFactor, pivot = Offset(budWidth / 2f, budHeight / 2f))
            }) {
                clipPath(silhouette) {
                    drawImage(
                        image = bitmap,
                        srcOffset = source,
                        srcSize = sourceSize,
                        dstOffset = IntOffset.Zero,
                        dstSize = IntSize(budWidth.roundToInt(), budHeight.roundToInt())
                    )
                }
            }
        }

        val leftPath = Path().apply {
            moveTo(budWidth * 0.16f, budHeight * 0.07f)
            cubicTo(
                budWidth * 0.34f, -budHeight * 0.015f,
                budWidth * 0.68f, budHeight * 0.045f,
                budWidth * 0.84f, budHeight * 0.27f
            )
            cubicTo(
                budWidth * 1.01f, budHeight * 0.48f,
                budWidth * 0.94f, budHeight * 0.76f,
                budWidth * 0.73f, budHeight * 0.91f
            )
            cubicTo(
                budWidth * 0.54f, budHeight * 1.02f,
                budWidth * 0.25f, budHeight * 0.90f,
                budWidth * 0.11f, budHeight * 0.70f
            )
            cubicTo(
                -budWidth * 0.015f, budHeight * 0.51f,
                budWidth * 0.015f, budHeight * 0.23f,
                budWidth * 0.16f, budHeight * 0.07f
            )
            close()
        }

        val rightPath = Path().apply {
            moveTo(budWidth * 0.23f, budHeight * 0.035f)
            cubicTo(
                budWidth * 0.48f, -budHeight * 0.015f,
                budWidth * 0.82f, budHeight * 0.12f,
                budWidth * 0.92f, budHeight * 0.37f
            )
            cubicTo(
                budWidth * 1.01f, budHeight * 0.63f,
                budWidth * 0.81f, budHeight * 0.91f,
                budWidth * 0.58f, budHeight * 0.96f
            )
            cubicTo(
                budWidth * 0.41f, budHeight * 0.98f,
                budWidth * 0.28f, budHeight * 0.82f,
                budWidth * 0.22f, budHeight * 0.68f
            )
            cubicTo(
                budWidth * 0.08f, budHeight * 0.65f,
                budWidth * 0.015f, budHeight * 0.51f,
                budWidth * 0.07f, budHeight * 0.36f
            )
            cubicTo(
                budWidth * 0.10f, budHeight * 0.19f,
                budWidth * 0.14f, budHeight * 0.08f,
                budWidth * 0.23f, budHeight * 0.035f
            )
            close()
        }

        drawBud(
            source = leftSource,
            sourceSize = leftSourceSize,
            x = leftFinalX,
            y = leftFinalY,
            startOffsetX = -size.width * 0.12f,
            startOffsetY = -size.height * 0.24f,
            startRotation = -34f,
            finalRotation = -13f,
            startScale = 0.78f,
            silhouette = leftPath
        )
        drawBud(
            source = rightSource,
            sourceSize = rightSourceSize,
            x = rightFinalX,
            y = rightFinalY,
            startOffsetX = size.width * 0.12f,
            startOffsetY = size.height * 0.22f,
            startRotation = 37f,
            finalRotation = 13f,
            startScale = 0.76f,
            silhouette = rightPath
        )
    }
}
