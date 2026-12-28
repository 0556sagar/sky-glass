@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.skyglass.app.ui.styles

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.skyglass.app.domain.engine.SkyIntelligenceReport
import com.skyglass.app.domain.model.*
import com.skyglass.app.ui.screens.GlassContainer
import com.skyglass.app.utils.SkyGlassFormatters as F
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.*
import kotlinx.coroutines.delay

typealias Update = ((UserPreferences) -> UserPreferences) -> Unit

@Composable
private fun W(s: String, size: Int = 14) = Text(s, color = Color.White, fontSize = size.sp)

private fun Context.open(i: Intent) { runCatching { startActivity(i) } }

@Composable
fun StyleSwitch(p: UserPreferences, update: Update) = GlassContainer {
    val on = p.uiStyle != UiStyle.CLASSIC
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f)) { W(if (on) "New UI: ${p.uiStyle.label}" else "New UI") }
        Switch(on, { v -> update { it.copy(uiStyle = if (v) UiStyle.NIGHT_SKY else UiStyle.CLASSIC) } })
    }
    if (on) Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        UiStyle.values().drop(1).forEach { s ->
            FilterChip(s == p.uiStyle, { update { it.copy(uiStyle = s) } }, label = { W(s.label, 12) })
        }
    }
}

@Composable
fun StyleBottomBar(tab: Int, onTab: (Int) -> Unit, modifier: Modifier, style: UiStyle = UiStyle.CLASSIC) {
    val accent = when (style) {
        UiStyle.NEON_PULSE, UiStyle.CYBER_GRID -> Color(0xFF22D3EE)
        UiStyle.SOLAR_GLOW, UiStyle.DESERT_DUSK, UiStyle.ORANGE -> Color(0xFFFBBF24)
        UiStyle.MINT_FRESH, UiStyle.FOREST, UiStyle.OCEAN_DEPTH -> Color(0xFF6AEEBF)
        UiStyle.EDITORIAL, UiStyle.PAPER_FORECAST -> Color(0xFFE8C468)
        UiStyle.LAVENDER_DREAM, UiStyle.AURORA, UiStyle.COZY_HOUSE -> Color(0xFFC4B5FD)
        UiStyle.MONOCHROME, UiStyle.AMOLED_MINIMAL -> Color(0xFFE5E5E5)
        else -> style.spec.border.takeUnless { it == Color.Transparent } ?: Color(0xFF7DD3FC)
    }
    val shape = when (style) {
        UiStyle.BOLD_GRID, UiStyle.MONOCHROME, UiStyle.PAPER_FORECAST, UiStyle.CYBER_GRID -> RoundedCornerShape(7.dp)
        UiStyle.FROSTED, UiStyle.CRYSTAL_GLASS, UiStyle.ATMOSPHERIC, UiStyle.MINT_FRESH -> RoundedCornerShape(36.dp)
        UiStyle.EDITORIAL -> RoundedCornerShape(2.dp)
        UiStyle.AMOLED_MINIMAL -> RoundedCornerShape(0.dp)
        else -> RoundedCornerShape(24.dp)
    }
    val icons = when (style) {
        UiStyle.CLASSIC -> listOf("⌂", "☀", "▦", "◷", "✉")
        UiStyle.NIGHT_SKY -> listOf("☾", "✧", "⌖", "◷", "☄")
        UiStyle.SKYCAST -> listOf("◉", "☼", "⌖", "◴", "▤")
        UiStyle.FOREST -> listOf("♧", "❀", "⌖", "◷", "♢")
        UiStyle.AMOLED_MINIMAL -> listOf("⌂", "◐", "▣", "◷", "⋯")
        UiStyle.ORANGE -> listOf("◈", "☀", "⌖", "◴", "➤")
        UiStyle.TORONTO -> listOf("▰", "◉", "▤", "◷", "•••")
        UiStyle.COZY_HOUSE -> listOf("⌂", "☕", "♙", "◷", "♡")
        UiStyle.PASTEL -> listOf("✿", "☼", "⌖", "◷", "♡")
        UiStyle.BOLD_GRID -> listOf("▦", "▥", "▤", "▧", "＋")
        UiStyle.THUNDER_3D -> listOf("ϟ", "⚡", "⌖", "◷", "✦")
        UiStyle.SUNSET -> listOf("◒", "☼", "⌖", "◷", "✉")
        UiStyle.DARK_CARDS -> listOf("■", "◉", "▦", "◷", "···")
        UiStyle.ROYAL_BLUE -> listOf("♛", "✧", "⌖", "◷", "♜")
        UiStyle.ATMOSPHERIC -> listOf("◌", "☁", "⌖", "◷", "⌁")
        UiStyle.BENTO -> listOf("▦", "◉", "▣", "◷", "＋")
        UiStyle.FROSTED -> listOf("◇", "☼", "⌖", "◷", "✧")
        UiStyle.EDITORIAL -> listOf("01", "02", "03", "04", "05")
        UiStyle.AURORA -> listOf("✧", "☾", "⌖", "◷", "✦")
        UiStyle.DAY_SHEET -> listOf("▱", "☀", "⌖", "◷", "▤")
        UiStyle.TILE_DECK -> listOf("▦", "▣", "▤", "◷", "＋")
        UiStyle.LIGHT_CARDS -> listOf("▭", "☼", "⌖", "◷", "♡")
        UiStyle.GRAPH_HOME -> listOf("⌁", "⌇", "⌖", "◷", "∿")
        UiStyle.CITY_CARDS -> listOf("▥", "⌖", "▦", "◷", "▣")
        UiStyle.NEON_PULSE -> listOf("✳", "⌁", "⌖", "◷", "⟡")
        UiStyle.OCEAN_DEPTH -> listOf("≋", "◉", "⌖", "◷", "♧")
        UiStyle.SOLAR_GLOW -> listOf("☼", "◉", "⌖", "◷", "✧")
        UiStyle.MONOCHROME -> listOf("■", "◐", "▤", "◷", "···")
        UiStyle.CYBER_GRID -> listOf("⌘", "⌁", "▦", "◷", "⟐")
        UiStyle.PAPER_FORECAST -> listOf("I", "II", "III", "IV", "V")
        UiStyle.MINT_FRESH -> listOf("❋", "♧", "⌖", "◷", "♡")
        UiStyle.LAVENDER_DREAM -> listOf("✿", "☾", "⌖", "◷", "✧")
        UiStyle.DESERT_DUSK -> listOf("◒", "♨", "⌖", "◷", "◇")
        UiStyle.CRYSTAL_GLASS -> listOf("◇", "✧", "⌖", "◷", "◈")
    }
    val labels = listOf("Home", "UV", "Cities", "Clock", "More")
    Row(
        modifier.navigationBarsPadding().padding(horizontal = 12.dp, vertical = 8.dp)
            .clip(shape)
            .background(when (style) {
                UiStyle.AMOLED_MINIMAL, UiStyle.MONOCHROME, UiStyle.DARK_CARDS -> Color.Black
                UiStyle.DAY_SHEET, UiStyle.LIGHT_CARDS -> Color(0xFFF8FAFC)
                UiStyle.PAPER_FORECAST -> Color(0xFF29231E)
                else -> Color(0xE6151827)
            })
            .border(if (style == UiStyle.NEON_PULSE || style == UiStyle.CYBER_GRID || style == UiStyle.CRYSTAL_GLASS) 1.5.dp else 0.8.dp,
                style.spec.border.takeUnless { it == Color.Transparent } ?: accent.copy(alpha = 0.28f), shape)
            .padding(if (style == UiStyle.EDITORIAL || style == UiStyle.PAPER_FORECAST) 3.dp else 6.dp),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        icons.forEachIndexed { index, glyph ->
            val destination = if (index == 0) 0 else index + 1
            val selected = destination == tab
            val selectedShape = when (style) {
                UiStyle.EDITORIAL, UiStyle.PAPER_FORECAST -> RoundedCornerShape(0.dp)
                UiStyle.BOLD_GRID, UiStyle.CYBER_GRID -> RoundedCornerShape(4.dp)
                UiStyle.AMOLED_MINIMAL -> RoundedCornerShape(0.dp)
                else -> RoundedCornerShape(18.dp)
            }
            Column(
                Modifier.weight(1f).clip(selectedShape)
                    .background(if (selected) accent.copy(alpha = if (style == UiStyle.AMOLED_MINIMAL) 0.2f else 0.18f) else Color.Transparent)
                    .clickable { onTab(destination) }
                    .padding(horizontal = 2.dp, vertical = 7.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                W(glyph, if (style == UiStyle.EDITORIAL || style == UiStyle.PAPER_FORECAST) 11 else 19)
                W(labels[index], 9)
                if (selected && style in setOf(UiStyle.NEON_PULSE, UiStyle.CYBER_GRID, UiStyle.EDITORIAL, UiStyle.PAPER_FORECAST)) {
                    Box(Modifier.padding(top = 2.dp).width(14.dp).height(2.dp).background(accent))
                }
            }
        }
    }
}

@Composable
fun SunMoonAir(b: WeatherBundle, p: UserPreferences, r: SkyIntelligenceReport?) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        val us = p.aqiStandard == AqiStandard.US
        val aqi = if (us) b.airQuality.usAqi else b.airQuality.cpcbAqi
        GlassContainer {
            W("Air quality (${p.aqiStandard.name})"); W("$aqi", 34)
            Canvas(Modifier.fillMaxWidth().height(14.dp)) {
                drawLine(Brush.horizontalGradient(listOf(Color.Green, Color.Yellow, Color(0xFFFF8800), Color.Red, Color.Magenta)),
                    Offset(0f, center.y), Offset(size.width, center.y), 12f, StrokeCap.Round)
                drawCircle(Color.White, 11f, Offset((aqi / 500f).coerceIn(0f, 1f) * size.width, center.y))
            }
            W("PM2.5 ${b.airQuality.pm25}   PM10 ${b.airQuality.pm10}", 12)
        }
        if (r != null) {
            GlassContainer {
                W("Sunrise and sunset")
                Canvas(Modifier.fillMaxWidth().height(110.dp)) {
                    val radius = minOf(size.width / 2, size.height) - 12f
                    val c = Offset(size.width / 2, size.height - 4f)
                    drawArc(Color.White.copy(alpha = 0.5f), 180f, 180f, false, Offset(c.x - radius, c.y - radius),
                        Size(radius * 2, radius * 2), style = Stroke(4f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f))))
                    val a = PI * (1 + r.sunProgress.coerceIn(0f, 1f))
                    drawCircle(Color(0xFFFFB020), 14f, Offset(c.x + radius * cos(a).toFloat(), c.y + radius * sin(a).toFloat()))
                }
                b.daily.firstOrNull()?.let { W("🌅 ${epochText(it.sunriseIso, if (p.use24Hour) "HH:mm" else "h:mm a")}      🌇 ${epochText(it.sunsetIso, if (p.use24Hour) "HH:mm" else "h:mm a")}") }
                W("Golden hour: ${r.morningGoldenHour} and ${r.eveningGoldenHour}", 12)
            }
            GlassContainer {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) { W(r.moonPhaseName, 18); W("Illumination ${r.moonIlluminationPercent}%", 12) }
                    Canvas(Modifier.size(80.dp)) {
                        drawCircle(Color(0xFFD9DCE8))
                        listOf(0.35f to 0.3f, 0.62f to 0.55f, 0.4f to 0.7f).forEach { (x, y) ->
                            drawCircle(Color(0xFFB4B8C8), size.width * 0.09f, Offset(size.width * x, size.height * y))
                        }
                        drawCircle(Color.Black.copy(alpha = 0.75f * (1 - r.moonIlluminationPercent / 100f)))
                    }
                }
            }
        }
    }
}

