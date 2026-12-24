package com.skyglass.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

@Composable
fun HourlyRainChart(
    probabilities: List<Float>,
    modifier: Modifier = Modifier
) {
    if (probabilities.size < 2) return
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(110.dp)
    ) {
        val w = size.width
        val h = size.height
        val stepX = w / (probabilities.size - 1)
        val points = probabilities.mapIndexed { idx, pct ->
            Offset(idx * stepX, h - (pct.coerceIn(0f, 100f) / 100f) * (h - 16f) - 8f)
        }
        val linePath = Path().apply {
            moveTo(points.first().x, points.first().y)
            for (i in 0 until points.lastIndex) {
                val p0 = points[i]
                val p1 = points[i + 1]
                val cx = (p0.x + p1.x) / 2f
                cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
            }
        }
        val fillPath = Path().apply {
            addPath(linePath)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(fillPath, brush = Brush.verticalGradient(colors = listOf(Color(0x6638BDF8), Color.Transparent)))
        drawPath(linePath, color = Color(0xFF7DD3FC), style = Stroke(width = 3.5f, cap = StrokeCap.Round))
    }
}
