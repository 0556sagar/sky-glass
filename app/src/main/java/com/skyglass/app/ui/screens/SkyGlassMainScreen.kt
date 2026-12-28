package com.skyglass.app.ui.screens

import kotlinx.coroutines.launch
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.graphics.graphicsLayer
import com.skyglass.app.ui.components.WeatherAnimationCanvas


import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import com.skyglass.app.ui.components.tr

import com.skyglass.app.ui.components.SkyThemePack
import com.skyglass.app.ui.styles.*
import com.skyglass.app.ui.components.SkyGlassAllInOneExtensionSection

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.skyglass.app.domain.engine.SkyIntelligenceReport
import com.skyglass.app.domain.model.*
import com.skyglass.app.ui.components.InteractiveTempRainComboCard
import com.skyglass.app.ui.components.AtmosphereSnapshotCard
import com.skyglass.app.ui.components.PollenAndAllergyCard
import com.skyglass.app.ui.components.WeeklySummaryAndDiagnosticsCard
import com.skyglass.app.ui.viewmodel.SkyGlassViewModel
import com.skyglass.app.utils.SkyGlassFormatters
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun SkyGlassMainScreen(
    viewModel: SkyGlassViewModel = viewModel(),
    initialRoute: String? = null
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val listState = rememberLazyListState()
    val screenScope = rememberCoroutineScope()

    var showCityDialog by remember { mutableStateOf(initialRoute == "cities") }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var show14DayForecast by remember { mutableStateOf(false) }
    var selectedPack by remember { mutableStateOf(SkyThemePack.DEFAULT) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.onPermissionResult()
    }

    LaunchedEffect(state.needsLocationPermission) {
        if (state.needsLocationPermission) {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    LaunchedEffect(initialRoute, state.weather != null) {
        if (initialRoute == "aqi" && state.weather != null) {
            val banner = if (state.needsLocationPermission || state.needsGpsEnable || state.errorMessage != null) 1 else 0
            listState.animateScrollToItem(8 + banner + (state.weather?.alerts?.size ?: 0))
        }
    }

    val skyGradient = remember(
        state.weather?.current?.weatherCode,
        state.weather?.current?.isDay,
        state.preferences.themeMode
    ) {
        getDynamicSkyBrush(
            code = state.weather?.current?.weatherCode ?: 0,
            isDay = state.weather?.current?.isDay ?: true,
            themeMode = state.preferences.themeMode
        )
    }

    val uiStyle = state.preferences.uiStyle
    var tab by remember { mutableStateOf(0) }
    val style = uiStyle.spec
    val systemContext = androidx.compose.ui.platform.LocalContext.current
    val system24 = android.text.format.DateFormat.is24HourFormat(systemContext)
    LaunchedEffect(state.preferences.followSystemTime, system24) {
        if (state.preferences.followSystemTime && state.preferences.use24Hour != system24)
            viewModel.updatePreferences { it.copy(use24Hour = system24) }
    }

    CompositionLocalProvider(LocalUiStyle provides uiStyle) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(when {
                selectedPack != SkyThemePack.DEFAULT -> Brush.verticalGradient(selectedPack.colors)
                style.bg != null -> Brush.verticalGradient(style.bg)
                else -> skyGradient
            })
    ) {
        SceneLayer(style.scene, state.weather?.current?.isDay ?: true)
        if (uiStyle == UiStyle.CLASSIC) state.weather?.let { DriftingClouds(it.current.cloudCoverPercent) }
        val cityFade = remember { androidx.compose.animation.core.Animatable(1f) }
        LaunchedEffect(state.weather?.locationName, uiStyle) {
            if (uiStyle == UiStyle.CLASSIC) {
                cityFade.snapTo(0f)
                cityFade.animateTo(1f, androidx.compose.animation.core.tween(700))
            } else {
                // Non-classic dashboards must never inherit a partially completed
                // classic city-transition animation after process recreation.
                cityFade.snapTo(1f)
            }
        }
        if (selectedPack == SkyThemePack.DEFAULT && uiStyle == UiStyle.CLASSIC) {
            state.weather?.let { w ->
                WeatherAnimationCanvas(
                    weatherCode = w.current.weatherCode,
                    isDay = w.current.isDay,
                    oledBlackMode = state.preferences.themeMode == AppThemeMode.AMOLED,
                    windSpeedKmh = w.current.windSpeedKmh.toFloat(),
                    windDirectionDeg = w.current.windDirectionDeg.toFloat(),
                    dustLevel = w.airQuality.dustUgM3.toFloat(),
                    kpIndex = 0f,
                    particlesEnabled = !state.preferences.dataSaver,
                    batterySaver = state.preferences.dataSaver
                )
            }
        }

        when {
            state.isLoading && state.weather == null -> {
                ShimmerLoadingSkeleton()
            }
            state.weather == null && state.errorMessage != null -> {
                ErrorRetryScreen(
                    message = state.errorMessage ?: "Unable to load weather",
                    onRetry = { viewModel.refreshWeather(true) },
                    onPickCity = { showCityDialog = true }
                )
            }
            state.weather != null -> {
                val bundle = state.weather!!
                val prefs = state.preferences

                val cities = state.savedCities
                val current = cities.indexOfFirst { it.name == bundle.locationName }
                val swipe = if (uiStyle == UiStyle.CLASSIC && cities.size > 1) Modifier.pointerInput(cities, current) {
                    var dragged = 0f
                    detectHorizontalDragGestures(
                        onDragStart = { dragged = 0f },
                        onDragEnd = {
                            if (kotlin.math.abs(dragged) > 120f) {
                                val next = (current.coerceAtLeast(0) + if (dragged < 0) 1 else -1).mod(cities.size)
                                viewModel.selectManualCity(cities[next])
                            }
                        }
                    ) { _, amount -> dragged += amount }
                } else Modifier

                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize().then(swipe).graphicsLayer {
                        // The legacy city transition is only used by Classic UI.
                        // Other styles stay fully visible even while preferences hydrate.
                        alpha = if (uiStyle == UiStyle.CLASSIC) cityFade.value else 1f
                        translationX = if (uiStyle == UiStyle.CLASSIC) (1f - cityFade.value) * 120f else 0f
                    },
                    contentPadding = PaddingValues(
                        top = 8.dp,
                        bottom = 140.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // 1. Safe Status-Bar Padded Header
                    item {
                        TopLocationHeader(
                            cityName = bundle.locationName,
                            uiStyle = uiStyle,
                            lastUpdatedMillis = bundle.lastUpdatedEpochMillis,
                            isOffline = bundle.isOfflineCache,
                            isGps = prefs.useGps,
                            use24Hour = prefs.use24Hour,
                            lang = prefs.language,
                            isRefreshing = state.isRefreshing,
                            onLocationClick = { showCityDialog = true },
                            onRefreshClick = { viewModel.refreshWeather(true) },
                            onSettingsClick = { showSettingsSheet = true }
                        )
                    }

                    if (tab != 0) {
                        item {
                            when (tab) {
                                1 -> StylesScreen(
                                    current = prefs.uiStyle,
                                    onPick = { picked ->
                                        selectedPack = SkyThemePack.DEFAULT
                                        viewModel.setUiStyle(picked)
                                    },
                                    onDone = {
                                        tab = 0
                                        screenScope.launch { listState.animateScrollToItem(0) }
                                    }
                                )
                                3 -> CitiesScreen(state.savedCities, bundle, { viewModel.selectManualCity(it); tab = 0 }) { showCityDialog = true }
                                4 -> ClockScreen(prefs)
                                else -> FeedbackScreen(bundle.locationName)
                            }
                        }
                        return@LazyColumn
                    }

                    // 2. Permission / GPS / Offline Banners
                    if (state.needsLocationPermission || state.needsGpsEnable || state.errorMessage != null) {
                        item {
                            StatusAlertBanner(
                                needsPermission = state.needsLocationPermission,
                                needsGps = state.needsGpsEnable,
                                message = state.locationBannerMessage ?: state.errorMessage ?: "",
                                onRequestPermission = {
                                    permissionLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.ACCESS_FINE_LOCATION,
                                            Manifest.permission.ACCESS_COARSE_LOCATION
                                        )
                                    )
                                },
                                onOpenGpsSettings = {
                                    context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                                },
                                onOpenAppSettings = {
                                    val intent = Intent(
                                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                        Uri.fromParts("package", context.packageName, null)
                                    )
                                    context.startActivity(intent)
                                },
                                onRetry = { viewModel.refreshWeather(true) }
                            )
                        }
                    }

                    // 3. Severe Weather Alerts Banner
                    if (bundle.alerts.isNotEmpty()) {
                        items(bundle.alerts) { alert ->
                            SevereAlertCard(alert)
                        }
                    }

                    // 4. Hero Temperature & Expandable Live Pill
                    item {
                        if (uiStyle == UiStyle.CLASSIC) HeroTemperatureSection(bundle = bundle, prefs = prefs)
                        else LayoutTop(bundle, prefs, uiStyle, state.savedCities) { viewModel.selectManualCity(it) }
                    }

                    if (uiStyle != UiStyle.CLASSIC) item { StyleForecast(bundle, prefs, uiStyle) }

                    item { CurrentDetailsCard(bundle, prefs) }

                    // Live comfort, air and daylight summary
                    item { AtmosphereSnapshotCard(bundle = bundle, prefs = prefs) }

                    // 5. Interactive 24H Temp + Rain Combo Graph
                    item {
                        InteractiveTempRainComboCard(
                            hourly24 = bundle.hourly.take(24),
                            prefs = prefs
                        )
                    }

                    // 6. 72H Hourly Forecast Strip
                    if (uiStyle == UiStyle.CLASSIC) item {
                        HourlyForecastCard(
                            hourly = bundle.hourly,
                            prefs = prefs
                        )
                    }

                    // 7. 24H Rain Probability Card
                    item {
                        RainProbabilityCard(
                            hourly = bundle.hourly.take(24),
                            use24Hour = prefs.use24Hour
                        )
                    }

                    // 8. 7-Day / 14-Day Aligned Forecast Card
                    if (uiStyle == UiStyle.CLASSIC) item {
                        DailyForecastCard(
                            dailyList = if (show14DayForecast) bundle.daily else bundle.daily.take(7),
                            show14Day = show14DayForecast,
                            onToggle14Day = { show14DayForecast = !show14DayForecast },
                            prefs = prefs
                        )
                    }

                    // 9. CPCB / US Air Quality + Sub-Pollutants Card
                    item {
                        AirQualityCard(
                            aqiData = bundle.airQuality,
                            standard = prefs.aqiStandard,
                        )
                    }

                    item { PollenAndAllergyCard(bundle.airQuality) }
                    item { LifestyleCard(bundle, prefs) }
                    item { AlertHistoryCard(state.alertLog) }

                    state.skyReport?.let { report ->
                        item { SunMoonCard(report, bundle, prefs.use24Hour) }
                        item { SkyDetailsCard(bundle, report, prefs) }
                    }

                    item {
                        SkyGlassAllInOneExtensionSection(
                            bundle = bundle,
                            prefs = prefs,
                            selectedPack = selectedPack,
                            onSelectPack = { selectedPack = it },
                            onUpdatePrefs = viewModel::updatePreferences
                        )
                    }

                    item {
                        WeeklySummaryAndDiagnosticsCard(
                            bundle = bundle,
                            hasGpsPermission = !state.needsLocationPermission,
                            gpsAccuracyMeters = state.gpsAccuracyMeters
                        )
                    }
                }
            }
        }
        if (uiStyle == UiStyle.CLASSIC && state.savedCities.size > 1) {
            Row(Modifier.align(Alignment.TopCenter).statusBarsPadding(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                state.savedCities.forEach { city ->
                    Box(Modifier.size(7.dp).clip(RoundedCornerShape(4.dp))
                        .background(Color.White.copy(alpha = if (city.name == state.weather?.locationName) 1f else 0.4f)))
                }
            }
        }
        if (state.weather != null) {
            StyleBottomBar(tab, { tab = it; }, Modifier.align(Alignment.BottomCenter), uiStyle)
            if (uiStyle != UiStyle.CLASSIC && !state.preferences.onboardingDone) Onboarding { viewModel.updatePreferences { it.copy(onboardingDone = true) } }
        }
    }

    }

    LaunchedEffect(state.preferences.syncHours, state.preferences.dataSaver) {
        com.skyglass.app.work.WeatherSyncWorker.schedule(systemContext.applicationContext, state.preferences.dataSaver, state.preferences.syncHours)
    }
    QuakeWatch(state.preferences, state.weather)
    Aperture()

    if (showCityDialog) {
        CityDialog(
            saved = state.savedCities,
            results = state.searchResults,
            searching = state.isSearchingCity,
            onSearch = viewModel::searchCities,
            onSelect = { viewModel.selectManualCity(it); showCityDialog = false },
            onRemove = { viewModel.removeSavedCity(it) },
            onUseGps = { viewModel.enableGpsMode(); showCityDialog = false },
            onDismiss = { showCityDialog = false }
        )
    }

    if (showSettingsSheet) {
        SettingsDialog(state.preferences, viewModel::updatePreferences) { showSettingsSheet = false }
    }
}

