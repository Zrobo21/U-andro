package com.ultron.assistant.ui

import androidx.compose.material3.Button
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.ultron.assistant.tools.ToolSpecs

private val SKILLS = listOf(
    "Daily briefing" to "Give my daily briefing: time, battery and pending reminders.",
    "Pomodoro" to "Start a 25 minute focus timer.",
    "Office jacchi" to "I am leaving for the office. Open wifi settings, then show directions to my office. Ask for the address if you do not know it.",
    "Translate" to "I want to translate something. Ask me the text and language.",
    "Goal plan" to "Break my goal into small steps. Ask me the goal.",
    "Recipe" to "Suggest a recipe. Ask me what ingredients I have.",
    "Quiz" to "Quiz me, one question at a time. Ask me the topic.",
    "Flashcards" to "Make flashcards from my notes. Ask me to paste them.",
    "Code help" to "Help me debug code. Ask me to paste it.",
    "Summary" to "Summarize text. Ask me to paste it.",
    "Scam check" to "Check a message or link for scam signs. Ask me to paste it. Do not open it.",
    "Travel plan" to "Plan a trip. Ask me the place, days and budget.",
    "Workout" to "Plan a safe beginner workout. Ask me my goal.",
    "Movie/Book" to "Recommend movies or books. Ask what I like."
)

/** Searchable grid of everything ULTRON can do. Tap one to start it. */
@Composable
fun Commands(vm: ChatViewModel, onPicked: () -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val entries = (SKILLS + ToolSpecs.all.map { it.description to it.description })
        .filter { it.first.contains(query, true) || it.second.contains(query, true) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) {
                vm.summarize(uri)
                onPicked()
            }
        }
        Button(
            onClick = { picker.launch(arrayOf("application/pdf", "text/*")) },
            enabled = vm.hasKey && !vm.busy,
            modifier = Modifier.fillMaxWidth()
        ) { Text("PDF / text file summary") }
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            label = { Text("Khujun") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(entries) { (label, prompt) ->
                Surface(
                    onClick = {
                        vm.send(prompt)
                        onPicked()
                    },
                    enabled = vm.hasKey && !vm.busy,
                    shape = RoundedCornerShape(18.dp),
                    color = Color(0x3359E1FF),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
                ) {
                    Text(label, Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(12.dp))
                }
            }
        }
    }
}
