package io.github.armancodes38.amberol.ui.components

import android.content.Context
import android.media.AudioManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

fun readSystemMusicVolume(context: Context): Float {
    val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return 0.5f
    val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
    val cur = am.getStreamVolume(AudioManager.STREAM_MUSIC)
    return (cur.toFloat() / max.toFloat()).coerceIn(0f, 1f)
}

fun applySystemMusicVolume(context: Context, fraction: Float) {
    val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
    val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
    val targetIndex = (fraction.coerceIn(0f, 1f) * max).roundToInt().coerceIn(0, max)
    // flags = 0 keeps Android's default system volume overlay hidden so our iOS HUD shines cleanly
    am.setStreamVolume(AudioManager.STREAM_MUSIC, targetIndex, 0)
}

@Composable
fun IosVolumeHud(
    visible: Boolean,
    volumeFraction: Float,
    onVolumeDrag: (Float) -> Unit,
    onDragFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val animatedFill by animateFloatAsState(
        targetValue = volumeFraction.coerceIn(0f, 1f),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "iosVolFill",
    )

    AnimatedVisibility(
        visible = visible,
        enter = slideInHorizontally(
            initialOffsetX = { -it * 2 },
            animationSpec = spring(
                dampingRatio = 0.78f,
                stiffness = Spring.StiffnessMedium,
            ),
        ) + fadeIn(tween(150)),
        exit = slideOutHorizontally(
            targetOffsetX = { -it * 2 },
            animationSpec = tween(240),
        ) + fadeOut(tween(200)),
        modifier = modifier,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val pillShape = RoundedCornerShape(22.dp)
            Box(
                modifier = Modifier
                    .width(42.dp)
                    .height(176.dp)
                    .shadow(
                        elevation = 16.dp,
                        shape = pillShape,
                        ambientColor = Color.Black.copy(alpha = 0.45f),
                        spotColor = Color.Black.copy(alpha = 0.55f),
                    )
                    .clip(pillShape)
                    .background(Color.Black.copy(alpha = 0.36f))
                    .border(1.dp, Color.White.copy(alpha = 0.22f), pillShape)
                    .pointerInput(Unit) {
                        detectVerticalDragGestures(
                            onVerticalDrag = { change, dragAmount ->
                                change.consume()
                                val delta = -dragAmount / size.height.toFloat()
                                onVolumeDrag(delta)
                            },
                            onDragEnd = { onDragFinished() },
                            onDragCancel = { onDragFinished() },
                        )
                    },
            ) {
                // Smooth white fill rising from bottom (iOS Control Center style)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(animatedFill)
                        .align(Alignment.BottomCenter)
                        .background(Color.White.copy(alpha = 0.94f)),
                )

                // Dynamic speaker glyph at bottom of pill (auto-contrasts against fill)
                val icon = when {
                    animatedFill <= 0.01f -> Icons.AutoMirrored.Rounded.VolumeOff
                    animatedFill < 0.50f -> Icons.AutoMirrored.Rounded.VolumeDown
                    else -> Icons.AutoMirrored.Rounded.VolumeUp
                }
                val iconTint = if (animatedFill > 0.18f) {
                    Color(0xFF1A1715)
                } else {
                    Color.White.copy(alpha = 0.9f)
                }

                Icon(
                    imageVector = icon,
                    contentDescription = "Volume",
                    tint = iconTint,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 11.dp)
                        .size(18.dp),
                )
            }

            Spacer(Modifier.height(6.dp))

            Text(
                text = "${(animatedFill * 100f).roundToInt()}%",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White.copy(alpha = 0.85f),
            )
        }
    }
}
