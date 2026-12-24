package com.ultron.assistant.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun Chats(vm: ChatViewModel, onPicked: () -> Unit) {
    LaunchedEffect(Unit) { vm.refreshChats() }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Button3D("+ Notun chat", Modifier.fillMaxWidth()) {
            vm.newChat()
            onPicked()
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(vm.chats, key = { it.first }) { (id, title) ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Button3D(title.take(28), Modifier.weight(1f), selected = id == vm.currentChat) {
                        vm.openChat(id)
                        onPicked()
                    }
                    TextButton(onClick = { vm.deleteChat(id) }) { Text("Delete") }
                }
            }
        }
    }
}
