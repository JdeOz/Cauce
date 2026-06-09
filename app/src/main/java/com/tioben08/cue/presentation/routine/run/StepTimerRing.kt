package com.tioben08.cue.presentation.routine.run

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import java.time.Duration

/**
 * Visualización del timer del paso como anillo que se vacía.
 *
 * - El anillo arranca completo (color primario) y disminuye su sweep angle
 *   conforme se gasta el tiempo.
 * - Al llegar a cero (`isExpired == true`) cambia a `colorScheme.tertiary`
 *   como cambio visual sutil (FR-015). Sin pulsos animados intrusivos —
 *   filosofía calmada.
 * - En el centro, el tiempo restante en formato `MM:SS`.
 *
 * Es deliberadamente simple: una sola Canvas, dos drawArc. Cualquier
 * decoración adicional (gradiente, sombras) se añade después si aporta.
 */
@Composable
fun StepTimerRing(
    stepDuration: Duration,
    remaining: Duration,
    isExpired: Boolean,
    modifier: Modifier = Modifier,
) {
    val total = stepDuration.toMillis().coerceAtLeast(1L)
    val left = remaining.toMillis().coerceAtLeast(0L)
    val fraction = left.toFloat() / total.toFloat()
    val sweep = 360f * fraction.coerceIn(0f, 1f)

    val activeColor =
        if (isExpired) MaterialTheme.colorScheme.tertiary
        else MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    Box(modifier = modifier.size(220.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(220.dp)) {
            val strokeWidthPx = 16.dp.toPx()
            val arcSize = Size(size.width - strokeWidthPx, size.height - strokeWidthPx)
            val topLeft = Offset(strokeWidthPx / 2, strokeWidthPx / 2)
            // Track de fondo (anillo completo apagado)
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidthPx),
            )
            // Anillo activo (lo que queda)
            drawArc(
                color = activeColor,
                startAngle = -90f,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidthPx),
            )
        }
        Text(
            text = formatMmSs(remaining),
            style = MaterialTheme.typography.displayMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

private fun formatMmSs(d: Duration): String {
    val total = maxOf(0L, d.seconds)
    val minutes = total / 60
    val seconds = total % 60
    return "%02d:%02d".format(minutes, seconds)
}