@Composable
fun GlassContainer(content: @Composable ColumnScope.() -> Unit) {
    val activeStyle = LocalUiStyle.current
    val spec = activeStyle.spec
    val radius = when (activeStyle) {
        UiStyle.AMOLED_MINIMAL, UiStyle.MONOCHROME, UiStyle.EDITORIAL, UiStyle.PAPER_FORECAST -> 2
        UiStyle.BOLD_GRID, UiStyle.CYBER_GRID -> 7
        UiStyle.TORONTO, UiStyle.FROSTED, UiStyle.CRYSTAL_GLASS, UiStyle.ATMOSPHERIC -> 32
        else -> spec.radius
    }
    val shape = RoundedCornerShape(radius.dp)
    val surface = when (activeStyle) {
        UiStyle.AMOLED_MINIMAL, UiStyle.MONOCHROME -> Color(0xFF090909)
        UiStyle.DARK_CARDS -> Color(0xFF222226)
        UiStyle.EDITORIAL -> Color(0xFF211F1B)
        UiStyle.PAPER_FORECAST -> Color(0xFF332D27)
        UiStyle.NEON_PULSE -> Color(0x4422D3EE)
        UiStyle.CYBER_GRID -> Color(0x5522D3EE)
        UiStyle.BENTO -> Color(0xFF161D33)
        UiStyle.TILE_DECK -> Color(0x59201A55)
        UiStyle.LAVENDER_DREAM -> Color(0x555E3A9E)
        UiStyle.DESERT_DUSK -> Color(0x557C2D12)
        UiStyle.MINT_FRESH -> Color(0x5534D399)
        UiStyle.FOREST -> Color(0x55304725)
        UiStyle.OCEAN_DEPTH -> Color(0x5538BDF8)
        UiStyle.SOLAR_GLOW -> Color(0x44F59E0B)
        else -> spec.card
    }
    val stroke = when (activeStyle) {
        UiStyle.BOLD_GRID, UiStyle.CYBER_GRID, UiStyle.NEON_PULSE -> 2.dp
        UiStyle.EDITORIAL, UiStyle.PAPER_FORECAST -> 1.5.dp
        UiStyle.AMOLED_MINIMAL -> 0.dp
        else -> 1.dp
    }
    val padding = when (activeStyle) {
        UiStyle.BOLD_GRID, UiStyle.CYBER_GRID -> 12.dp
        UiStyle.AMOLED_MINIMAL, UiStyle.MONOCHROME -> 14.dp
        UiStyle.EDITORIAL, UiStyle.PAPER_FORECAST -> 18.dp
        UiStyle.FROSTED, UiStyle.CRYSTAL_GLASS, UiStyle.ATMOSPHERIC -> 20.dp
        else -> 16.dp
    }
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
            .clip(shape).background(surface)
            .then(if (stroke > 0.dp) Modifier.border(stroke, spec.border, shape) else Modifier)
            .padding(padding),
        content = content
    )
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun <T> ChoiceRow(label: String, options: List<T>, selected: T, name: (T) -> String, onPick: (T) -> Unit) {
    Text(tr(label))
    Row(Modifier.horizontalScroll(rememberScrollState())) {
        options.forEach { option ->
            FilterChip(selected = option == selected, onClick = { onPick(option) }, label = { Text(name(option)) })
            Spacer(Modifier.width(6.dp))
        }
    }
}

