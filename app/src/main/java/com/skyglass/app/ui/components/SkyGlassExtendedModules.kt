package com.skyglass.app.ui.components

import com.skyglass.app.ui.screens.GlassContainer
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.Slider
import androidx.compose.material3.TextButton

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.skyglass.app.BuildConfig
import com.skyglass.app.domain.model.*
import com.skyglass.app.ui.screens.GlassContainer
import com.skyglass.app.utils.SkyGlassFormatters
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

enum class SkyThemePack(val label: String, val colors: List<Color>) {
    DEFAULT("Auto Sky", listOf(Color(0xFF0284C7), Color(0xFF2563EB), Color(0xFF1E3A8A))),
    DESERT("Thar Desert", listOf(Color(0xFFD97706), Color(0xFFB45309), Color(0xFF451A03))),
    MONSOON("Monsoon Mist", listOf(Color(0xFF0F766E), Color(0xFF115E59), Color(0xFF042F2E))),
    WINTER("Winter Aurora", listOf(Color(0xFF312E81), Color(0xFF1E1B4B), Color(0xFF090D16))),
    OCEAN("Deep Ocean", listOf(Color(0xFF082F49), Color(0xFF0369A1), Color(0xFF0C4A6E))),
    SUNSET("Golden Sunset", listOf(Color(0xFF7C2D12), Color(0xFFEA580C), Color(0xFFFBBF24))),
    AURORA("Aurora Glow", listOf(Color(0xFF064E3B), Color(0xFF0F766E), Color(0xFF6D28D9))),
    SAKURA("Sakura Bloom", listOf(Color(0xFF831843), Color(0xFFDB7093), Color(0xFFFBCFE8))),
    LAVENDER("Lavender Dream", listOf(Color(0xFF312E81), Color(0xFF7C3AED), Color(0xFFC4B5FD))),
    EMERALD("Emerald Forest", listOf(Color(0xFF052E16), Color(0xFF166534), Color(0xFF65A30D))),
    ROSE_GOLD("Rose Gold", listOf(Color(0xFF4C1D35), Color(0xFF9D5365), Color(0xFFE7A98B))),
    MIDNIGHT("Midnight Blue", listOf(Color(0xFF020617), Color(0xFF172554), Color(0xFF1E40AF))),
    CYBERPUNK("Neon Cyberpunk", listOf(Color(0xFF19002E), Color(0xFF701A75), Color(0xFF0891B2))),
    GLACIER("Arctic Glacier", listOf(Color(0xFF164E63), Color(0xFF67E8F9), Color(0xFFE0F2FE))),
    VOLCANO("Volcanic Ember", listOf(Color(0xFF1C1917), Color(0xFF7F1D1D), Color(0xFFEA580C))),
    TROPICAL("Tropical Coast", listOf(Color(0xFF064E3B), Color(0xFF0D9488), Color(0xFF38BDF8))),
    AMETHYST("Amethyst Night", listOf(Color(0xFF2E1065), Color(0xFF6B21A8), Color(0xFF312E81))),
    CLOUD("Silver Clouds", listOf(Color(0xFF334155), Color(0xFF64748B), Color(0xFFCBD5E1))),
    CANDY("Candy Sky", listOf(Color(0xFFBE185D), Color(0xFF9333EA), Color(0xFF2563EB))),
    SOLAR("Solar Flare", listOf(Color(0xFF7C2D12), Color(0xFFCA8A04), Color(0xFFB91C1C))),
    SKY_BLUE("Sky Blue", listOf(Color(0xFF0EA5E9), Color(0xFF38BDF8), Color(0xFFBAE6FD))),
    CLOUD_NINE("Cloud Nine", listOf(Color(0xFF475569), Color(0xFF94A3B8), Color(0xFFE2E8F0))),
    RAINBOW("Rainbow Horizon", listOf(Color(0xFFEF4444), Color(0xFFF59E0B), Color(0xFF8B5CF6))),
    CORAL("Coral Reef", listOf(Color(0xFF9F1239), Color(0xFFFB7185), Color(0xFFFDBA74))),
    MINT("Mint Breeze", listOf(Color(0xFF064E3B), Color(0xFF34D399), Color(0xFFA7F3D0))),
    PEACH("Peach Glow", listOf(Color(0xFF9A3412), Color(0xFFFB923C), Color(0xFFFED7AA))),
    INDIGO("Indigo Haze", listOf(Color(0xFF1E1B4B), Color(0xFF4338CA), Color(0xFFA5B4FC))),
    LAGOON("Blue Lagoon", listOf(Color(0xFF164E63), Color(0xFF0891B2), Color(0xFF5EEAD4))),
    PINE("Pine Valley", listOf(Color(0xFF052E16), Color(0xFF15803D), Color(0xFF86EFAC))),
    CHERRY("Cherry Blossom", listOf(Color(0xFF881337), Color(0xFFE11D48), Color(0xFFFFE4E6))),
    COFFEE("Coffee Dusk", listOf(Color(0xFF292524), Color(0xFF78350F), Color(0xFFD6A77A))),
    PLUM("Plum Velvet", listOf(Color(0xFF3B0764), Color(0xFF86198F), Color(0xFFE879F9))),
    STEEL("Steel Storm", listOf(Color(0xFF0F172A), Color(0xFF475569), Color(0xFF94A3B8))),
    LIME("Lime Splash", listOf(Color(0xFF365314), Color(0xFF84CC16), Color(0xFFD9F99D))),
    FIREWORKS("Fireworks", listOf(Color(0xFF312E81), Color(0xFFDB2777), Color(0xFFF97316))),
    POLAR("Polar Night", listOf(Color(0xFF020617), Color(0xFF164E63), Color(0xFF67E8F9))),
    HONEY("Honey Amber", listOf(Color(0xFF78350F), Color(0xFFD97706), Color(0xFFFDE68A))),
    FROST("Frosted Glass", listOf(Color(0xFF334155), Color(0xFF7DD3FC), Color(0xFFF0F9FF))),
    ORCHID("Orchid Sky", listOf(Color(0xFF581C87), Color(0xFFC026D3), Color(0xFFF5D0FE))),
    DUSK("Evening Dusk", listOf(Color(0xFF1E1B4B), Color(0xFF7C2D12), Color(0xFFFB923C)))
}

