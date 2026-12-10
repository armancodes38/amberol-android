package io.github.armancodes38.amberol.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Tactile iOS/macOS-style spring bounce on press.
 */
fun Modifier.iosBounceClick(
    pressedScale: Float = 0.90f,
    onClick: () -> Unit,
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "iosBounce",
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            onClick = onClick,
        )
}

@Composable
fun WaveformScrubber(
    seedKey: Long,
    progress: Float,
    onSeek: (Float) -> Unit,
    modifier: Modifier = Modifier,
    barCount: Int = 74,
) {
    // Smooth, refined Windows-Amberol-style fine hairline waveform
    val bars = remember(seedKey, barCount) {
        val rng = Random(seedKey xor 0x5A3C9E1FL)
        val raw = List(barCount) { i ->
            val pos = i.toFloat() / (barCount - 1).toFloat()
            val envelope = 0.25f + 0.75f * sin(Math.PI * pos).toFloat()
            val wave = 0.65f + 0.35f * sin(pos * 14.0 + (seedKey % 7)).toFloat()
            val detail = 0.42f + rng.nextFloat() * 0.58f
            (envelope * wave * detail).coerceIn(0.12f, 1.0f)
        }
        // Light 3-tap smoothing so bars flow organically like real audio peaks
        raw.indices.map { i ->
            val prev = raw.getOrElse(i - 1) { raw[i] }
            val next = raw.getOrElse(i + 1) { raw[i] }
            (prev * 0.22f + raw[i] * 0.56f + next * 0.22f).coerceIn(0.12f, 1.0f)
        }
    }

    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(progress) }
    val displayProgress = if (isDragging) dragFraction else progress.coerceIn(0f, 1f)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp)
            .pointerInput(seedKey) {
                detectTapGestures { offset ->
                    val frac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                    onSeek(frac)
                }
            }
            .pointerInput(seedKey) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        isDragging = true
                        dragFraction = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        dragFraction = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                    },
                    onDragEnd = {
                        isDragging = false
                        onSeek(dragFraction)
                    },
                    onDragCancel = {
                        isDragging = false
                    },
                )
            },
    ) {
        val totalWidth = size.width
        val totalHeight = size.height
        val slotWidth = totalWidth / barCount
        val barWidth = (slotWidth * 0.48f).coerceAtLeast(1.6.dp.toPx())
        val radius = CornerRadius(barWidth / 2f, barWidth / 2f)
        val centerY = totalHeight / 2f

        bars.forEachIndexed { index, amp ->
            val barCenterFraction = (index + 0.5f) / barCount
            val isPlayed = barCenterFraction <= displayProgress
            val barHeight = (totalHeight * 0.90f * amp).coerceAtLeast(3.dp.toPx())
            val left = index * slotWidth + (slotWidth - barWidth) / 2f
            val top = centerY - barHeight / 2f

            val color = if (isPlayed) {
                Color.White.copy(alpha = 0.95f)
            } else {
                Color.White.copy(alpha = 0.26f)
            }

            drawRoundRect(
                color = color,
                topLeft = Offset(left, top),
                size = Size(barWidth, barHeight),
                cornerRadius = radius,
            )
        }

        // Crisp subtle playhead hairline while scrubbing
        if (isDragging) {
            val headX = displayProgress * totalWidth
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(headX - 1.5.dp.toPx(), 2.dp.toPx()),
                size = Size(3.dp.toPx(), totalHeight - 4.dp.toPx()),
                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
            )
        }
    }
}

fun formatTimeMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return "%d:%02d".format(mins, secs)
}