private val White70 = Color.White.copy(alpha = 0.7f)

private fun getDynamicSkyBrush(code: Int, isDay: Boolean, themeMode: AppThemeMode): Brush {
    val colors = when {
        themeMode == AppThemeMode.AMOLED -> listOf(Color.Black, Color.Black)
        themeMode == AppThemeMode.LIGHT -> listOf(Color(0xFF38BDF8), Color(0xFF0369A1))
        themeMode == AppThemeMode.DARK || !isDay -> listOf(Color(0xFF0F172A), Color(0xFF1E1B4B))
        code >= 51 -> listOf(Color(0xFF334155), Color(0xFF0F172A))
        else -> listOf(Color(0xFF0284C7), Color(0xFF1E3A8A))
    }
    return Brush.verticalGradient(colors)
}

@Composable
private fun ErrorRetryScreen(message: String, onRetry: () -> Unit, onPickCity: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(message, color = Color.White, textAlign = TextAlign.Center)
        Button(onClick = onRetry) { Text("Retry") }
        TextButton(onClick = onPickCity) { Text("Choose a city", color = Color.White) }
    }
}

@Composable
private fun TopLocationHeader(
    cityName: String,
    uiStyle: UiStyle,
    lastUpdatedMillis: Long,
    isOffline: Boolean,
    isGps: Boolean,
    use24Hour: Boolean,
    lang: AppLanguage,
    isRefreshing: Boolean,
    onLocationClick: () -> Unit,
    onRefreshClick: () -> Unit,
    onSettingsClick: () -> Unit
) {
    val accent = when (uiStyle) {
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
        else -> Color(0xFF7DD3FC)
    }
    val label = SkyGlassFormatters.formatUpdatedLabel(lastUpdatedMillis, use24Hour, lang)
    val status = if (isOffline) "$label • Offline" else label
    val compact = uiStyle in setOf(UiStyle.AMOLED_MINIMAL, UiStyle.MONOCHROME, UiStyle.EDITORIAL, UiStyle.PAPER_FORECAST,
        UiStyle.TERMINAL, UiStyle.AERO_BOARD)
    val pill = uiStyle in setOf(UiStyle.TORONTO, UiStyle.FROSTED, UiStyle.CRYSTAL_GLASS, UiStyle.ATMOSPHERIC,
        UiStyle.MINT_FRESH, UiStyle.ORBITAL, UiStyle.NORDIC_AIR, UiStyle.TIDAL_WAVE, UiStyle.SUNROOM)
    Row(
        Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 16.dp, vertical = if (compact) 4.dp else 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (uiStyle == UiStyle.EDITORIAL || uiStyle == UiStyle.PAPER_FORECAST) {
            Text(if (uiStyle == UiStyle.EDITORIAL) "01 /" else "I.", color = accent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(10.dp))
        }
        Column(Modifier.weight(1f).clickable(onClick = onLocationClick)) {
            Text((if (isGps) "⌖ " else "") + cityName, color = Color.White, fontSize = if (compact) 18.sp else 20.sp,
                fontWeight = if (compact) FontWeight.Medium else FontWeight.Bold)
            Text(status, color = Color.White.copy(alpha = 0.7f), fontSize = 11.sp)
        }
        if (pill) {
            Row(Modifier.clip(RoundedCornerShape(30.dp)).background(Color.White.copy(alpha = 0.12f))
                .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(30.dp)).padding(horizontal = 4.dp)) {
                IconButton(onClick = onRefreshClick, enabled = !isRefreshing) {
                    Icon(Icons.Rounded.Refresh, "Refresh", tint = accent)
                }
                IconButton(onClick = onSettingsClick) {
                    Icon(Icons.Rounded.Settings, "Settings", tint = accent)
                }
            }
        } else if (uiStyle == UiStyle.BOLD_GRID || uiStyle == UiStyle.CYBER_GRID || uiStyle == UiStyle.TILE_DECK) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IconButton(onClick = onRefreshClick, enabled = !isRefreshing) { Icon(Icons.Rounded.Refresh, "Refresh", tint = accent) }
                Box(Modifier.width(24.dp).height(2.dp).background(accent))
            }
            IconButton(onClick = onSettingsClick) { Icon(Icons.Rounded.Settings, "Settings", tint = accent) }
        } else {
            IconButton(onClick = onRefreshClick, enabled = !isRefreshing) {
                Icon(Icons.Rounded.Refresh, "Refresh", tint = accent)
            }
            IconButton(onClick = onSettingsClick) {
                Icon(Icons.Rounded.Settings, "Settings", tint = accent)
            }
        }
    }
}

