@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.foundation.ExperimentalFoundationApi::class
)

package com.skyglass.app.ui.styles

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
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
private fun W(s: String, size: Int = 14, color: Color = Color.White) = Text(s, color = color, fontSize = size.sp)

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
fun StyleBottomBar(tab: Int, onTab: (Int) -> Unit, modifier: Modifier, style: UiStyle = UiStyle.CLASSIC, isPreview: Boolean = false) {
    val accent = when (style) {
        UiStyle.NEON_PULSE, UiStyle.CYBER_GRID -> Color(0xFF22D3EE)
        UiStyle.SOLAR_GLOW, UiStyle.DESERT_DUSK, UiStyle.ORANGE -> Color(0xFFFBBF24)
        UiStyle.MINT_FRESH, UiStyle.FOREST, UiStyle.OCEAN_DEPTH -> Color(0xFF6AEEBF)
        UiStyle.EDITORIAL, UiStyle.PAPER_FORECAST -> Color(0xFFE8C468)
        UiStyle.LAVENDER_DREAM, UiStyle.AURORA, UiStyle.COZY_HOUSE -> Color(0xFFC4B5FD)
        UiStyle.MONOCHROME, UiStyle.AMOLED_MINIMAL -> Color(0xFFE5E5E5)
        UiStyle.ORBITAL -> Color(0xFF7DD3FC)
        UiStyle.RADAR_SWEEP, UiStyle.TIDAL_WAVE -> Color(0xFF5EEAD4)
        UiStyle.HORIZON_FLOW, UiStyle.AERO_BOARD -> Color(0xFF93C5FD)
        UiStyle.MOSAIC_X -> Color(0xFFC4B5FD)
        UiStyle.TERMINAL -> Color(0xFF4ADE80)
        UiStyle.NORDIC_AIR -> Color(0xFFB8E5F0)
        UiStyle.SUNROOM -> Color(0xFFFFBE72)
        else -> style.spec.border.takeUnless { it == Color.Transparent } ?: Color(0xFF7DD3FC)
    }
    val shape = when (style) {
        UiStyle.BOLD_GRID, UiStyle.MONOCHROME, UiStyle.PAPER_FORECAST, UiStyle.CYBER_GRID -> RoundedCornerShape(7.dp)
        UiStyle.FROSTED, UiStyle.CRYSTAL_GLASS, UiStyle.ATMOSPHERIC, UiStyle.MINT_FRESH -> RoundedCornerShape(36.dp)
        UiStyle.EDITORIAL -> RoundedCornerShape(2.dp)
        UiStyle.AMOLED_MINIMAL -> RoundedCornerShape(0.dp)
        UiStyle.TERMINAL, UiStyle.AERO_BOARD, UiStyle.RADAR_SWEEP -> RoundedCornerShape(6.dp)
        UiStyle.MOSAIC_X -> RoundedCornerShape(14.dp)
        UiStyle.ORBITAL, UiStyle.NORDIC_AIR, UiStyle.TIDAL_WAVE -> RoundedCornerShape(32.dp)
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
        UiStyle.ORBITAL -> listOf("◉", "◎", "⌖", "◷", "✦")
        UiStyle.RADAR_SWEEP -> listOf("⌁", "◉", "⌖", "◷", "⌘")
        UiStyle.HORIZON_FLOW -> listOf("☼", "⌁", "⌖", "◷", "◒")
        UiStyle.MOSAIC_X -> listOf("▦", "▣", "◈", "◷", "✧")
        UiStyle.TERMINAL -> listOf(">_", "[]", "⌖", "::", "...")
        UiStyle.AERO_BOARD -> listOf("✈", "▤", "⌖", "◷", "•••")
        UiStyle.NORDIC_AIR -> listOf("❄", "◉", "⌖", "◷", "◇")
        UiStyle.SUNROOM -> listOf("☀", "◒", "⌖", "◷", "✦")
        UiStyle.TIDAL_WAVE -> listOf("≋", "⌁", "⌖", "◷", "◉")
    }
    val labels = listOf("Home", "UI Style", "Cities", "Clock", "More")
    val lightNavigation = style == UiStyle.DAY_SHEET || style == UiStyle.LIGHT_CARDS
    val navigationText = if (lightNavigation) Color(0xFF1E293B) else Color.White
    val navigationActive = when (style) {
        UiStyle.DAY_SHEET -> Color(0xFF1D4ED8)
        UiStyle.LIGHT_CARDS -> Color(0xFF0F766E)
        else -> accent
    }
    val navigationBorder = if (lightNavigation) Color(0x331E293B) else
        (style.spec.border.takeUnless { it == Color.Transparent } ?: accent.copy(alpha = 0.28f))
    Row(
        (if (isPreview) modifier else modifier.navigationBarsPadding()).padding(horizontal = 12.dp, vertical = 8.dp)
            .clip(shape)
            .background(when (style) {
                UiStyle.AMOLED_MINIMAL, UiStyle.MONOCHROME, UiStyle.DARK_CARDS -> Color.Black
                UiStyle.DAY_SHEET, UiStyle.LIGHT_CARDS -> Color(0xFFF8FAFC)
                UiStyle.PAPER_FORECAST -> Color(0xFF29231E)
                else -> Color(0xE6151827)
            })
            .border(if (style == UiStyle.NEON_PULSE || style == UiStyle.CYBER_GRID || style == UiStyle.CRYSTAL_GLASS) 1.5.dp else 0.8.dp,
                navigationBorder, shape)
            .padding(if (style == UiStyle.EDITORIAL || style == UiStyle.PAPER_FORECAST) 3.dp else 6.dp),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        icons.forEachIndexed { index, glyph ->
            val destination = listOf(0, 1, 3, 4, 5)[index]
            val selected = destination == tab
            val selectedShape = when (style) {
                UiStyle.EDITORIAL, UiStyle.PAPER_FORECAST -> RoundedCornerShape(0.dp)
                UiStyle.BOLD_GRID, UiStyle.CYBER_GRID -> RoundedCornerShape(4.dp)
                UiStyle.AMOLED_MINIMAL -> RoundedCornerShape(0.dp)
                else -> RoundedCornerShape(18.dp)
            }
            Column(
                Modifier.weight(1f).clip(selectedShape)
                    .background(
                        if (selected) navigationActive.copy(alpha = if (lightNavigation) 0.14f else if (style == UiStyle.AMOLED_MINIMAL) 0.2f else 0.18f)
                        else Color.Transparent
                    )
                    .clickable(enabled = !isPreview) { onTab(destination) }
                    .padding(horizontal = 2.dp, vertical = 7.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val itemColor = if (lightNavigation && selected) navigationActive else navigationText
                W(if (index == 1) "UI" else glyph, if (style == UiStyle.EDITORIAL || style == UiStyle.PAPER_FORECAST) 11 else 19, itemColor)
                W(labels[index], 9, itemColor)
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
    // The picker can contain many expensive, real dashboard previews. A lazy grid
    // composes only the visible cards instead of building every preview on entry.
    val styles = remember { UiStyle.values().toList() }
    val gridState = rememberLazyGridState(initialFirstVisibleItemIndex = current.ordinal)
    val previewBundle = remember { createStylePreviewBundle() }
    val previewPrefs = remember { UserPreferences() }
    val screenHeight = LocalConfiguration.current.screenHeightDp
    val gridHeight = (screenHeight * 0.58f).toInt().coerceIn(320, 560).dp

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(Modifier.padding(horizontal = 16.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                W("Choose your UI", 24)
                W("${styles.size} dashboard designs • selected style is saved automatically", 12)
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            state = gridState,
            modifier = Modifier.fillMaxWidth().height(gridHeight),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(
                items = styles,
                key = { it.name }
            ) { style ->
                val spec = style.spec
                val accent = when (style) {
                    UiStyle.NEON_PULSE, UiStyle.CYBER_GRID -> Color(0xFF22D3EE)
                    UiStyle.SOLAR_GLOW, UiStyle.DESERT_DUSK, UiStyle.SUNSET -> Color(0xFFFBBF24)
                    UiStyle.MINT_FRESH, UiStyle.FOREST, UiStyle.OCEAN_DEPTH -> Color(0xFF6AEEBF)
                    UiStyle.LAVENDER_DREAM, UiStyle.AURORA, UiStyle.COZY_HOUSE -> Color(0xFFC4B5FD)
                    UiStyle.EDITORIAL, UiStyle.PAPER_FORECAST -> Color(0xFFE8C468)
                    UiStyle.MONOCHROME, UiStyle.AMOLED_MINIMAL -> Color(0xFFE5E5E5)
                    UiStyle.ORBITAL -> Color(0xFF7DD3FC)
                    UiStyle.RADAR_SWEEP, UiStyle.TIDAL_WAVE -> Color(0xFF5EEAD4)
                    UiStyle.HORIZON_FLOW, UiStyle.AERO_BOARD -> Color(0xFF93C5FD)
                    UiStyle.MOSAIC_X -> Color(0xFFC4B5FD)
                    UiStyle.TERMINAL -> Color(0xFF4ADE80)
                    UiStyle.NORDIC_AIR -> Color(0xFFB8E5F0)
                    UiStyle.SUNROOM -> Color(0xFFFFBE72)
                    else -> Color(0xFF7DD3FC)
                }
                val cardShape = RoundedCornerShape(spec.radius.coerceIn(4, 22).dp)

                Column(
                    Modifier.fillMaxWidth()
                        .height(232.dp)
                        .clip(cardShape)
                        .background(Brush.verticalGradient(
                            spec.bg ?: listOf(Color(0xFF0284C7), Color(0xFF1E3A8A))
                        ))
                        .border(
                            if (style == current) 3.dp else 1.dp,
                            if (style == current) accent else spec.border.copy(alpha = 0.75f),
                            cardShape
                        )
                        .clickable { onPick(style) }
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        W(if (style == current) "✓ SELECTED" else "LIVE PREVIEW", 9)
                        W(style.label.uppercase(), 8)
                    }
                    Box(Modifier.weight(1f).fillMaxWidth()) {
                        DashboardStylePreview(style, previewBundle, previewPrefs) { onPick(style) }
                    }
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        W(style.label, 12)
                        if (style == current) W("ACTIVE ✓", 8)
                    }
                }
            }
        }

        Button(onClick = onDone, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
            Text("Done — return to dashboard")
        }
    }
}

/**
 * Renders the actual dashboard hero/forecast composables in a compact viewport.
 * Only the density is reduced; the layout branches, card shapes, typography,
 * navigation bar and forecast components remain the real production UI.
 */
@Composable
private fun DashboardStylePreview(style: UiStyle, bundle: WeatherBundle, prefs: UserPreferences, onSelect: () -> Unit) {
    val baseDensity = LocalDensity.current
    BoxWithConstraints(
        Modifier.fillMaxSize()
            .clip(RoundedCornerShape(12.dp))
            .background(
                Brush.verticalGradient(
                    style.spec.bg ?: listOf(Color(0xFF0284C7), Color(0xFF1E3A8A))
                )
            )
    ) {
        val scale = (maxWidth.value / 360f).coerceIn(0.34f, 0.52f)
        val previewDensity = remember(baseDensity, scale) {
            Density(baseDensity.density * scale, baseDensity.fontScale * scale)
        }
        Box(Modifier.fillMaxSize()) {
            SceneLayer(style.spec.scene, true)
            CompositionLocalProvider(
                LocalUiStyle provides style,
                LocalDensity provides previewDensity
            ) {
                Column(Modifier.fillMaxWidth()) {
                    if (style == UiStyle.CLASSIC) {
                        ClassicDashboardPreview(bundle, prefs)
                    } else {
                        LayoutTop(bundle, prefs, style, emptyList()) { }
                        Spacer(Modifier.height(10.dp))
                        StyleForecast(bundle, prefs, style)
                    }
                }
                StyleBottomBar(
                    tab = 0,
                    onTab = { },
                    modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
                    style = style,
                    isPreview = true
                )
            }
            // The preview is a live rendering, not an interactive dashboard:
            // any tap on it selects the card instead of triggering sample controls.
            Box(Modifier.matchParentSize().clickable { onSelect() })
        }
    }
}

@Composable
private fun ClassicDashboardPreview(bundle: WeatherBundle, prefs: UserPreferences) {
    val current = bundle.current
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        W(F.getWmoEmoji(current.weatherCode, current.isDay), 46)
        Text(
            F.formatTemp(current.tempC, prefs.tempUnit, true),
            color = Color.White,
            fontSize = 72.sp,
            fontWeight = androidx.compose.ui.text.font.FontWeight.Light
        )
        W(F.getWmoCondition(current.weatherCode, prefs.language), 15)
        W("Feels like ${F.formatTemp(current.feelsLikeC, prefs.tempUnit)}", 11)
        Spacer(Modifier.height(4.dp))
        W("● LIVE", 9)
        Row(
            Modifier.fillMaxWidth().padding(top = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            W("H ${F.formatTemp(bundle.daily.first().maxTempC, prefs.tempUnit)}", 10)
            W("L ${F.formatTemp(bundle.daily.first().minTempC, prefs.tempUnit)}", 10)
            W(F.formatWind(current.windSpeedKmh, prefs.windUnit), 10)
        }
        GlassContainer {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                bundle.hourly.take(4).forEach { hour ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        W(F.formatEpochTime(hour.epochSeconds, prefs.use24Hour), 9)
                        W(F.getWmoEmoji(hour.weatherCode, hour.isDay), 15)
                        W(F.formatTemp(hour.tempC, prefs.tempUnit), 10)
                    }
                }
            }
        }
    }
}

