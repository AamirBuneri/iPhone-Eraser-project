package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.ObsidianSurface
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun AtmosphericBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "backdrop_ambient")

    val driftPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "drift_phase"
    )

    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.14f,
        targetValue = 0.28f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        ObsidianDeep,
                        ObsidianSurface,
                        ObsidianDeep
                    )
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Top-center Electric Sapphire halo matching the logo's glowing blue core
            val orbTop = Offset(
                x = w * (0.50f + 0.08f * cos(driftPhase)),
                y = h * (0.16f + 0.03f * sin(driftPhase))
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        ElectricBlue.copy(alpha = pulseAlpha * 1.15f),
                        ElectricCyan.copy(alpha = pulseAlpha * 0.35f),
                        Color.Transparent
                    ),
                    center = orbTop,
                    radius = w * 0.72f
                ),
                radius = w * 0.72f,
                center = orbTop
            )

            // Bottom-left Lightning Cyan glow
            val orbBottom = Offset(
                x = w * (0.18f + 0.07f * sin(driftPhase)),
                y = h * (0.86f + 0.04f * cos(driftPhase))
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        ElectricCyan.copy(alpha = pulseAlpha * 0.7f),
                        ElectricBlue.copy(alpha = pulseAlpha * 0.25f),
                        Color.Transparent
                    ),
                    center = orbBottom,
                    radius = w * 0.65f
                ),
                radius = w * 0.65f,
                center = orbBottom
            )

            // Subtle cobalt-cyan precision pixel matrix echoing the eraser's pixel dissolve
            val step = 68f
            val dotColor = ElectricCyan.copy(alpha = 0.06f)
            var y = step / 2f
            while (y < h) {
                var x = step / 2f
                while (x < w) {
                    drawCircle(
                        color = dotColor,
                        radius = 1.6f,
                        center = Offset(x, y)
                    )
                    x += step
                }
                y += step
            }

            // Delicate top orbital arc matching the logo's luminous blue ring
            drawCircle(
                color = ElectricBlue.copy(alpha = 0.14f),
                radius = w * 0.56f,
                center = Offset(w * 0.5f, h * 0.13f),
                style = Stroke(width = 1.5f)
            )
        }

        content()
    }
}
