package com.ultron.assistant.ui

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

/** Searchable grid of everything ULTRON can do. Tap one to start it. */
@Composable
fun Commands(vm: ChatViewModel, onPicked: () -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val shown = ToolSpecs.all.filter {
        it.name.contains(query, true) || it.description.contains(query, true)
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            label = { Text("${ToolSpecs.all.size} command, khujun") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(shown) { tool ->
                Surface(
                    onClick = {
                        vm.send(tool.description)
                        onPicked()
                    },
                    enabled = vm.hasKey && !vm.busy,
                    shape = RoundedCornerShape(18.dp),
                    color = Color(0x3359E1FF),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
                ) {
                    Text(tool.description, Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(12.dp))
                }
            }
        }
    }
}
