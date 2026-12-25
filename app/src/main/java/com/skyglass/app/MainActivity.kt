package com.skyglass.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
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
import com.skyglass.app.ui.screens.SkyGlassMainScreen
import com.skyglass.app.ui.screens.WeatherShareHelper
import com.skyglass.app.ui.viewmodel.SkyGlassViewModel
import com.skyglass.app.work.WeatherSyncWorker

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        WeatherSyncWorker.schedule(applicationContext, dataSaver = false)

        setContent {
            MaterialTheme {
                val vm: SkyGlassViewModel = viewModel()
                val state by vm.uiState.collectAsStateWithLifecycle()
                val context = LocalContext.current
                var showRadar by remember { mutableStateOf(false) }

                LaunchedEffect(state.preferences.dataSaver) {
                    WeatherSyncWorker.schedule(applicationContext, state.preferences.dataSaver)
                }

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
                        SkyGlassMainScreen(viewModel = vm)

                        if (state.weather != null) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .navigationBarsPadding()
                                    .padding(16.dp)
                            ) {
                                androidx.compose.foundation.layout.Column(
                                    horizontalAlignment = Alignment.End,
                                    verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp)
                                ) {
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