@Composable
fun UvScreen(b: WeatherBundle, p: UserPreferences) = Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
    val uv = b.current.uvIndex
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        W("UV index", 18); W("${uv.roundToInt()}", 160)
        W(if (uv < 3) "Low risk" else if (uv < 6) "Moderate: apply sunscreen" else if (uv < 8) "High: use protection" else "Very high: avoid midday sun")
    }
    GlassContainer { W("🕶 Sunglasses      🧴 Sunscreen      🧢 Cap") }
    GlassContainer {
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            b.hourly.take(24).forEach { h ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    W(F.formatEpochTime(h.epochSeconds, p.use24Hour), 12)
                    W(if (h.uvIndex < 3) "🟢" else if (h.uvIndex < 6) "🟡" else if (h.uvIndex < 8) "🟠" else "🔴")
                    W("${h.uvIndex.roundToInt()}")
                }
            }
        }
    }
}

@Composable
fun CitiesScreen(saved: List<SavedCity>, b: WeatherBundle, onSelect: (SavedCity) -> Unit, onAdd: () -> Unit) {
    val context = LocalContext.current
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        GlassContainer { W("Manage cities", 22); Button(onClick = onAdd) { Text("Search and add city") } }
        saved.forEach { city ->
            Box(Modifier.clickable { onSelect(city) }) {
                GlassContainer { W(city.alias.ifBlank { city.name }, 18); W(listOf(city.admin1, city.country).filter { it.isNotBlank() }.joinToString(", "), 12) }
            }
        }
        GlassContainer {
            W("📍 ${b.locationName}")
            Button(onClick = { context.open(Intent(Intent.ACTION_VIEW, Uri.parse("geo:${b.latitude},${b.longitude}?z=11"))) }) { Text("Open in map app") }
        }
    }
}

