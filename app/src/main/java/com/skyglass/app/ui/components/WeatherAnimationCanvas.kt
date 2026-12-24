package com.skyglass.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

private data class Particle(var x: Float, var y: Float, val speed: Float, val size: Float, val alpha: Float)
private data class Ripple(val center: Offset, var radius: Float, var alpha: Float)

@Composable
fun WeatherAnimationCanvas(
    weatherCode: Int,
    isDay: Boolean,
    oledBlackMode: Boolean,
    windSpeedKmh: Float,
    windDirectionDeg: Float,
    dustLevel: Float,
    kpIndex: Float,
    particlesEnabled: Boolean,
    batterySaver: Boolean,
    modifier: Modifier = Modifier
) {
    val frameDelayMs = if (batterySaver) 42L else 16L
    var tick by remember { mutableFloatStateOf(0f) }
    val particles = remember {
        List(75) { Particle(Random.nextFloat(), Random.nextFloat(), 0.4f + Random.nextFloat() * 1.2f, 1.5f + Random.nextFloat() * 3f, 0.25f + Random.nextFloat() * 0.55f) }
    }
    val ripples = remember { mutableStateListOf<Ripple>() }

    // Animated particle/ripple loop. LaunchedEffect auto-cancels when
    // particlesEnabled or batterySaver changes, preventing memory leaks
    // on rotation/config-change.
    LaunchedEffect(particlesEnabled, batterySaver) {
        while (true) {
            tick += 0.016f
            ripples.forEach {
                it.radius += 9f
                it.alpha -= 0.025f
            }
            ripples.removeAll { it.alpha <= 0f }
            delay(frameDelayMs)
        }
    }

    val isRain = weatherCode in 51..67 || weatherCode in 80..82 || weatherCode in 95..99
    val isStorm = weatherCode in 95..99
    val isSnow = weatherCode in 71..77 || weatherCode in 85..86
    val isDust = dustLevel > 80f

    val skyColors = when {
        !isDay && oledBlackMode -> listOf(Color.Black, Color(0xFF04070D), Color.Black)
        !isDay -> listOf(Color(0xFF0B132B), Color(0xFF1C2541), Color(0xFF0F172A))
        isStorm -> listOf(Color(0xFF1F2937), Color(0xFF374151), Color(0xFF111827))
        isRain -> listOf(Color(0xFF2C3E50), Color(0xFF4CA1AF), Color(0xFF1E293B))
        isDust -> listOf(Color(0xFF78350F), Color(0xFFB45309), Color(0xFF451A03))
        else -> listOf(Color(0xFF0EA5E9), Color(0xFF38BDF8), Color(0xFF0284C7))
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    ripples.add(Ripple(offset, 12f, 0.7f))
                }
            }
    ) {
        drawRect(Brush.verticalGradient(skyColors))
        val w = size.width
        val h = size.height

        if (!isDay && kpIndex >= 5f) {
            val auroraPath = Path().apply {
                moveTo(0f, h * 0.22f)
                cubicTo(w * 0.3f, h * (0.15f + 0.04f * sin(tick)), w * 0.7f, h * (0.28f + 0.04f * cos(tick)), w, h * 0.18f)
            }
            drawPath(auroraPath, brush = Brush.horizontalGradient(listOf(Color(0x4410B981), Color(0x558B5CF6), Color(0x3310B981))), style = Stroke(width = 70f, cap = StrokeCap.Round))
        }

        val orbCenter = Offset(w * 0.78f, h * 0.16f)
        if (isDay && !isRain) {
            drawCircle(brush = Brush.radialGradient(colors = listOf(Color(0x99FDE047), Color(0x22F59E0B), Color.Transparent), center = orbCenter, radius = 220f), radius = 220f, center = orbCenter)
        } else if (!isDay) {
            drawCircle(Color(0xFFE2E8F0).copy(alpha = 0.9f), radius = 34f, center = orbCenter)
        }

        if (particlesEnabled && windSpeedKmh > 2f) {
            val angleRad = Math.toRadians(windDirectionDeg.toDouble())
            val drift = (tick * windSpeedKmh * 1.4f) % w
            repeat(4) { idx ->
                val yBase = h * (0.18f + idx * 0.18f)
                val path = Path().apply {
                    val startX = (drift + idx * 140f) % (w + 200f) - 100f
                    moveTo(startX, yBase)
                    quadraticTo(startX + 90f, yBase - 18f * cos(angleRad).toFloat(), startX + 180f, yBase)
                }
                drawPath(path, Color.White.copy(alpha = 0.12f), style = Stroke(width = 2.5f, cap = StrokeCap.Round))
            }
        }

        if (particlesEnabled && (isRain || isSnow || isDust)) {
            particles.forEach { p ->
                val py = ((p.y + tick * p.speed * (if (isRain) 0.85f else 0.12f)) % 1f) * h
                var px = ((p.x + tick * 0.08f * p.speed) % 1f) * w
                ripples.forEach { r ->
                    val dist = hypot(px - r.center.x, py - r.center.y)
                    if (dist < r.radius + 40f && dist > r.radius - 20f) {
                        px += if (px > r.center.x) 18f else -18f
                    }
                }
                when {
                    isRain -> drawLine(Color(0xFFBAE6FD).copy(alpha = p.alpha), Offset(px, py), Offset(px - 6f, py + 24f), strokeWidth = 2f)
                    isSnow -> drawCircle(Color.White.copy(alpha = p.alpha), radius = p.size * 1.4f, center = Offset(px, py))
                    isDust -> drawCircle(Color(0xFFFCD34D).copy(alpha = p.alpha * 0.55f), radius = p.size, center = Offset(px, py))
                }
            }
        }

        ripples.forEach { r ->
            drawCircle(Color.White.copy(alpha = r.alpha), radius = r.radius, center = r.center, style = Stroke(width = 2.5f))
        }
    }
}