@Composable
private fun StatusAlertBanner(
    needsPermission: Boolean,
    needsGps: Boolean,
    message: String,
    onRequestPermission: () -> Unit,
    onOpenGpsSettings: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onRetry: () -> Unit
) {
    GlassContainer {
        Text(message, color = Color.White)
        Row {
            when {
                needsPermission -> {
                    TextButton(onClick = onRequestPermission) { Text("Allow", color = Color.White) }
                    TextButton(onClick = onOpenAppSettings) { Text("App settings", color = Color.White) }
                }
                needsGps -> TextButton(onClick = onOpenGpsSettings) { Text("Turn on GPS", color = Color.White) }
                else -> TextButton(onClick = onRetry) { Text("Retry", color = Color.White) }
            }
        }
    }
}

@Composable
private fun SevereAlertCard(alert: WeatherAlertItem) {
    GlassContainer {
        Text("⚠️ ${alert.title}", color = Color(0xFFFCA5A5), fontWeight = FontWeight.Bold)
        Text(alert.description, color = Color.White)
    }
}

@Composable
private fun HeroTemperatureSection(bundle: WeatherBundle, prefs: UserPreferences) {
    var expanded by remember { mutableStateOf(false) }
    val c = bundle.current
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(SkyGlassFormatters.getWmoEmoji(c.weatherCode, c.isDay), fontSize = 48.sp)
        Text(SkyGlassFormatters.formatTemp(c.tempC, prefs.tempUnit, true), color = Color.White, fontSize = 72.sp)
        Text(SkyGlassFormatters.getWmoCondition(c.weatherCode, prefs.language), color = Color.White)
        Text("Feels like ${SkyGlassFormatters.formatTemp(c.feelsLikeC, prefs.tempUnit)}", color = White70)
        TextButton(onClick = { expanded = !expanded }) { Text("● Live", color = Color(0xFF4ADE80)) }
        AnimatedVisibility(expanded) {
            Text(
                "Humidity ${c.humidityPercent}% • Wind ${SkyGlassFormatters.formatWind(c.windSpeedKmh, prefs.windUnit)} • " +
                    SkyGlassFormatters.formatPressure(c.pressureHpa, prefs.pressureUnit),
                color = White70, fontSize = 13.sp
            )
        }
    }
}

