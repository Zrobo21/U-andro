package com.ultron.assistant.ui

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
    Canvas(Modifier.size(68.dp)) {
        val w = size.width
        drawCircle(Brush.radialGradient(listOf(eye.copy(alpha = 0.55f * glow), Color.Transparent)))
        drawCircle(eye.copy(alpha = glow), radius = w * 0.46f, style = Stroke(w * 0.035f))
        drawCircle(Color(0xFF141428), radius = w * 0.40f)
        drawCircle(eye.copy(alpha = glow), radius = w * 0.08f, center = Offset(w * 0.33f, w * 0.40f))
        drawCircle(eye.copy(alpha = glow), radius = w * 0.08f, center = Offset(w * 0.67f, w * 0.40f))
        drawRect(
            eye,
            topLeft = Offset(w * 0.33f, w * 0.66f),
            size = Size(w * 0.34f, w * (0.04f + 0.14f * mouth))
        )
    }
}