@Composable
fun ClockScreen(p: UserPreferences) {
    var now by remember { mutableStateOf(Date()) }
    LaunchedEffect(Unit) { while (true) { now = Date(); delay(1000) } }
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        listOf("🇮🇳 India" to "Asia/Kolkata", "🇬🇧 London" to "Europe/London", "🇺🇸 New York" to "America/New_York",
            "🇦🇪 Dubai" to "Asia/Dubai", "🇯🇵 Tokyo" to "Asia/Tokyo").forEach { (name, zone) ->
            val fmt = SimpleDateFormat(if (p.use24Hour) "HH:mm:ss" else "hh:mm:ss a", Locale.US).apply { timeZone = TimeZone.getTimeZone(zone) }
            GlassContainer { W(name); W(fmt.format(now), 40) }
        }
    }
}

@Composable
fun FeedbackScreen(city: String) = GlassContainer {
    val context = LocalContext.current
    var text by remember { mutableStateOf("") }
    W("Feedback", 22)
    OutlinedTextField(text, { text = it.take(1500) }, label = { Text("Describe the bug or idea") }, minLines = 4, modifier = Modifier.fillMaxWidth())
    listOf("Report a bug" to "bug", "Request a feature" to "enhancement").forEach { (title, label) ->
        Button(enabled = text.isNotBlank(), onClick = {
            val info = "App ${com.skyglass.app.BuildConfig.VERSION_NAME} (${com.skyglass.app.BuildConfig.VERSION_CODE}), " +
                "Android ${android.os.Build.VERSION.RELEASE}, ${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}"
            val url = Uri.parse("https://github.com/0556sagar/sky-glass/issues/new").buildUpon()
                .appendQueryParameter("title", "[$label] " + text.lineSequence().first().take(60))
                .appendQueryParameter("labels", label)
                .appendQueryParameter("body", "$text\n\n---\n$info").build()
            context.open(Intent(Intent.ACTION_VIEW, url))
        }) { Text(title) }
    }
    W("Opens GitHub in your browser. Issues are public.", 12)
}

