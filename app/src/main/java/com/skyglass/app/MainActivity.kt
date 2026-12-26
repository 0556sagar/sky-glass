package com.skyglass.app

import com.skyglass.app.ui.components.LocalHindi
import com.skyglass.app.domain.model.AppLanguage

import android.Manifest
import androidx.compose.material.icons.rounded.VolumeUp
import com.skyglass.app.utils.SkyGlassFormatters
import com.skyglass.app.utils.VoiceBriefingHelper
import android.os.Build
import androidx.activity.result.contract.ActivityResultContracts

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.skyglass.app.ui.screens.LiveRadarScreen
import com.skyglass.app.ui.screens.SkyGlassDashboardScreen
import com.skyglass.app.ui.screens.WeatherShareHelper
import com.skyglass.app.ui.viewmodel.SkyGlassViewModel
import com.skyglass.app.work.WeatherSyncWorker

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        val initialShortcut = intent?.getStringExtra("shortcut_route")
        WeatherSyncWorker.schedule(applicationContext, dataSaver = false)
        com.skyglass.app.work.EarthquakeWorker.schedule(applicationContext)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerForActivityResult(ActivityResultContracts.RequestPermission()) {}
                .launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        setContent {
            MaterialTheme {
                val vm: SkyGlassViewModel = viewModel()
                val state by vm.uiState.collectAsStateWithLifecycle()
                val context = LocalContext.current
                val voice = remember { VoiceBriefingHelper(applicationContext) }
                DisposableEffect(Unit) { onDispose { voice.shutdown() } }
                var showRadar by remember { mutableStateOf(initialShortcut == "radar") }

                LaunchedEffect(state.preferences.dataSaver) {
                    WeatherSyncWorker.schedule(applicationContext, state.preferences.dataSaver)
                }

                CompositionLocalProvider(LocalHindi provides (state.preferences.language == AppLanguage.HINDI)) {
                    if (showRadar && state.weather != null) {
                        LiveRadarScreen(
                            latitude = state.weather!!.latitude,
                            longitude = state.weather!!.longitude,
                            locationName = state.weather!!.locationName,
                            isOffline = state.weather!!.isOfflineCache,
                            onBack = { showRadar = false }
                        )
                    } else {
                        Box(modifier = Modifier.fillMaxSize()) {
                            // ✅ NEW GLASSMORPHIC DASHBOARD UI
                            SkyGlassDashboardScreen(
                                onSettingsClick = {
                                    // Future step: settings sheet / screen open yahan se hoga
                                }
                            )

                            if (state.weather != null) {
                                if (state.preferences.showQuickButtons) Column(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .navigationBarsPadding()
                                        .padding(16.dp),
                                    horizontalAlignment = Alignment.End,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    SmallFloatingActionButton(
                                        onClick = {
                                            state.weather?.let { w ->
                                                val p = state.preferences
                                                val hindi = p.language == AppLanguage.HINDI
                                                val temp = SkyGlassFormatters.formatTemp(w.current.tempC, p.tempUnit)
                                                val cond = SkyGlassFormatters.getWmoCondition(w.current.weatherCode, p.language)
                                                val rain = w.daily.firstOrNull()?.precipProbMax ?: 0
                                                voice.speak(
                                                    if (hindi) "${w.locationName} में अभी तापमान $temp है, $cond। आज बारिश की संभावना $rain प्रतिशत है।"
                                                    else "It is $temp in ${w.locationName}, $cond. Chance of rain today is $rain percent.",
                                                    hindi
                                                )
                                            }
                                        },
                                        containerColor = Color(0xFF1E293B),
                                        contentColor = Color.White
                                    ) {
                                        Icon(Icons.Rounded.VolumeUp, contentDescription = "Voice briefing")
                                    }

                                    SmallFloatingActionButton(
                                        onClick = {
                                            WeatherShareHelper.shareWeatherCard(
                                                context = context,
                                                bundle = state.weather!!,
                                                prefs = state.preferences
                                            )
                                        },
                                        containerColor = Color(0xFF1E293B),
                                        contentColor = Color.White
                                    ) {
                                        Icon(Icons.Rounded.Share, contentDescription = "Share Weather Card")
                                    }

                                    FloatingActionButton(
                                        onClick = { showRadar = true },
                                        containerColor = Color(0xFF38BDF8),
                                        contentColor = Color.Black
                                    ) {
                                        Icon(Icons.Rounded.Radar, contentDescription = "Open Live Radar")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
