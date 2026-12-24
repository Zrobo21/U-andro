package com.ultron.assistant.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/** A soft pill button; the selected one glows. */
@Composable
fun Button3D(label: String, modifier: Modifier = Modifier, selected: Boolean = false, onClick: () -> Unit) {
    val colors = if (selected) listOf(Color(0xFF00B8D4), Color(0xFF7C4DFF))
    else listOf(Color(0x227C8CFF), Color(0x227C8CFF))
    Box(
        modifier
            .clip(RoundedCornerShape(50))
            .background(Brush.horizontalGradient(colors))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@Composable
fun rememberDrift(): State<Float> = rememberInfiniteTransition(label = "sky").animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(tween(40_000, easing = LinearEasing)),
    label = "drift"
)

/** Stars in three depth layers; nearer ones move faster. */
fun Modifier.stars(drift: State<Float>): Modifier = drawBehind {
    for (i in 0 until 60) {
        val layer = i % 3 + 1
        val x = (i * 0.618034f) % 1f * size.width
        val y = ((i * 0.381966f * 7f) % 1f + drift.value * layer) % 1f * size.height
        drawCircle(Color(0xFF9FB8FF).copy(alpha = 0.18f * layer), radius = 1.2f * layer, center = Offset(x, y))
    }
}