/** Deterministic-looking sample conditions for style previews; no network is used. */
private fun createStylePreviewBundle(): WeatherBundle {
    val now = System.currentTimeMillis() / 1000L
    val dayStart = now - (now % 86400L)
    val hourly = (0..71).map { index ->
        val hour = (index % 24)
        val daylight = hour in 6..18
        val temperature = 22.0 + 5.0 * kotlin.math.sin((hour - 6) * Math.PI / 12.0)
        HourlyPoint(
            timeIso = "",
            epochSeconds = dayStart + index * 3600L,
            tempC = temperature,
            feelsLikeC = temperature + 1.0,
            precipProbPercent = if (hour in 15..18) 35 else 10 + (hour % 4) * 5,
            precipMm = 0.0,
            weatherCode = when {
                hour in 15..17 -> 61
                hour in 10..14 -> 2
                else -> 1
            },
            windSpeedKmh = 12.0 + (hour % 5),
            uvIndex = if (daylight) 5.0 else 0.0,
            cloudCoverPercent = if (hour in 15..17) 70 else 30,
            isDay = daylight
        )
    }
    val daily = (0..13).map { index ->
        val start = dayStart + index * 86400L
        DailyPoint(
            dateIso = start.toString(),
            minTempC = 17.0 + (index % 3),
            maxTempC = 29.0 + (index % 4),
            weatherCode = if (index % 4 == 2) 61 else 2,
            precipProbMax = if (index % 4 == 2) 45 else 15,
            precipSumMm = if (index % 4 == 2) 2.0 else 0.0,
            windSpeedMaxKmh = 18.0 + (index % 5),
            uvIndexMax = 5.0 + (index % 3),
            sunriseIso = (start + 6 * 3600L).toString(),
            sunsetIso = (start + 18 * 3600L).toString(),
            daylightSeconds = 43200.0
        )
    }
    return WeatherBundle(
        locationName = "Sample City",
        latitude = 28.6,
        longitude = 77.2,
        lastUpdatedEpochMillis = System.currentTimeMillis(),
        current = CurrentWeather(
            tempC = 27.0,
            feelsLikeC = 29.0,
            humidityPercent = 48,
            windSpeedKmh = 14.0,
            windGustsKmh = 22.0,
            windDirectionDeg = 245,
            pressureHpa = 1013.0,
            surfacePressureHpa = 1008.0,
            pressureTrend3h = 0.4,
            uvIndex = 5.0,
            visibilityKm = 10.0,
            dewPointC = 15.0,
            cloudCoverPercent = 35,
            precipMm = 0.0,
            weatherCode = 2,
            isDay = true
        ),
        hourly = hourly,
        daily = daily,
        airQuality = AirQualityData(
            usAqi = 42,
            cpcbAqi = 38,
            pm25 = 14.0,
            pm10 = 28.0,
            o3 = 22.0,
            no2 = 9.0,
            so2 = 3.0,
            co = 0.3,
            dustUgM3 = 12.0
        )
    )
}