@Composable
private fun HourlyForecastCard(hourly: List<HourlyPoint>, prefs: UserPreferences) {
    GlassContainer {
        Text(tr("72-Hour Forecast"), color = Color.White, fontWeight = FontWeight.Bold)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            items(hourly) { h ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(SkyGlassFormatters.formatEpochTime(h.epochSeconds, prefs.use24Hour), color = White70, fontSize = 11.sp)
                    Text(SkyGlassFormatters.getWmoEmoji(h.weatherCode, h.isDay), fontSize = 20.sp)
                    Text(SkyGlassFormatters.formatTemp(h.tempC, prefs.tempUnit), color = Color.White)
                    Text("${h.precipProbPercent}%", color = Color(0xFF7DD3FC), fontSize = 11.sp)
                    Text(SkyGlassFormatters.formatWind(h.windSpeedKmh, prefs.windUnit), color = White70, fontSize = 10.sp)
                }
            }
        }
    }
}

@Composable
private fun RainProbabilityCard(hourly: List<HourlyPoint>, use24Hour: Boolean) {
    GlassContainer {
        Text(tr("Rain Chance (24h)"), color = Color.White, fontWeight = FontWeight.Bold)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(hourly) { h ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("${h.precipProbPercent}%", color = Color.White, fontSize = 10.sp)
                    Box(
                        Modifier.width(10.dp).height(50.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.BottomCenter) {
                        // 5dp stub keeps 0% visible
                        Box(
                            Modifier.width(10.dp)
                                .height((h.precipProbPercent / 2).coerceIn(5, 50).dp)
                                .clip(CircleShape)
                                .background(Color(0xFF38BDF8))
                        )
                    }
                    Text(SkyGlassFormatters.formatEpochTime(h.epochSeconds, use24Hour), color = White70, fontSize = 9.sp)
                }
            }
        }
    }
}

