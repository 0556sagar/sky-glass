package com.skyglass.app.ui.styles

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.LocalContext
import com.skyglass.app.domain.model.*
import com.skyglass.app.work.*
import kotlin.math.hypot

/** Launch animation: a glass droplet opens into the live weather screen. */
@Composable
fun Aperture() {
    var done by rememberSaveable { mutableStateOf(false) }
    if (done) return
    val t = remember { Animatable(0f) }
    LaunchedEffect(Unit) { t.animateTo(1f, tween(1100, easing = FastOutSlowInEasing)); done = true }
    Canvas(Modifier.fillMaxSize()) {
        val r = hypot(size.width, size.height) / 2 * t.value
        val cover = Path().apply {
            fillType = PathFillType.EvenOdd
            addRect(androidx.compose.ui.geometry.Rect(Offset.Zero, size))
            addOval(androidx.compose.ui.geometry.Rect(center, r))
        }
        drawPath(cover, Color(0xFF0B1230))
        drawCircle(Color.White.copy(alpha = 0.6f * (1 - t.value)), r + 8f, style = androidx.compose.ui.graphics.drawscope.Stroke(16f))
    }
}

/** Soft drifting clouds for the Classic UI; more clouds with more cloud cover. */
@Composable
fun DriftingClouds(cloudCover: Int) {
    val x by rememberInfiniteTransition(label = "sky").animateFloat(0f, 1f, infiniteRepeatable(tween(60000, easing = LinearEasing)), label = "x")
    Canvas(Modifier.fillMaxSize()) {
        repeat(2 + cloudCover / 15) { i ->
            val w = size.width * (0.5f + (i % 3) * 0.2f)
            val left = ((x + i * 0.37f) % 1f) * (size.width + w) - w
            drawOval(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.22f), Color.Transparent),
                Offset(left + w / 2, size.height * (0.06f + (i * 0.17f) % 0.6f)), w / 2),
                Offset(left, size.height * (0.06f + (i * 0.17f) % 0.6f) - w / 4), Size(w, w / 2))
        }
    }
}

/** Rotates the short way round, so 359 -> 1 does not spin back. */
@Composable
fun smoothAngle(target: Int): Float {
    var total by remember { mutableStateOf(target.toFloat()) }
    LaunchedEffect(target) { total += ((target - total) % 360f + 540f) % 360f - 180f }
    return animateFloatAsState(total, spring(stiffness = Spring.StiffnessLow), label = "compass").value
}

@Composable
fun QuakeWatch(p: UserPreferences, bundle: WeatherBundle?) {
    val context = LocalContext.current
    var quake by remember { mutableStateOf<Quake?>(null) }
    LaunchedEffect(p.quakeEnabled, bundle?.latitude, bundle?.longitude) {
        if (bundle == null) return@LaunchedEffect
        context.getSharedPreferences("quake", 0).edit()
            .putString("lat", bundle.latitude.toString()).putString("lon", bundle.longitude.toString()).apply()
        if (p.quakeEnabled) EarthquakeRepository.newQuake(context, p, bundle.latitude, bundle.longitude)?.let {
            quake = it
            EarthquakeAlert.play(context)
        }
    }
    quake?.let { q ->
        val close = { quake = null; EarthquakeAlert.stop() }
        AlertDialog(onDismissRequest = close, title = { Text("Earthquake M${q.magnitude} reported") },
            text = { Text("${q.place}\nIf you feel shaking: drop, cover, hold on.") },
            confirmButton = { TextButton(onClick = close) { Text("Stop alarm") } })
    }
}
