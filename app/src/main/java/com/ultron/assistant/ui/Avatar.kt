package com.ultron.assistant.ui

import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.Size
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** A rotating 3D sphere of particles. It spins and pulses faster while active. */
@Composable
fun Orb(modifier: Modifier, active: Boolean, accent: Color = Color(0xFF59E1FF), count: Int = 180, spin: Float = 0f) {
    val points = remember(count) {
        (0 until count).map { i ->
            val y = 1f - 2f * (i + 0.5f) / count
            val ring = sqrt(1f - y * y)
            val turn = i * 2.39996f
            Triple(cos(turn) * ring, y, sin(turn) * ring)
        }
    }
    val transition = rememberInfiniteTransition(label = "orb")
    val angle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 6.28318f,
        animationSpec = infiniteRepeatable(tween(if (active) 3500 else 14000, easing = LinearEasing)),
        label = "spin"
    )
    Canvas(modifier) {
        val radius = size.minDimension * 0.38f
        drawCircle(Brush.radialGradient(listOf(accent.copy(alpha = 0.35f), Color.Transparent)))
        for (ring in 0..1) {
            rotate((if (ring == 0) 1f else -1f) * angle * 57.2958f + ring * 70f) {
                drawOval(
                    accent.copy(alpha = 0.45f),
                    Offset(center.x - radius * 1.25f, center.y - radius * 0.4f),
                    Size(radius * 2.5f, radius * 0.8f),
                    style = Stroke(radius * 0.012f)
                )
            }
        }
        points.forEachIndexed { i, (x, y, z) ->
            val pulse = if (active) 1f + 0.12f * sin(angle * 6f + i * 0.3f) else 1f
            val turned = angle + spin
            val rx = x * cos(turned) - z * sin(turned)
            val rz = x * sin(turned) + z * cos(turned)
            val ry = y * cos(0.45f) - rz * sin(0.45f)
            val depth = y * sin(0.45f) + rz * cos(0.45f)
            val scale = 3f / (3f + depth)
            val near = (1f - depth) / 2f
            drawCircle(
                lerp(Color(0xFF7C4DFF), accent, near.coerceIn(0f, 1f)).copy(alpha = (0.25f + 0.75f * near).coerceIn(0f, 1f)),
                radius = radius * 0.028f * scale,
                center = Offset(center.x + rx * radius * scale * pulse, center.y + ry * radius * scale * pulse)
            )
        }
    }
}

@Composable
fun Avatar(listening: Boolean, speaking: Boolean, thinking: Boolean, master: Boolean = false) {
    val accent = when {
        master -> Color(0xFFFFD54F)
        listening -> Color(0xFF40C4FF)
        thinking -> Color(0xFFFFC107)
        speaking -> Color(0xFFFF6BD6)
        else -> Color(0xFF59E1FF)
    }
    Orb(Modifier.size(52.dp), listening || speaking || thinking, accent, count = 60)
}
