package com.skyglass.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.skyglass.app.ui.components.LiquidIosToggle

data class SkyGlassSettings(
    val glassOpacity: Float = 0.20f,
    val glowIntensity: Float = 0.65f,
    val isHindi: Boolean = false,
    val useFahrenheit: Boolean = false,
    val useMph: Boolean = false,
    val oledBlackNight: Boolean = false,
    val ambientAudioOn: Boolean = false,
    val sleepTimerMin: Int = 30,
    val statusBarTempPill: Boolean = false,
    val pushAlertsOn: Boolean = true,
    val particlesEnabled: Boolean = true
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlassSettingsSheet(
    settings: SkyGlassSettings,
    onUpdate: (SkyGlassSettings) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Color(0xEE0F172A),
        contentColor = Color.White
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = if (settings.isHindi) "ग्लास सेटिंग्स" else "Glass Settings",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
            Text("Glass Opacity: ${(settings.glassOpacity * 100).toInt()}%", fontSize = 13.sp, color = Color.White.copy(0.8f))
            Slider(value = settings.glassOpacity, onValueChange = { onUpdate(settings.copy(glassOpacity = it)) }, valueRange = 0.10f..0.45f)
            Text("Specular Border Glow: ${(settings.glowIntensity * 100).toInt()}%", fontSize = 13.sp, color = Color.White.copy(0.8f))
            Slider(value = settings.glowIntensity, onValueChange = { onUpdate(settings.copy(glowIntensity = it)) }, valueRange = 0f..1f)

            SettingRow("Language: हिंदी", settings.isHindi) { onUpdate(settings.copy(isHindi = it)) }
            SettingRow("Temperature Unit (°F)", settings.useFahrenheit) { onUpdate(settings.copy(useFahrenheit = it)) }
            SettingRow("Wind Speed Unit (mph)", settings.useMph) { onUpdate(settings.copy(useMph = it)) }
            SettingRow("OLED Pure Black Night Mode", settings.oledBlackNight) { onUpdate(settings.copy(oledBlackNight = it)) }
            SettingRow("Ambient Weather Soundscape", settings.ambientAudioOn) { onUpdate(settings.copy(ambientAudioOn = it)) }

            if (settings.ambientAudioOn) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(15, 30, 60).forEach { mins ->
                        FilterChip(selected = settings.sleepTimerMin == mins, onClick = { onUpdate(settings.copy(sleepTimerMin = mins)) }, label = { Text("${mins}m") })
                    }
                }
            }

            SettingRow("Live Status Bar Temp Pill", settings.statusBarTempPill) { onUpdate(settings.copy(statusBarTempPill = it)) }
            SettingRow("Rain, Fog & Pressure Alerts", settings.pushAlertsOn) { onUpdate(settings.copy(pushAlertsOn = it)) }
            SettingRow("Dynamic Particles & Wind Ribbons", settings.particlesEnabled) { onUpdate(settings.copy(particlesEnabled = it)) }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun SettingRow(label: String, checked: Boolean, onToggle: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = Color.White, fontSize = 14.sp)
        LiquidIosToggle(checked = checked, onCheckedChange = onToggle)
    }
}