/**
 * Single Unified Section combining:
 * - UV Index Hourly Timeline & Sun Protection Advice (Group B #27)
 * - Wind & Sun Path Compass Dial (Group A #8 & Group B #26)
 * - Custom Alert Thresholds & Active Alert History Log (Group D #46, #47)
 * - Sky Gradient Theme Pack Selector (Group G #68)
 * - Daily Weather Trivia & About Roadmap Card (Group J #98, #100)
 */
@Composable
fun SkyGlassAllInOneExtensionSection(
    bundle: WeatherBundle,
    prefs: UserPreferences,
    selectedPack: SkyThemePack,
    onSelectPack: (SkyThemePack) -> Unit,
    onUpdatePrefs: ((UserPreferences) -> UserPreferences) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. UV Index Hourly Timeline & Skin Protection
        UvHourlyTimelineCard(
            hourly = bundle.hourly.take(18),
            currentUv = bundle.current.uvIndex,
            use24Hour = prefs.use24Hour
        )

        // 2. Interactive Wind & Direction Compass Dial
        WindCompassDialCard(
            windSpeedKmh = bundle.current.windSpeedKmh,
            windGustsKmh = bundle.current.windGustsKmh,
            windDeg = bundle.current.windDirectionDeg,
            windUnit = prefs.windUnit
        )

        // 3. Alert Thresholds & Recent Alert Log
        AlertThresholdAndHistoryCard(
            bundle = bundle,
            prefs = prefs,
            onUpdatePrefs = onUpdatePrefs
        )

        // 4. Sky Theme Packs Selector
        SkyThemePackSelectorCard(
            selectedPack = selectedPack,
            onSelectPack = onSelectPack
        )

        // 5. Weather Trivia & App About Card
        WeatherTriviaAndAboutCard(bundle = bundle)
    }
}

