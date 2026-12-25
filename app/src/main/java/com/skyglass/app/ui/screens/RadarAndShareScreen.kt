package com.skyglass.app.ui.screens

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.FileProvider
import com.skyglass.app.domain.model.UserPreferences
import com.skyglass.app.domain.model.WeatherBundle
import com.skyglass.app.utils.SkyGlassFormatters
import java.io.File
import java.io.FileOutputStream
import kotlin.math.roundToInt

enum class RadarLayer(val label: String, val windyOverlay: String) {
    RAIN("Rain Radar", "rain"),
    WIND("Wind", "wind"),
    TEMP("Temperature", "temp"),
    CLOUDS("Clouds", "clouds")
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun LiveRadarScreen(
    latitude: Double,
    longitude: Double,
    locationName: String,
    isOffline: Boolean,
    onBack: () -> Unit
) {
    var selectedLayer by remember { mutableStateOf(RadarLayer.RAIN) }
    var reloadTrigger by remember { mutableIntStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF090E24))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White)
                }
                Column {
                    Text(
                        text = "Live Weather Radar",
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = locationName,
                        color = Color.White.copy(alpha = 0.7f),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
            IconButton(onClick = { reloadTrigger++ }) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Reload Radar", tint = Color.White)
            }
        }

        // Layer Selector Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            RadarLayer.entries.forEach { layer ->
                FilterChip(
                    selected = selectedLayer == layer,
                    onClick = { selectedLayer = layer },
                    label = { Text(layer.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Color(0xFF38BDF8),
                        selectedLabelColor = Color.Black,
                        labelColor = Color.White
                    )
                )
            }
        }

        // Offline Guard or Interactive WebView Radar
        if (isOffline) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color.White.copy(alpha = 0.1f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f))
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Radar Offline",
                            color = Color.White,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Connect to the internet to load live animated precipitation and wind tiles.",
                            color = Color.White.copy(alpha = 0.75f)
                        )
                    }
                }
            }
        } else {
            val embedUrl = remember(latitude, longitude, selectedLayer, reloadTrigger) {
                "https://embed.windy.com/embed2.html?lat=$latitude&lon=$longitude&zoom=7&level=surface&overlay=${selectedLayer.windyOverlay}&product=ecmwf&menu=&message=true&marker=true&calendar=now&pressure=&type=map&location=coordinates&detail=&metricWind=km%2Fh&metricTemp=%C2%B0C&radarRange=-1"
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp)
                    .clip(RoundedCornerShape(24.dp))
            ) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        WebView(ctx).apply {
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.cacheMode = WebSettings.LOAD_DEFAULT
                            webViewClient = WebViewClient()
                            loadUrl(embedUrl)
                        }
                    },
                    update = { webView ->
                        if (webView.url != embedUrl) {
                            webView.loadUrl(embedUrl)
                        }
                    }
                )
            }
        }
    }
}

object WeatherShareHelper {

    /**
     * Group J (#94): Renders a crisp glassmorphic weather card Bitmap and shares via Android Share Sheet
     */
    fun shareWeatherCard(
        context: Context,
        bundle: WeatherBundle,
        prefs: UserPreferences
    ) {
        val width = 1080
        val height = 620
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Sky Gradient Background
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                intArrayOf(0xFF0284C7.toInt(), 0xFF1E3A8A.toInt(), 0xFF0F172A.toInt()),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(RectF(0f, 0f, width.toFloat(), height.toFloat()), 48f, 48f, bgPaint)

        // Glass Card Overlay
        val glassPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x24FFFFFF
        }
        canvas.drawRoundRect(RectF(40f, 40f, width - 40f, height - 40f), 36f, 36f, glassPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            textSize = 46f
            isFakeBoldText = true
        }
        val tempPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            textSize = 148f
            isFakeBoldText = true
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xE6FFFFFF.toInt()
            textSize = 36f
        }
        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF7DD3FC.toInt()
            textSize = 30f
            isFakeBoldText = true
        }

        val tempStr = SkyGlassFormatters.formatTemp(bundle.current.tempC, prefs.tempUnit, includeSymbol = true)
        val condStr = SkyGlassFormatters.getWmoCondition(bundle.current.weatherCode, prefs.language)
        val aqiInfo = SkyGlassFormatters.getAqiVisualInfo(bundle.airQuality, prefs.aqiStandard)

        canvas.drawText(bundle.locationName, 84f, 125f, titlePaint)
        canvas.drawText(tempStr, 84f, 295f, tempPaint)
        canvas.drawText(condStr, 84f, 370f, subPaint)
        canvas.drawText(
            "Humidity ${bundle.current.humidityPercent}%  •  Wind ${bundle.current.windSpeedKmh.roundToInt()} km/h  •  AQI ${aqiInfo.value} (${aqiInfo.category})",
            84f,
            450f,
            subPaint
        )
        canvas.drawText("Sky Glass • Android Weather Intelligence", 84f, 535f, badgePaint)

        runCatching {
            val cacheDir = File(context.cacheDir, "shared_weather").apply { mkdirs() }
            val imageFile = File(cacheDir, "sky_glass_card.png")
            FileOutputStream(imageFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", imageFile)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Share weather card"))
        }
    }
}