@Composable
private fun DailyForecastCard(
    dailyList: List<DailyPoint>,
    show14Day: Boolean,
    onToggle14Day: () -> Unit,
    prefs: UserPreferences
) {
    GlassContainer {
        TextButton(onClick = onToggle14Day) {
            Text(if (show14Day) "14-Day Forecast ▲" else "7-Day Forecast ▼", color = Color.White)
        }
        dailyList.forEachIndexed { i, d ->
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                val day = SkyGlassFormatters.formatDayName(d.dateIso.toLongOrNull() ?: 0L, i, prefs.language)
                Text(day, color = Color.White, modifier = Modifier.weight(1.2f))
                Text(SkyGlassFormatters.getWmoEmoji(d.weatherCode, true), modifier = Modifier.weight(0.6f))
                Text("${d.precipProbMax}%", color = Color(0xFF7DD3FC), modifier = Modifier.weight(0.8f))
                Text(SkyGlassFormatters.formatTemp(d.minTempC, prefs.tempUnit), color = White70, modifier = Modifier.weight(0.7f))
                Canvas(Modifier.weight(1.2f).height(6.dp).padding(horizontal = 4.dp)) {
                    val low = dailyList.minOf { it.minTempC }
                    val span = (dailyList.maxOf { it.maxTempC } - low).coerceAtLeast(1.0)
                    val start = 0f
                    val end = ((d.maxTempC - low) / span).toFloat().coerceIn(0.08f, 1f) * size.width
                    drawRoundRect(Color.White.copy(alpha = 0.15f), cornerRadius = CornerRadius(size.height))
                    drawRoundRect(
                        Brush.horizontalGradient(listOf(Color(0xFF38BDF8), Color(0xFFF97316))),
                        topLeft = Offset(start, 0f), size = Size(end - start, size.height),
                        cornerRadius = CornerRadius(size.height)
                    )
                }
                Text(SkyGlassFormatters.formatTemp(d.maxTempC, prefs.tempUnit), color = Color.White, modifier = Modifier.weight(0.7f))
            }
        }
    }
}

