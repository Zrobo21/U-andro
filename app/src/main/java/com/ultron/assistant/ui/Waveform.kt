package com.ultron.assistant.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.sin

/** Decorative moving bars shown while listening or speaking. */
@Composable
fun Waveform() {
    val transition = rememberInfiniteTransition(label = "wave")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 6.283f,
        animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing)),
        label = "phase"
    )
    Canvas(Modifier.fillMaxWidth().height(36.dp)) {
        val bars = 32
        val step = size.width / bars
        for (i in 0 until bars) {
            val half = size.height / 2 * (0.15f + 0.85f * abs(sin(phase + i * 0.55f)))
            val x = step * (i + 0.5f)
            drawLine(
                if (i % 2 == 0) Color(0xFF59E1FF) else Color(0xFFC08BFF),
                Offset(x, size.height / 2 - half),
                Offset(x, size.height / 2 + half),
                strokeWidth = step * 0.45f,
                cap = StrokeCap.Round
            )
        }
    }
}