@Composable
fun UvHourlyTimelineCard(
    hourly: List<HourlyPoint>,
    currentUv: Double,
    use24Hour: Boolean
) {
    val uvAdvice = remember(currentUv) {
        when {
            currentUv < 3.0 -> "Low UV — Safe to be outside without special sun protection."
            currentUv < 6.0 -> "Moderate UV — Wear sunglasses and SPF 30+ sunscreen midday."
            currentUv < 8.0 -> "High UV — Seek shade between 11 AM and 4 PM; wear a hat."
            currentUv < 11.0 -> "Very High UV — Extra protection required; unprotected skin burns quickly."
            else -> "Extreme UV — Avoid direct sun exposure during peak afternoon hours."
        }
    }

    GlassContainer {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = tr("UV Index Timeline"),
                color = Color.White,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Surface(
                shape = RoundedCornerShape(50),
                color = uvColorForValue(currentUv).copy(alpha = 0.25f),
                border = BorderStroke(1.dp, uvColorForValue(currentUv))
            ) {
                Text(
                    text = "Now: ${currentUv.roundToInt()} UV",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = uvAdvice,
            color = Color.White.copy(alpha = 0.85f),
            style = MaterialTheme.typography.bodySmall
        )
        Spacer(modifier = Modifier.height(12.dp))

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(horizontal = 2.dp)
        ) {
            itemsIndexed(hourly) { idx, pt ->
                val uvInt = pt.uvIndex.roundToInt()
                val barColor = uvColorForValue(pt.uvIndex)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.width(40.dp)
                ) {
                    Text(
                        text = "$uvInt",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .width(12.dp)
                            .height(54.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        val h = ((pt.uvIndex / 12.0).coerceIn(0.08, 1.0) * 54.0).dp
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(h)
                                .clip(CircleShape)
                                .background(barColor)
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (idx == 0) "Now" else SkyGlassFormatters.formatEpochTime(pt.epochSeconds, use24Hour),
                        color = Color.White.copy(alpha = 0.7f),
                        fontSize = 10.sp
                    )
                }
            }
        }
    }
}

private fun uvColorForValue(uv: Double): Color = when {
    uv < 3.0 -> Color(0xFF22C55E)
    uv < 6.0 -> Color(0xFFEAB308)
    uv < 8.0 -> Color(0xFFF97316)
    uv < 11.0 -> Color(0xFFEF4444)
    else -> Color(0xFFA855F7)
}

@Composable
fun WindCompassDialCard(
    windSpeedKmh: Double,
    windGustsKmh: Double,
    windDeg: Int,
    windUnit: WindUnit
) {
    val dirLabel = SkyGlassFormatters.getWindDirectionLabel(windDeg)
    val (beaufortNum, beaufortName) = SkyGlassFormatters.getBeaufortScale(windSpeedKmh)

    val needle = com.skyglass.app.ui.styles.smoothAngle(windDeg)
    GlassContainer {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tr("Wind Compass & Gusts"),
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Speed: ${SkyGlassFormatters.formatWind(windSpeedKmh, windUnit)} ($dirLabel)",
                    color = Color.White,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Max Gusts: ${SkyGlassFormatters.formatWind(windGustsKmh, windUnit)}",
                    color = Color(0xFF7DD3FC),
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = "Beaufort Force $beaufortNum • $beaufortName",
                    color = Color.White.copy(alpha = 0.78f),
                    style = MaterialTheme.typography.bodySmall
                )
            }

            // Visual Compass Dial
            Box(
                modifier = Modifier.size(92.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val radius = size.minDimension / 2f - 4.dp.toPx()

                    drawCircle(
                        color = Color.White.copy(alpha = 0.25f),
                        radius = radius,
                        center = center,
                        style = Stroke(width = 2.dp.toPx())
                    )
                    val rad = Math.toRadians(needle - 90.0)
                    val tip = Offset(
                        center.x + (radius * 0.75f) * kotlin.math.cos(rad).toFloat(),
                        center.y + (radius * 0.75f) * kotlin.math.sin(rad).toFloat()
                    )
                    drawLine(Color(0xFF38BDF8), center, tip, strokeWidth = 4.dp.toPx(), cap = StrokeCap.Round)
                    drawCircle(Color.White, radius = 4.dp.toPx(), center = center)
                }
                Text("N", color = Color.White, fontSize = 10.sp, modifier = Modifier.align(Alignment.TopCenter).padding(top = 6.dp))
            }
        }
    }
}