@Composable
private fun AirQualityCard(aqiData: AirQualityData, standard: AqiStandard) {
    val info = SkyGlassFormatters.getAqiVisualInfo(aqiData, standard)
    GlassContainer {
        Text("Air Quality (${info.standardLabel})", color = Color.White, fontWeight = FontWeight.Bold)
        Text("${info.value} • ${info.category}", color = info.color, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Text(info.advice, color = Color.White)
        Text(
            "PM2.5 ${aqiData.pm25.roundToInt()} • PM10 ${aqiData.pm10.roundToInt()} • O₃ ${aqiData.o3.roundToInt()} • " +
                "NO₂ ${aqiData.no2.roundToInt()} • SO₂ ${aqiData.so2.roundToInt()} • CO ${aqiData.co.roundToInt()} µg/m³",
            color = White70, fontSize = 12.sp
        )
    }
}

@Composable
private fun SunMoonCard(report: SkyIntelligenceReport, bundle: WeatherBundle, use24Hour: Boolean) {
    GlassContainer {
        Text(tr("Sun & Moon"), color = Color.White, fontWeight = FontWeight.Bold)
        Canvas(Modifier.fillMaxWidth().height(90.dp)) {
            val pad = 10.dp.toPx()
            val rx = size.width / 2f - pad
            val ry = size.height - pad * 2
            val base = size.height - pad
            drawArc(
                Color.White.copy(alpha = 0.4f), 180f, 180f, false,
                topLeft = Offset(pad, base - ry), size = Size(rx * 2, ry * 2),
                style = Stroke(2.dp.toPx())
            )
            val a = PI * (1.0 - report.sunProgress.coerceIn(0f, 1f))
            drawCircle(
                if (report.isNight) Color(0xFFE5E7EB) else Color(0xFFFFD54F), 7.dp.toPx(),
                Offset(pad + rx + rx * cos(a).toFloat(), base - ry * sin(a).toFloat())
            )
        }
        Text("Golden hour: ${report.eveningGoldenHour}", color = Color.White)
        val (rise, set) = remember(bundle.latitude, bundle.longitude, bundle.lastUpdatedEpochMillis) {
            // midnight in the phone's time zone
            val midnight = java.util.Calendar.getInstance().apply {
                set(java.util.Calendar.HOUR_OF_DAY, 0); set(java.util.Calendar.MINUTE, 0); set(java.util.Calendar.SECOND, 0)
            }.timeInMillis / 1000
            com.skyglass.app.domain.engine.MoonTimes.riseSet(midnight, bundle.latitude, bundle.longitude)
        }
        fun time(t: Long?) = t?.let { java.text.SimpleDateFormat(if (use24Hour) "HH:mm" else "h:mm a", java.util.Locale.getDefault()).format(java.util.Date(it * 1000)) } ?: "none today"
        Text("Moonrise: ${time(rise)}  •  Moonset: ${time(set)}", color = Color.White)
        Text("Moon: ${report.moonPhaseName} (${report.moonIlluminationPercent}%)", color = Color.White)
        Text("Stargazing: ${report.stargazingLabel}", color = White70)
    }
}

@Composable
private fun CityDialog(
    saved: List<SavedCity>,
    results: List<SavedCity>,
    searching: Boolean,
    onSearch: (String) -> Unit,
    onSelect: (SavedCity) -> Unit,
    onRemove: (String) -> Unit,
    onUseGps: () -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr("Locations")) },
        text = {
            Column {
                OutlinedTextField(query, { query = it; onSearch(it) }, label = { Text(tr("Search city")) })
                if (searching) LinearProgressIndicator(Modifier.fillMaxWidth())
                LazyColumn(Modifier.heightIn(max = 300.dp)) {
                    val showSaved = query.isBlank()
                    items(if (showSaved) saved else results) { city ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                listOf(city.name, city.admin1, city.country).filter { it.isNotBlank() }.joinToString(", "),
                                Modifier.weight(1f).clickable { onSelect(city) }.padding(vertical = 10.dp)
                            )
                            if (showSaved) TextButton(onClick = { onRemove(city.id) }) { Text("✕") }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onUseGps) { Text(tr("Use GPS")) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(tr("Close")) } }
    )
}

