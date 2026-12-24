package com.skyglass.app.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp

@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    glassOpacity: Float = 0.20f,
    glowIntensity: Float = 0.65f,
    glintOffset: Offset = Offset(0.3f, 0.1f),
    lightningFlash: Float = 0f,
    flippable: Boolean = false,
    backContent: (@Composable BoxScope.() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val haptics = LocalHapticFeedback.current
    var flipped by remember { mutableStateOf(false) }
    val rotation by animateFloatAsState(
        targetValue = if (flipped) 180f else 0f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
        label = "cardFlip"
    )
    val shape = RoundedCornerShape(26.dp)
    val borderAlpha = ((0.22f + glowIntensity * 0.55f) + lightningFlash * 0.4f).coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .graphicsLayer {
                rotationY = rotation
                cameraDistance = 14f * density
            }
            .then(
                if (flippable && backContent != null) {
                    Modifier.pointerInput(Unit) {
                        detectTapGestures(onDoubleTap = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            flipped = !flipped
                        })
                    }
                } else Modifier
            )
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = glassOpacity + 0.06f),
                        Color.White.copy(alpha = glassOpacity * 0.55f)
                    )
                )
            )
            .border(
                BorderStroke(
                    width = 1.dp,
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = borderAlpha),
                            Color.White.copy(alpha = borderAlpha * 0.25f)
                        ),
                        center = Offset(glintOffset.x * 600f, glintOffset.y * 300f),
                        radius = 480f
                    )
                ),
                shape = shape
            )
            .padding(16.dp)
    ) {
        if (rotation <= 90f || backContent == null) {
            content()
        } else {
            Box(Modifier.graphicsLayer { rotationY = 180f }) {
                backContent()
            }
        }
    }
}
