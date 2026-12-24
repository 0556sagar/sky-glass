package com.skyglass.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.skyglass.app.ui.components.DynamicIslandPill
import com.skyglass.app.ui.components.HourlyRainChart
import com.skyglass.app.ui.components.LiquidGlassCard
import com.skyglass.app.ui.components.WeatherAnimationCanvas
import com.skyglass.app.ui.screens.GlassSettingsSheet
import com.skyglass.app.ui.screens.SkyGlassSettings
import com.skyglass.app.utils.ProceduralAudioEngine
import com.skyglass.app.utils.rememberGyroGlintOffset
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val audioEngine = ProceduralAudioEngine()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val scope = rememberCoroutineScope()
            var settings by remember { mutableStateOf(SkyGlassSettings()) }
            var showSettings by remember { mutableStateOf(false) }
            val glintOffset by rememberGyroGlintOffset()

            LaunchedEffect(settings.ambientAudioOn, settings.sleepTimerMin) {
                if (settings.ambientAudioOn) {
                    audioEngine.start(scope, settings.sleepTimerMin)
                } else {
                    audioEngine.stop()
                }
            }

            Box(modifier = Modifier.fillMaxSize()) {
                WeatherAnimationCanvas(
                    weatherCode = 0,
                    isDay = true,
                    oledBlackMode = settings.oledBlackNight,
                    windSpeedKmh = 12f,
                    windDirectionDeg = 210f,
                    dustLevel = 20f,
                    kpIndex = 3f,
                    particlesEnabled = settings.particlesEnabled,
                    batterySaver = false
                )

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DynamicIslandPill(
                            alertTitle = if (settings.isHindi) "साफ़ आसमान • लाइव" else "Clear Sky • Live",
                            alertDetail = if (settings.isHindi) "अगले 48 घंटों में कोई गंभीर मौसम चेतावनी नहीं।" else "No severe weather alerts for the next 48 hours.",
                            isHazard = false,
                            isOffline = false,
                            cacheAgeMinutes = 0
                        )
                        IconButton(onClick = { showSettings = true }) {
                            Icon(Icons.Rounded.Settings, contentDescription = "Settings", tint = Color.White)
                        }
                    }

                    LiquidGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        glassOpacity = settings.glassOpacity,
                        glowIntensity = settings.glowIntensity,
                        glintOffset = glintOffset
                    ) {
                        Column {
                            Text(
                                text = if (settings.isHindi) "स्काई ग्लास" else "Sky Glass",
                                color = Color.White.copy(alpha = 0.8f),
                                fontSize = 14.sp
                            )
                            Text(
                                text = if (settings.useFahrenheit) "75°F" else "24°C",
                                color = Color.White,
                                fontSize = 64.sp,
                                fontWeight = FontWeight.Thin
                            )
                            Text(
                                text = if (settings.isHindi) "महसूस 25° • अधिकतम 28° / न्यूनतम 16°" else "Feels like 25° • H: 28° / L: 16°",
                                color = Color.White.copy(alpha = 0.85f),
                                fontSize = 13.sp
                            )
                        }
                    }

                    LiquidGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        glassOpacity = settings.glassOpacity,
                        glowIntensity = settings.glowIntensity,
                        glintOffset = glintOffset
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = if (settings.isHindi) "24 घंटे बारिश की संभावना" else "24h Rain Probability",
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            HourlyRainChart(
                                probabilities = listOf(10f, 15f, 12f, 20f, 35f, 45f, 30f, 18f, 10f, 5f, 8f, 12f)
                            )
                        }
                    }
                }

                if (showSettings) {
                    GlassSettingsSheet(
                        settings = settings,
                        onUpdate = { settings = it },
                        onDismiss = { showSettings = false }
                    )
                }
            }
        }
    }

    override fun onDestroy() {
        audioEngine.stop()
        super.onDestroy()
    }
}
