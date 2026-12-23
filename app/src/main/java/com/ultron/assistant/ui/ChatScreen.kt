package com.ultron.assistant.ui

import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.clickable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
fun ChatScreen(vm: ChatViewModel = viewModel()) {
    var showSettings by rememberSaveable { mutableStateOf(!vm.hasKey) }
    var showCommands by rememberSaveable { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        vm.permissionResult(it)
    }
    LaunchedEffect(vm.permissionRequest) {
        vm.permissionRequest?.let {
            vm.permissionLaunched()
            launcher.launch(it)
        }
    }
    val view = LocalView.current
    val keepOn = vm.handsFree
    SideEffect { view.keepScreenOn = keepOn }
    vm.confirmation?.let { detail ->
        AlertDialog(
            onDismissRequest = { vm.answer(false) },
            title = { Text("Korbo?") },
            text = { Text(detail, Modifier.verticalScroll(rememberScrollState())) },
            confirmButton = { TextButton(onClick = { vm.answer(true) }) { Text("Haan") } },
            dismissButton = { TextButton(onClick = { vm.answer(false) }) { Text("Na") } }
        )
    }
    val night = Brush.verticalGradient(listOf(Color(0xFF1B1040), Color(0xFF080812), Color(0xFF04141C)))
    Scaffold(
        modifier = Modifier.background(night),
        containerColor = Color.Transparent,
        contentColor = Color(0xFFEDEBFF)
    ) { inner ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(inner)
                .consumeWindowInsets(inner)
                .imePadding()
                .padding(12.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Avatar(vm.listening, vm.speaking, vm.busy)
                Spacer(Modifier.width(8.dp))
                Text(
                    "ULTRON",
                    style = MaterialTheme.typography.headlineSmall.copy(
                        brush = Brush.horizontalGradient(listOf(Color(0xFF59E1FF), Color(0xFFC08BFF))),
                        fontWeight = FontWeight.Black,
                        letterSpacing = 4.sp
                    ),
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = {
                    showCommands = !showCommands
                    showSettings = false
                }) { Text(if (showCommands) "Chat" else "Commands") }
                TextButton(onClick = { showSettings = !showSettings }) {
                    Text(if (showSettings) "Chat" else "Settings")
                }
            }
            if (showCommands && !showSettings) {
                Commands(vm) { showCommands = false }
            } else if (showSettings) {
                Settings(vm) { showSettings = false }
            } else {
                Chat(vm, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun Chat(vm: ChatViewModel, modifier: Modifier) {
    var input by rememberSaveable { mutableStateOf("") }
    val list = rememberLazyListState()
    val lastText = vm.messages.lastOrNull()?.text
    LaunchedEffect(vm.messages.size, lastText) {
        if (vm.messages.isNotEmpty()) list.scrollToItem(vm.messages.lastIndex, Int.MAX_VALUE)
    }
    val clipboard = LocalClipboardManager.current
    Column(modifier) {
        if (vm.messages.isEmpty()) {
            listOf("Flashlight on koro", "Battery koto?", "5 minute timer dao").forEach {
                TextButton(onClick = { vm.send(it) }, enabled = vm.hasKey) { Text(it) }
            }
        }
        LazyColumn(
            state = list,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(vm.messages) { message ->
                Box(
                    Modifier.fillMaxWidth(),
                    contentAlignment = if (message.fromUser) Alignment.CenterEnd else Alignment.CenterStart
                ) {
                    val colors = MaterialTheme.colorScheme
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = when {
                                message.isError -> colors.errorContainer
                                message.fromUser -> colors.primaryContainer
                                else -> colors.surfaceVariant
                            }
                        )
                    ) {
                        Text(
                            message.text.ifEmpty { "..." },
                            Modifier
                                .clickable { clipboard.setText(AnnotatedString(message.text)) }
                                .padding(10.dp)
                        )
                    }
                }
            }
        }
        val status = when {
            vm.listening -> "Shunchi..."
            vm.busy -> "Bhabchi..."
            vm.speaking -> "Bolchi..."
            else -> null
        }
        status?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
        vm.notice?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (vm.handsFree || vm.speaking || vm.listening) {
                TextButton(onClick = { vm.stop() }) { Text("Thamo") }
            } else {
                TextButton(onClick = { vm.micTapped() }, enabled = vm.hasKey && !vm.busy) { Text("Mic") }
            }
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text("Likhun...") },
                modifier = Modifier.weight(1f).padding(end = 8.dp),
                maxLines = 4,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = {
                    if (vm.hasKey && !vm.busy && input.isNotBlank()) {
                        vm.send(input)
                        input = ""
                    }
                })
            )
            if (vm.busy) {
                Button(onClick = { vm.stop() }) { Text("Stop") }
            } else {
                Button(
                    onClick = {
                        vm.send(input)
                        input = ""
                    },
                    enabled = input.isNotBlank() && vm.hasKey
                ) { Text("Send") }
            }
        }
    }
}