@Composable
fun Onboarding(onDone: () -> Unit) {
    Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF151A3A), Color(0xFF3B4A8C)))).clickable(enabled = false) {}.padding(32.dp),
        verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        WeatherIcon(95, true, 200.dp)
        W("Discover the weather in your city", 30)
        W("Plan your day without surprises", 14)
        Spacer(Modifier.height(32.dp))
        Button(onClick = onDone) { Text("Get started") }
    }
}

/** The picker keeps the currently selected style in view, including after reopening it. */
@Composable
fun StylesScreen(current: UiStyle, onPick: (UiStyle) -> Unit, onDone: () -> Unit) {
    val scrollState = rememberScrollState()
    val density = androidx.compose.ui.platform.LocalDensity.current

    // Each row contains two 198dp previews plus the 12dp row spacing.
    // Jump to the selected style's row whenever the picker opens or selection changes.
    LaunchedEffect(current) {
        val rowIndex = current.ordinal / 2
        if (rowIndex > 0) {
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main.immediate) {
                kotlinx.coroutines.delay(40)
                val target = with(density) { (56.dp + (210.dp * rowIndex)).roundToPx() }
                scrollState.animateScrollTo(target.coerceAtMost(scrollState.maxValue))
            }
        } else {
            scrollState.animateScrollTo(0)
        }
    }

    Column(
        Modifier.fillMaxWidth().verticalScroll(scrollState),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(Modifier.padding(horizontal = 16.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                W("Choose your UI", 24)
                W("${UiStyle.values().size} dashboard designs • selected style is saved automatically", 12)
            }
        }
        UiStyle.values().toList().chunked(2).forEach { pair ->
            Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                pair.forEach { style ->
                    val spec = style.spec
                    val shape = RoundedCornerShape(spec.radius.coerceAtMost(18).dp)
                    val accent = when (style) {
                        UiStyle.NEON_PULSE, UiStyle.CYBER_GRID -> Color(0xFF22D3EE)
                        UiStyle.SOLAR_GLOW, UiStyle.DESERT_DUSK, UiStyle.SUNSET -> Color(0xFFFBBF24)
                        UiStyle.MINT_FRESH, UiStyle.FOREST, UiStyle.OCEAN_DEPTH -> Color(0xFF6AEEBF)
                        UiStyle.LAVENDER_DREAM, UiStyle.AURORA, UiStyle.COZY_HOUSE -> Color(0xFFC4B5FD)
                        UiStyle.EDITORIAL, UiStyle.PAPER_FORECAST -> Color(0xFFE8C468)
                        UiStyle.MONOCHROME, UiStyle.AMOLED_MINIMAL -> Color(0xFFE5E5E5)
                        else -> Color(0xFF7DD3FC)
                    }
                    Column(
                        Modifier.weight(1f).height(198.dp).clip(RoundedCornerShape(22.dp))
                            .background(Brush.verticalGradient(spec.bg ?: listOf(Color(0xFF0284C7), Color(0xFF1E3A8A))))
                            .border(if (style == current) 3.dp else 1.dp,
                                if (style == current) accent else spec.border.copy(alpha = 0.75f), RoundedCornerShape(22.dp))
                            .clickable { onPick(style) }.padding(12.dp),
                        horizontalAlignment = if (spec.leftHero) Alignment.Start else Alignment.CenterHorizontally
                    ) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            W(if (style == current) "✓ SELECTED" else "PREVIEW", 9)
                            W(when (style) {
                                UiStyle.BOLD_GRID, UiStyle.CYBER_GRID, UiStyle.BENTO -> "▦"
                                UiStyle.PAPER_FORECAST, UiStyle.EDITORIAL -> "▤"
                                UiStyle.FROSTED, UiStyle.CRYSTAL_GLASS -> "◇"
                                UiStyle.NEON_PULSE -> "✳"
                                UiStyle.SOLAR_GLOW, UiStyle.SUNSET -> "☼"
                                UiStyle.FOREST, UiStyle.MINT_FRESH -> "♧"
                                UiStyle.GRAPH_HOME -> "⌁"
                                UiStyle.CITY_CARDS -> "▥"
                                else -> "◉"
                            }, 14)
                        }
                        Spacer(Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            WeatherIcon((style.ordinal * 3) % 100, true, if (spec.leftHero) 38.dp else 46.dp)
                            Column(horizontalAlignment = if (spec.leftHero) Alignment.Start else Alignment.CenterHorizontally) {
                                W(if (style.ordinal % 3 == 0) "31°" else if (style.ordinal % 3 == 1) "24°" else "18°", 26)
                                W(if (style.ordinal % 2 == 0) "Partly cloudy" else "Clear sky", 9)
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        if (style in setOf(UiStyle.BOLD_GRID, UiStyle.BENTO, UiStyle.TILE_DECK, UiStyle.CYBER_GRID, UiStyle.GRAPH_HOME)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                repeat(3) { index ->
                                    Column(Modifier.weight(1f).height(42.dp).clip(shape).background(spec.card)
                                        .border(1.dp, spec.border, shape).padding(5.dp)) {
                                        W(listOf("UV", "WIND", "AQI")[index], 7)
                                        W(listOf("5", "12", "42")[index], 12)
                                    }
                                }
                            }
                        } else {
                            Column(Modifier.fillMaxWidth().clip(shape).background(spec.card)
                                .border(1.dp, spec.border, shape).padding(7.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    W("TODAY", 8); W("H 32°  L 19°", 8)
                                }
                                Spacer(Modifier.height(5.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    repeat(4) { index ->
                                        Box(Modifier.weight(1f).height(if (index % 2 == 0) 7.dp else 12.dp)
                                            .clip(RoundedCornerShape(4.dp)).background(accent.copy(alpha = 0.75f)))
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.weight(1f))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            W(style.label, 12)
                            if (style == current) W("ACTIVE ✓", 8)
                        }
                    }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
        Button(onClick = onDone, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
            Text("Done — return to dashboard")
        }
    }
}