@Composable
private fun SettingsDialog(
    prefs: UserPreferences,
    onUpdate: ((UserPreferences) -> UserPreferences) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr("Settings")) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                SettingToggle("Fahrenheit", prefs.tempUnit == TempUnit.FAHRENHEIT) { on ->
                    onUpdate { it.copy(tempUnit = if (on) TempUnit.FAHRENHEIT else TempUnit.CELSIUS) }
                }
                ChoiceRow("Wind", WindUnit.values().toList(), prefs.windUnit, { it.symbol }) { u -> onUpdate { it.copy(windUnit = u) } }
                ChoiceRow("Pressure", PressureUnit.values().toList(), prefs.pressureUnit, { it.symbol }) { u -> onUpdate { it.copy(pressureUnit = u) } }
                ChoiceRow("Theme", AppThemeMode.values().toList(), prefs.themeMode, { it.name.removePrefix("GLASS_").lowercase() }) { m -> onUpdate { it.copy(themeMode = m) } }
                SettingToggle("Earthquake warnings", prefs.quakeEnabled) { on -> onUpdate { it.copy(quakeEnabled = on) } }
                ChoiceRow("Minimum magnitude", listOf(3.0, 4.0, 5.0), prefs.quakeMinMag, { "$it+" }) { v -> onUpdate { it.copy(quakeMinMag = v) } }
                ChoiceRow("Alert radius", listOf(100, 250, 500, 1000), prefs.quakeRadiusKm, { "$it km" }) { v -> onUpdate { it.copy(quakeRadiusKm = v) } }
                val alarmContext = androidx.compose.ui.platform.LocalContext.current
                androidx.compose.material3.Button(onClick = {
                    com.skyglass.app.work.EarthquakeAlert.play(alarmContext)
                    com.skyglass.app.work.EarthquakeAlert.notify(alarmContext, com.skyglass.app.work.Quake("test", 5.0, "Test alert, not a real earthquake"))
                }) { Text("Test Earthquake Sound & Alert") }
                SettingToggle("Floating buttons", prefs.showQuickButtons) { on -> onUpdate { it.copy(showQuickButtons = on) } }
                SettingToggle("Haptics", prefs.hapticsEnabled) { on -> onUpdate { it.copy(hapticsEnabled = on) } }
                SettingToggle("Data saver", prefs.dataSaver) { on -> onUpdate { it.copy(dataSaver = on) } }
                ChoiceRow("Background sync", listOf(1, 2, 6, 12), prefs.syncHours, { "$it h" }) { v -> onUpdate { it.copy(syncHours = v) } }
                ChoiceRow("Wind alert above", listOf(25, 35, 50, 70), prefs.windAlertThresholdKmh, { "$it km/h" }) { v -> onUpdate { it.copy(windAlertThresholdKmh = v) } }
                val cacheContext = androidx.compose.ui.platform.LocalContext.current
                val scope = rememberCoroutineScope()
                androidx.compose.material3.TextButton(onClick = {
                    scope.launch {
                        com.skyglass.app.data.local.SkyGlassPreferencesStore(cacheContext).clearWeatherCache()
                        android.widget.Toast.makeText(cacheContext, "Cache cleared", android.widget.Toast.LENGTH_SHORT).show()
                    }
                }) { Text("Clear weather cache") }
                val timeContext = androidx.compose.ui.platform.LocalContext.current
                ChoiceRow("Time format", listOf("12-hour", "24-hour", "System"),
                    if (prefs.followSystemTime) "System" else if (prefs.use24Hour) "24-hour" else "12-hour", { it }) { v ->
                    val system = v == "System"
                    val is24 = if (system) android.text.format.DateFormat.is24HourFormat(timeContext) else v == "24-hour"
                    onUpdate { it.copy(followSystemTime = system, use24Hour = is24) }
                }
                SettingToggle("US AQI", prefs.aqiStandard == AqiStandard.US) { on ->
                    onUpdate { it.copy(aqiStandard = if (on) AqiStandard.US else AqiStandard.CPCB) }
                }
                SettingToggle("Hindi", prefs.language == AppLanguage.HINDI) { on ->
                    onUpdate { it.copy(language = if (on) AppLanguage.HINDI else AppLanguage.ENGLISH) }
                }
                SettingToggle("Data saver", prefs.dataSaver) { on -> onUpdate { it.copy(dataSaver = on) } }
                var showBackup by remember { mutableStateOf(false) }
                TextButton(onClick = { showBackup = true }) { Text(tr("Backup / Restore")) }
                if (showBackup) BackupDialog { showBackup = false }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(tr("Done")) } }
    )
}

@Composable
private fun SettingToggle(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(tr(label), Modifier.weight(1f))
        Switch(checked, onChange)
    }
}
