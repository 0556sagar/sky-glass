package com.skyglass.app.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.skyglass.app.data.local.SettingsBackupHelper
import com.skyglass.app.data.local.SkyGlassPreferencesStore
import com.skyglass.app.domain.engine.SkyIntelligenceReport
import com.skyglass.app.domain.model.*
import com.skyglass.app.ui.components.tr
import com.skyglass.app.utils.SkyGlassFormatters
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
private fun InfoRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(tr(label), color = Color.White.copy(alpha = 0.7f), fontSize = 13.sp, modifier = Modifier.weight(1f))
        Text(value, color = Color.White, fontSize = 13.sp, modifier = Modifier.weight(1.3f))
    }
}

@Composable
private fun Title(text: String) {
    Text(tr(text), color = Color.White, fontWeight = FontWeight.Bold)
}

@Composable
fun CurrentDetailsCard(bundle: WeatherBundle, prefs: UserPreferences) {
    val c = bundle.current
    fun temp(v: Double) = SkyGlassFormatters.formatTemp(v, prefs.tempUnit)
    fun pressure(v: Double) = SkyGlassFormatters.formatPressure(v, prefs.pressureUnit)
    val trend = when {
        c.pressureTrend3h > 1.0 -> "↑ Rising"
        c.pressureTrend3h < -1.0 -> "↓ Falling"
        else -> "→ Steady"
    }
    GlassContainer {
        Title("Current Details")
        InfoRow("Feels like", "${temp(c.feelsLikeC)} • " +
            SkyGlassFormatters.getFeelsLikeReason(c.tempC, c.feelsLikeC, c.humidityPercent, c.windSpeedKmh))
        c.yesterdayTempC?.let { y ->
            val diff = c.tempC - y
            val degrees = abs(if (prefs.tempUnit == TempUnit.FAHRENHEIT) diff * 1.8 else diff).roundToInt()
            val text = if (degrees == 0) "Same as yesterday"
                else "${if (diff > 0) "Warmer" else "Cooler"} than yesterday by $degrees°"
            InfoRow("Yesterday", text)
        }
        InfoRow("Humidity", "${c.humidityPercent}%")
        InfoRow("Wind", SkyGlassFormatters.formatWind(c.windSpeedKmh, prefs.windUnit))
        InfoRow("Pressure", "${pressure(c.pressureHpa)} $trend (3h)")
        InfoRow("Surface pressure", pressure(c.surfacePressureHpa))
        InfoRow("UV index", "${c.uvIndex.roundToInt()}")
        InfoRow("Visibility", "${c.visibilityKm.roundToInt()} km")
        InfoRow("Dew point", temp(c.dewPointC))
        InfoRow("Cloud cover", "${c.cloudCoverPercent}%")
        InfoRow("Precipitation", "${c.precipMm} mm")
        InfoRow("Elevation", "${bundle.elevationMeters.roundToInt()} m ASL")
    }
}

@Composable
fun SkyDetailsCard(bundle: WeatherBundle, report: SkyIntelligenceReport, prefs: UserPreferences) {
    val today = bundle.daily.firstOrNull()
    val format = SimpleDateFormat(if (prefs.use24Hour) "HH:mm" else "h:mm a", Locale.getDefault())
    fun time(raw: String?) = raw?.toLongOrNull()?.let { format.format(Date(it * 1000L)) } ?: "--"
    val daylight = today?.daylightSeconds?.toInt() ?: 0
    GlassContainer {
        Title("Sky Details")
        InfoRow("Sunrise / Sunset", "${time(today?.sunriseIso)} / ${time(today?.sunsetIso)}")
        InfoRow("Daylight", "${daylight / 3600}h ${daylight % 3600 / 60}m")
        InfoRow("Morning golden hour", report.morningGoldenHour)
        InfoRow("Evening golden hour", report.eveningGoldenHour)
        InfoRow("Morning blue hour", report.morningBlueHour)
        InfoRow("Evening blue hour", report.eveningBlueHour)
        InfoRow("Moon phase", if (prefs.language == AppLanguage.HINDI) report.moonPhaseNameHi else report.moonPhaseName)
        InfoRow("Illumination", "${report.moonIlluminationPercent}%")
        InfoRow("Next full moon", report.nextFullMoonDate)
        InfoRow("Next new moon", report.nextNewMoonDate)
        InfoRow("Stargazing", "${report.stargazingScore}/100 • ${report.stargazingLabel}")
        InfoRow("Dark sky window", report.darkSkyWindow)
        InfoRow("Milky Way", if (report.milkyWayVisible) "Likely visible" else "Unlikely")
        InfoRow("Solunar activity", report.solunarRating)
        InfoRow("Meteor shower", report.activeMeteorShower)
    }
}

@Composable
fun LifestyleCard(bundle: WeatherBundle, prefs: UserPreferences) {
    val c = bundle.current
    val rain = bundle.hourly.take(6).maxOfOrNull { it.precipProbPercent } ?: 0
    val score = SkyGlassFormatters.getOutdoorScore(c.tempC, rain, bundle.airQuality.cpcbAqi, c.windSpeedKmh)
    val aqi = SkyGlassFormatters.getAqiVisualInfo(bundle.airQuality, prefs.aqiStandard)
    GlassContainer {
        Title("Lifestyle Advice")
        InfoRow("Clothing", SkyGlassFormatters.getClothingAdvice(c.tempC, rain, c.windSpeedKmh))
        InfoRow("Umbrella", if (rain >= 40) "Carry one" else "Not needed")
        InfoRow("Outdoor score", "${score.first}/100 • ${score.second}")
        InfoRow("Mask", aqi.maskAdvice)
        InfoRow("Air purifier", if (bundle.airQuality.cpcbAqi > 200) "Recommended indoors" else "Not needed")
    }
}

@Composable
fun AlertHistoryCard(log: List<WeatherAlertItem>) {
    val format = SimpleDateFormat("d MMM, HH:mm", Locale.getDefault())
    GlassContainer {
        Title("Alert History")
        if (log.isEmpty()) Text(tr("No alerts yet"), color = Color.White)
        log.take(10).forEach { InfoRow(format.format(Date(it.timestampMillis)), it.title) }
    }
}

@Composable
fun ShimmerLoadingSkeleton() {
    val alpha by rememberInfiniteTransition(label = "shimmer").animateFloat(
        initialValue = 0.08f,
        targetValue = 0.28f,
        animationSpec = infiniteRepeatable(tween(850), RepeatMode.Reverse),
        label = "alpha"
    )
    Column(
        Modifier.fillMaxSize().statusBarsPadding().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        listOf(56, 200, 160, 120, 180).forEach {
            Box(
                Modifier.fillMaxWidth().height(it.dp).alpha(alpha)
                    .clip(RoundedCornerShape(24.dp)).background(Color.White)
            )
        }
    }
}

@Composable
fun BackupDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val store = remember { SkyGlassPreferencesStore(context) }
    var text by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr("Backup")) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                TextButton(onClick = { scope.launch { SettingsBackupHelper.shareSettingsBackup(context, store) } }) {
                    Text(tr("Export settings"))
                }
                OutlinedTextField(text, { text = it }, label = { Text(tr("Paste backup JSON")) }, maxLines = 5)
                TextButton(
                    enabled = text.isNotBlank(),
                    onClick = {
                        scope.launch {
                            status = if (SettingsBackupHelper.importSettingsBackup(store, text)) "Imported" else "Invalid backup"
                        }
                    }
                ) { Text(tr("Import")) }
                if (status.isNotEmpty()) Text(tr(status))
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(tr("Close")) } }
    )
}
