package com.ultron.assistant.ui

import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import java.time.LocalTime

@Composable
fun Dashboard(vm: ChatViewModel) {
    val greeting = when (LocalTime.now().hour) {
        in 5..11 -> "Shuvo sokal"
        in 12..16 -> "Shuvo dupur"
        in 17..19 -> "Shuvo shondha"
        else -> "Shuvo ratri"
    }
    val cards = listOf(
        "🔦  Torch" to "torch on",
        "🔋  Battery" to "battery",
        "🌦  Weather" to "/weather Dhaka",
        "🕌  Namaz" to "/namaz Dhaka",
        "✉  SMS" to "sms porao",
        "💰  Khoroch" to "expense list"
    )
    var spin by remember { mutableStateOf(0f) }
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Orb(
            Modifier
                .size(230.dp)
                .clip(CircleShape)
                .clickable { vm.micTapped() }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures { _, amount -> spin += amount / 150f }
                },
            spin = spin,
            accent = if (vm.master) Color(0xFFFFD54F) else Color(0xFF59E1FF),
            active = vm.listening || vm.busy || vm.speaking
        )
        Text("$greeting, boss", style = MaterialTheme.typography.headlineSmall)
        Text("Orb tap kore kotha bolun", color = MaterialTheme.colorScheme.primary)
        cards.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                pair.forEach { (label, command) ->
                    val shape = RoundedCornerShape(20.dp)
                    Text(
                        label,
                        Modifier
                            .weight(1f)
                            .clip(shape)
                            .background(Brush.linearGradient(listOf(Color(0x337C4DFF), Color(0x1159E1FF))))
                            .border(1.dp, Color(0x4459E1FF), shape)
                            .clickable { vm.send(command) }
                            .fillMaxWidth()
                            .padding(18.dp)
                    )
                }
            }
        }
    }
}
