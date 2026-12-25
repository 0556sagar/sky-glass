package com.skyglass.app.ui.screens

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

    var showCityDialog by remember { mutableStateOf(initialRoute == "cities") }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var show14DayForecast by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.onPermissionResult()
    }

    LaunchedEffect(Unit) {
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
            listState.animateScrollToItem(6)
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

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(skyGradient)
    ) {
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

                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        top = 8.dp,
                        bottom = 96.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // 1. Safe Status-Bar Padded Header
                    item {
                        TopLocationHeader(
                            cityName = bundle.locationName,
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
                        HeroTemperatureSection(
                            bundle = bundle,
                            prefs = prefs
                        )
                    }

                    // 5. Interactive 24H Temp + Rain Combo Graph
                    item {
                        InteractiveTempRainComboCard(
                            hourly24 = bundle.hourly.take(24),
                            prefs = prefs
                        )
                    }

                    // 6. 72H Hourly Forecast Strip
                    item {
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
                    item {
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
