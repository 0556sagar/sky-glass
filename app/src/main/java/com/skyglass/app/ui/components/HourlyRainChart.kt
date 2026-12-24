package com.skyglass.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

@Composable
fun HourlyRainChart(
    probabilities: List<Float>,
    modifier: Modifier = Modifier
) {
    if (probabilities.isEmpty() || probabilities.size < 2) return
    val haptics = LocalHapticFeedback.current
    var scrubbedIndex by remember { mutableStateOf<Int?>(null) }

    fun indexForX(x: Float, width: Float): Int {
        if (width <= 0f) return 0
        val safeSize = if (probabilities.size >= 2) probabilities.size else 2
        val stepX = width / (safeSize - 1f)
        return (x / stepX).roundToInt().coerceIn(0, probabilities.lastIndex)
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(110.dp)
            .pointerInput(probabilities.size) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        val idx = indexForX(offset.x, size.width.toFloat())
                        if (idx != scrubbedIndex) {
                            scrubbedIndex = idx
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        val idx = indexForX(change.position.x, size.width.toFloat())
                        if (idx != scrubbedIndex) {
                            scrubbedIndex = idx
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    },
                    onDragEnd = { scrubbedIndex = null },
                    onDragCancel = { scrubbedIndex = null }
                )
            }
    ) {
        val w = size.width.coerceAtLeast(1f)
        val h = size.height.coerceAtLeast(1f)
        val safeSize = max(probabilities.size, 2)
        val stepX = w / (safeSize - 1f)
        val points = probabilities.mapIndexed { idx, pct ->
            Offset(idx * stepX, h - (pct.coerceIn(0f, 100f) / 100f) * (h - 16f) - 8f)
        }
        val linePath = Path().apply {
            if (points.isNotEmpty()) moveTo(points.first().x, points.first().y)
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
        scrubbedIndex?.let { idx ->
            val p = points[idx]
            drawLine(
                color = Color(0x88FFFFFF),
                start = Offset(p.x, 0f),
                end = Offset(p.x, h),
                strokeWidth = 2f
            )
            drawCircle(
                color = Color.White,
                radius = 7f,
                center = p
            )
            drawCircle(
                color = Color(0xFF38BDF8),
                radius = 4f,
                center = p
            )
        }
    }
}
