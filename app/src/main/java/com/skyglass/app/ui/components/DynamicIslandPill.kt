package com.skyglass.app.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun DynamicIslandPill(
    alertTitle: String,
    alertDetail: String,
    isHazard: Boolean,
    isOffline: Boolean,
    cacheAgeMinutes: Int,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val pillColor = if (isHazard) Color(0xCC991B1B) else Color(0xCC0F172A)

// Guard: cap corner radius to reasonable values for all screen sizes
    val safeCornerRadius = if (expanded) min(999.dp, 48.dp) else 24.dp

    Column(
        modifier = modifier
            .animateContentSize(spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow))
            .clip(RoundedCornerShape(safeCornerRadius))
            .background(pillColor)
            .border(1.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(safeCornerRadius))
            .clickable { expanded = !expanded }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (isHazard) {
                Icon(Icons.Rounded.Warning, contentDescription = null, tint = Color(0xFFFDE047), modifier = Modifier.size(16.dp))
            }
            Text(text = alertTitle, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            if (isOffline) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color.White.copy(alpha = 0.16f))
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Icon(Icons.Rounded.CloudOff, contentDescription = null, tint = Color(0xFFFCD34D), modifier = Modifier.size(12.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Cached • ${cacheAgeMinutes}m ago", color = Color.White, fontSize = 10.sp)
                }
            }
        }
        if (expanded) {
            Spacer(Modifier.height(8.dp))
            Text(text = alertDetail, color = Color.White.copy(alpha = 0.88f), fontSize = 12.sp)
        }
    }
}
