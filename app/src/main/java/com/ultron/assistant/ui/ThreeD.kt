package com.ultron.assistant.ui

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/** A raised key that sinks when pressed. */
@Composable
fun Button3D(label: String, modifier: Modifier = Modifier, selected: Boolean = false, onClick: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val depth by animateDpAsState(if (pressed || selected) 1.dp else 6.dp, label = "depth")
    val shape = RoundedCornerShape(16.dp)
    val face = if (selected) listOf(Color(0xFF00B8D4), Color(0xFF5B3FD1)) else listOf(Color(0xFF6B4FE0), Color(0xFF34217A))
    Box(modifier.padding(bottom = 6.dp)) {
        Box(Modifier.matchParentSize().offset(y = 6.dp).background(Color(0xFF170D3D), shape))
        Box(
            Modifier
                .offset(y = 6.dp - depth)
                .background(Brush.verticalGradient(face), shape)
                .clickable(interactionSource = source, indication = null, onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(label, color = Color.White, fontWeight = FontWeight.Bold)
        }
    }
}

/** A static perspective floor behind the whole screen. */
fun Modifier.floor3d(): Modifier = drawBehind {
    val horizon = size.height * 0.62f
    val line = Color(0xFF7C6BFF).copy(alpha = 0.25f)
    for (i in -8..8) {
        drawLine(line, Offset(size.width / 2, horizon), Offset(size.width / 2 + i * size.width / 4, size.height), 2f)
    }
    var y = horizon
    var gap = 8f
    while (y < size.height) {
        drawLine(line, Offset(0f, y), Offset(size.width, y), 2f)
        y += gap
        gap *= 1.35f
    }
}
