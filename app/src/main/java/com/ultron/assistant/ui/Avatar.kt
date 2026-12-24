package com.ultron.assistant.ui

import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.Brush
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.size

/** A tiny robot face. It only animates while active, to save battery. */
@Composable
fun Avatar(listening: Boolean, speaking: Boolean, thinking: Boolean) {
    val eye = when {
        listening -> Color(0xFF40C4FF)
        thinking -> Color(0xFFFFC107)
        else -> Color(0xFFFF5252)
    }
    if (listening || speaking || thinking) {
        val transition = rememberInfiniteTransition(label = "face")
        val wave by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(350), RepeatMode.Reverse),
            label = "wave"
        )
        Face(eye, mouth = if (speaking) wave else 0f, glow = 0.6f + 0.4f * wave)
    } else {
        Face(eye, mouth = 0f, glow = 1f)
    }
}

@Composable
private fun Face(eye: Color, mouth: Float, glow: Float) {
    Canvas(Modifier.size(76.dp)) {
        val w = size.width
        // Sphere: light from the top left, shadow underneath.
        drawOval(Color.Black.copy(alpha = 0.4f), Offset(w * 0.18f, w * 0.88f), Size(w * 0.64f, w * 0.12f))
        drawCircle(
            Brush.radialGradient(
                listOf(Color(0xFFB9A8FF), Color(0xFF45309C), Color(0xFF0B0620)),
                center = Offset(w * 0.34f, w * 0.28f),
                radius = w * 0.7f
            ),
            radius = w * 0.42f
        )
        rotate(-25f + 50f * (1f - glow)) {
            drawOval(eye, Offset(0f, w * 0.34f), Size(w, w * 0.32f), style = Stroke(w * 0.025f))
        }
        drawCircle(eye.copy(alpha = glow), radius = w * 0.065f, center = Offset(w * 0.36f, w * 0.42f))
        drawCircle(eye.copy(alpha = glow), radius = w * 0.065f, center = Offset(w * 0.64f, w * 0.42f))
        drawRect(eye, Offset(w * 0.38f, w * 0.64f), Size(w * 0.24f, w * (0.03f + 0.11f * mouth)))
        drawCircle(Color.White.copy(alpha = 0.55f), radius = w * 0.05f, center = Offset(w * 0.30f, w * 0.22f))
    }
}
