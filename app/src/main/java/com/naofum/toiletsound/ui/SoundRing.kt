package com.naofum.toiletsound.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.naofum.toiletsound.R

private const val RIPPLE_CYCLE_MILLIS = 2_400L

/**
 * Circular playback indicator: a ring that drains as the 30 seconds pass, an inner disc with
 * animated water ripples and a large countdown while playing.
 */
@Composable
fun SoundRing(
    uiState: MainUiState,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val status = uiState.status
    val isPlaying = status == PlaybackStatus.PLAYING

    val description = when (status) {
        PlaybackStatus.IDLE -> stringResource(R.string.ring_idle_description)
        PlaybackStatus.PLAYING -> pluralStringResource(
            R.plurals.ring_remaining_description,
            uiState.remainingSeconds,
            uiState.remainingSeconds,
        )
        PlaybackStatus.ERROR -> stringResource(R.string.ring_error_description)
    }

    BoxWithConstraints(
        modifier = modifier
            .aspectRatio(1f)
            .clearAndSetSemantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        val countdownFontSize = (maxWidth.value * 0.25f).coerceIn(26f, 60f).sp
        val unitFontSize = (maxWidth.value * 0.075f).coerceIn(12f, 18f).sp

        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeWidth = size.minDimension * 0.042f
            val ringRadius = size.minDimension / 2f - strokeWidth / 2f
            val center = Offset(size.width / 2f, size.height / 2f)
            val gap = size.minDimension * 0.034f
            val discRadius = (ringRadius - strokeWidth / 2f - gap).coerceAtLeast(0f)

            // Track of the ring.
            drawCircle(
                color = colorScheme.surfaceContainerHighest,
                radius = ringRadius,
                center = center,
                style = Stroke(width = strokeWidth),
            )

            // Inner disc.
            drawCircle(
                color = if (status == PlaybackStatus.ERROR) {
                    colorScheme.errorContainer
                } else {
                    colorScheme.primaryContainer
                },
                radius = discRadius,
                center = center,
            )

            // Gentle ripples, driven by the playback clock so that they pause and stop with it.
            if (isPlaying && discRadius > 0f) {
                val discPath = Path().apply { addOval(Rect(center, discRadius)) }
                clipPath(discPath) {
                    val phases = floatArrayOf(
                        (uiState.elapsedMillis % RIPPLE_CYCLE_MILLIS) / RIPPLE_CYCLE_MILLIS.toFloat(),
                        ((uiState.elapsedMillis + RIPPLE_CYCLE_MILLIS / 2) % RIPPLE_CYCLE_MILLIS) /
                            RIPPLE_CYCLE_MILLIS.toFloat(),
                    )
                    for (phase in phases) {
                        drawCircle(
                            color = colorScheme.primary.copy(alpha = 0.22f * (1f - phase)),
                            radius = discRadius * (0.25f + 0.75f * phase),
                            center = center,
                            style = Stroke(width = size.minDimension * 0.006f),
                        )
                    }
                }
            }

            // Remaining time arc, draining clockwise from the top.
            if (isPlaying) {
                drawArc(
                    color = colorScheme.primary,
                    startAngle = -90f,
                    sweepAngle = 360f * uiState.remainingFraction,
                    useCenter = false,
                    topLeft = Offset(center.x - ringRadius, center.y - ringRadius),
                    size = Size(ringRadius * 2f, ringRadius * 2f),
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                )
            }
        }

        AnimatedContent(
            targetState = status,
            transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(160)) },
            label = "ringContent",
        ) { current ->
            when (current) {
                PlaybackStatus.IDLE -> Icon(
                    painter = painterResource(R.drawable.ic_waves),
                    contentDescription = null,
                    tint = colorScheme.onPrimaryContainer,
                    modifier = Modifier.fillMaxSize(0.40f),
                )

                PlaybackStatus.PLAYING -> CountdownLabel(
                    seconds = uiState.remainingSeconds,
                    numberSize = countdownFontSize,
                    unitSize = unitFontSize,
                )

                PlaybackStatus.ERROR -> Icon(
                    imageVector = Icons.Filled.Warning,
                    contentDescription = null,
                    tint = colorScheme.error,
                    modifier = Modifier.fillMaxSize(0.34f),
                )
            }
        }
    }
}

@Composable
private fun CountdownLabel(
    seconds: Int,
    numberSize: TextUnit,
    unitSize: TextUnit,
    modifier: Modifier = Modifier,
) {
    val color = MaterialTheme.colorScheme.onPrimaryContainer
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = seconds.toString(),
            color = color,
            fontSize = numberSize,
            lineHeight = numberSize,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.alignByBaseline(),
        )
        Spacer(Modifier.width((numberSize.value * 0.07f).dp))
        Text(
            text = stringResource(R.string.seconds_unit),
            color = color,
            fontSize = unitSize,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.alignByBaseline(),
        )
    }
}
