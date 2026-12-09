package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun SpeakingWaveformBar(
    isSpeaking: Boolean,
    barColor: Color,
    modifier: Modifier = Modifier,
    barCount: Int = 7
) {
    val transition = rememberInfiniteTransition(label = "tts_waveform")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "waveform_phase"
    )

    val amplitude by animateFloatAsState(
        targetValue = if (isSpeaking) 1f else 0.18f,
        animationSpec = spring(),
        label = "waveform_amp"
    )

    Canvas(modifier = modifier) {
        val gap = size.width * 0.06f
        val totalGap = gap * (barCount - 1)
        val barWidth = ((size.width - totalGap) / barCount).coerceAtLeast(2.dp.toPx())
        val centerY = size.height / 2f

        for (i in 0 until barCount) {
            val wave = if (isSpeaking) {
                0.35f + 0.65f * ((sin(phase + i * 0.85f) + 1f) / 2f)
            } else {
                val centerBias = 1f - (kotlin.math.abs(i - (barCount - 1) / 2f) / barCount)
                0.22f + 0.25f * centerBias
            }
            val barHeight = (size.height * wave * amplitude).coerceAtLeast(4.dp.toPx())
            val x = i * (barWidth + gap)
            drawRoundRect(
                color = barColor,
                topLeft = Offset(x, centerY - barHeight / 2f),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}

@Composable
fun ListeningMicOrb(
    isListening: Boolean,
    isProcessing: Boolean,
    rmsLevel: Float,
    enabled: Boolean,
    contentDescriptionText: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    orbSize: Dp = 88.dp
) {
    val smoothedRms by animateFloatAsState(
        targetValue = if (isListening) rmsLevel.coerceIn(0f, 1f) else 0f,
        animationSpec = tween(durationMillis = 90),
        label = "rms_level"
    )

    val pulseTransition = rememberInfiniteTransition(label = "mic_pulse")
    val idlePulse by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "idle_pulse"
    )

    val primaryColor = MaterialTheme.colorScheme.secondary
    val activeColor = MaterialTheme.colorScheme.primary
    val disabledColor = MaterialTheme.colorScheme.surfaceVariant
    val onOrbColor = when {
        !enabled -> MaterialTheme.colorScheme.onSurfaceVariant
        isListening -> MaterialTheme.colorScheme.onPrimary
        else -> MaterialTheme.colorScheme.onSecondary
    }

    val ringColor = if (isListening) activeColor else primaryColor
    val orbScale by animateFloatAsState(
        targetValue = if (isListening) 1.0f + smoothedRms * 0.1f else 1.0f,
        animationSpec = spring(),
        label = "orb_scale"
    )

    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .size(orbSize + 52.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val maxRadius = size.minDimension / 2f
            val baseRadius = orbSize.toPx() / 2f

            if (isListening || isProcessing) {
                val outerExpand = baseRadius + (maxRadius - baseRadius) * (0.35f + 0.65f * smoothedRms)
                val innerExpand = baseRadius + (maxRadius - baseRadius) * (0.2f + 0.45f * idlePulse)

                drawCircle(
                    color = ringColor.copy(alpha = 0.14f + 0.14f * smoothedRms),
                    radius = outerExpand
                )
                drawCircle(
                    color = ringColor.copy(alpha = 0.24f),
                    radius = innerExpand
                )
            } else if (enabled) {
                drawCircle(
                    color = ringColor.copy(alpha = 0.08f + 0.06f * idlePulse),
                    radius = baseRadius + 14.dp.toPx() * idlePulse
                )
            }
        }

        val bgBrush = when {
            !enabled -> Brush.linearGradient(listOf(disabledColor, disabledColor))
            isListening -> Brush.linearGradient(
                listOf(activeColor, activeColor.copy(alpha = 0.85f))
            )
            else -> Brush.linearGradient(
                listOf(primaryColor, MaterialTheme.colorScheme.tertiary)
            )
        }

        Box(
            modifier = Modifier
                .size(orbSize)
                .scale(orbScale)
                .clip(CircleShape)
                .background(bgBrush)
                .clickable(
                    enabled = enabled,
                    role = Role.Button,
                    interactionSource = interactionSource,
                    indication = ripple(bounded = true),
                    onClick = onClick
                )
                .testTag("mic_toggle_button")
                .semantics { contentDescription = contentDescriptionText },
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = when {
                        isListening -> Icons.Rounded.Stop
                        isProcessing -> Icons.Rounded.GraphicEq
                        else -> Icons.Rounded.Mic
                    },
                    contentDescription = null,
                    tint = onOrbColor,
                    modifier = Modifier.size(36.dp)
                )
            }
        }
    }
}