@Composable
private fun CardTitle(text: String) {
    Text(text, color = Color.White, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
}

@Composable
private fun AlertThresholdAndHistoryCard(
    bundle: WeatherBundle,
    prefs: UserPreferences,
    onUpdatePrefs: ((UserPreferences) -> UserPreferences) -> Unit
) {
    GlassContainer {
        CardTitle("Wind Alert: ${prefs.windAlertThresholdKmh} km/h")
        Slider(
            value = prefs.windAlertThresholdKmh.toFloat(),
            onValueChange = { v -> onUpdatePrefs { it.copy(windAlertThresholdKmh = v.roundToInt()) } },
            valueRange = 15f..90f
        )
        val active = bundle.alerts.map { it.title } +
            if (bundle.current.windSpeedKmh >= prefs.windAlertThresholdKmh) listOf("Wind above your threshold") else emptyList()
        Text(if (active.isEmpty()) "No active alerts" else active.joinToString("\n"), color = Color.White)
    }
}

@Composable
private fun SkyThemePackSelectorCard(selectedPack: SkyThemePack, onSelectPack: (SkyThemePack) -> Unit) {
    GlassContainer {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            CardTitle("Sky Theme")
            Text(
                text = "${SkyThemePack.values().size} styles",
                color = Color.White.copy(alpha = 0.65f),
                fontSize = 11.sp
            )
        }
        Text(
            text = "Choose a gradient for your weather dashboard",
            color = Color.White.copy(alpha = 0.72f),
            fontSize = 12.sp
        )
        Spacer(Modifier.height(10.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            itemsIndexed(SkyThemePack.values().toList()) { _, pack ->
                val selected = pack == selectedPack
                Column(
                    modifier = Modifier
                        .width(116.dp)
                        .clip(RoundedCornerShape(17.dp))
                        .background(if (selected) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.12f))
                        .border(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) Color.White else Color.White.copy(alpha = 0.22f),
                            shape = RoundedCornerShape(17.dp)
                        )
                        .clickable { onSelectPack(pack) }
                        .padding(7.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Brush.verticalGradient(pack.colors))
                    ) {
                        Row(
                            modifier = Modifier.align(Alignment.BottomEnd).padding(7.dp),
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            pack.colors.take(3).forEach { swatch ->
                                Box(
                                    Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(swatch)
                                        .border(1.dp, Color.White.copy(alpha = 0.7f), CircleShape)
                                )
                            }
                        }
                        if (selected) {
                            Surface(
                                modifier = Modifier.align(Alignment.TopEnd).padding(5.dp),
                                shape = CircleShape,
                                color = Color.White
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Selected",
                                    tint = Color(0xFF0F172A),
                                    modifier = Modifier.padding(3.dp).size(13.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = pack.label,
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1
                    )
                }
            }
        }
        Text(
            text = "Selected: ${selectedPack.label}",
            color = Color.White.copy(alpha = 0.72f),
            fontSize = 11.sp
        )
    }
}

@Composable
private fun WeatherTriviaAndAboutCard(bundle: WeatherBundle) {
    GlassContainer {
        CardTitle("Did you know?")
        Text(
            "Dew point shows how muggy air feels. Right now it is ${bundle.current.dewPointC.roundToInt()}°C.",
            color = Color.White
        )
        Text("Sky Glass • Data by Open-Meteo", color = Color.White.copy(alpha = 0.7f), fontSize = 11.sp)
    }
}
