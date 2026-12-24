package com.ultron.assistant.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.time.LocalTime
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.launch

/** A spinning wireframe cube drawn with simple perspective. */
@Composable
private fun Cube() {
    val transition = rememberInfiniteTransition(label = "cube")
    val angle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 6.2832f,
        animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing)),
        label = "angle"
    )
    Canvas(Modifier.fillMaxWidth().height(140.dp)) {
        val points = (0 until 8).map { i ->
            val x = if (i and 1 == 0) -1f else 1f
            val y = if (i and 2 == 0) -1f else 1f
            val z = if (i and 4 == 0) -1f else 1f
            val rx = x * cos(angle) - z * sin(angle)
            val rz = x * sin(angle) + z * cos(angle)
            val ry = y * cos(0.5f) - rz * sin(0.5f)
            val depth = y * sin(0.5f) + rz * cos(0.5f)
            val scale = size.height * 0.28f * (4f / (4f + depth))
            Offset(size.width / 2 + rx * scale, size.height / 2 + ry * scale)
        }
        for (a in 0 until 8) {
            for (bit in listOf(1, 2, 4)) {
                if (a and bit == 0) drawLine(Color(0xFF59E1FF), points[a], points[a or bit], 5f)
            }
        }
    }
}

/** A card that leans toward the finger and springs back. */
@Composable
private fun TiltCard(label: String, modifier: Modifier, onClick: () -> Unit) {
    val tiltX = remember { Animatable(0f) }
    val tiltY = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val shape = RoundedCornerShape(22.dp)
    Box(
        modifier
            .height(92.dp)
            .graphicsLayer {
                rotationX = tiltX.value
                rotationY = tiltY.value
                cameraDistance = 10f * density
            }
            .shadow(14.dp, shape, spotColor = Color(0xFF7C4DFF))
            .background(Brush.linearGradient(listOf(Color(0xFF5B3FD1), Color(0xFF12103A))), shape)
            .pointerInput(label) {
                detectTapGestures(
                    onPress = { at ->
                        scope.launch { tiltY.animateTo((at.x / size.width - 0.5f) * 30f) }
                        scope.launch { tiltX.animateTo((0.5f - at.y / size.height) * 30f) }
                        tryAwaitRelease()
                        scope.launch { tiltY.animateTo(0f, spring(dampingRatio = 0.35f)) }
                        scope.launch { tiltX.animateTo(0f, spring(dampingRatio = 0.35f)) }
                    },
                    onTap = { onClick() }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = Color.White, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun Dashboard(vm: ChatViewModel) {
    val greeting = when (LocalTime.now().hour) {
        in 5..11 -> "Shuvo sokal"
        in 12..16 -> "Shuvo dupur"
        in 17..19 -> "Shuvo shondha"
        else -> "Shuvo ratri"
    }
    val cards = listOf(
        "🔦 Torch on" to "torch on",
        "🔋 Battery" to "battery",
        "🌦 Weather" to "/weather Dhaka",
        "🕌 Namaz" to "/namaz Dhaka",
        "✉ SMS" to "sms porao",
        "💰 Khoroch" to "expense list"
    )
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("$greeting, boss!", style = MaterialTheme.typography.headlineSmall)
        Cube()
        cards.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                pair.forEach { (label, command) ->
                    TiltCard(label, Modifier.weight(1f)) { vm.send(command) }
                }
            }
        }
    }
}
