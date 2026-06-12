package com.tioben08.cue.presentation.routine.run

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import java.time.Duration

/**
 * Visualización del timer del paso como anillo que se vacía (design Cauce).
 *
 * - El anillo arranca completo (color primary) y disminuye su sweep angle
 *   conforme se gasta el tiempo.
 * - Al llegar a cero queda en 00:00 con cambio a tertiary (cambio visual
 *   sutil, FR-015). Sin sonido, sin auto-advance.
 * - En el centro: tiempo restante en MM:SS + label opcional debajo.
 */
@Composable
fun StepTimerRing(
    stepDuration: Duration,
    remaining: Duration,
    isExpired: Boolean,
    label: String? = null,
    size: Dp = 220.dp,
    modifier: Modifier = Modifier,
) {
    val total = stepDuration.toMillis().coerceAtLeast(1L)
    val left = remaining.toMillis().coerceAtLeast(0L)
    val fraction = left.toFloat() / total.toFloat()
    val sweep = 360f * fraction.coerceIn(0f, 1f)

    val activeColor = if (isExpired) MaterialTheme.colorScheme.tertiary
        else MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh

    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(size)) {
            val strokeWidthPx = 14.dp.toPx()
            val arcSize = Size(this.size.width - strokeWidthPx, this.size.height - strokeWidthPx)
            val topLeft = Offset(strokeWidthPx / 2, strokeWidthPx / 2)
            // Track
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidthPx, cap = StrokeCap.Round),
            )
            // Sweep activo
            if (sweep > 0f) {
                drawArc(
                    color = activeColor,
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidthPx, cap = StrokeCap.Round),
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = formatMmSs(remaining),
                style = MaterialTheme.typography.displaySmall,
                color = if (isExpired) MaterialTheme.colorScheme.tertiary
                    else MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Normal,
            )
            if (!label.isNullOrBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

private fun formatMmSs(d: Duration): String {
    val total = maxOf(0L, d.seconds)
    val minutes = total / 60
    val seconds = total % 60
    return "%02d:%02d".format(minutes, seconds)
}

// Silence import warning
@Suppress("unused") private val _refColor = Color.Unspecified
