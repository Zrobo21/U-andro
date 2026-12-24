package com.ultron.assistant.ui

import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.Animatable
import androidx.compose.ui.draw.shadow
import androidx.activity.compose.BackHandler
import java.time.LocalTime
import com.ultron.assistant.tools.Utilities
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.drawBehind
import androidx.compose.runtime.remember
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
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
    var showChats by rememberSaveable { mutableStateOf(false) }
    var showCommands by rememberSaveable { mutableStateOf(false) }
    // The phone's back button returns to chat instead of closing the app.
    BackHandler(enabled = showSettings || showCommands || showChats) {
        showChats = false
        showSettings = false
        showCommands = false
    }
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
    val haptics = LocalHapticFeedback.current
    LaunchedEffect(vm.listening) {
        if (vm.listening) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
    }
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
    val isDark = isSystemInDarkTheme()
    val night = Brush.verticalGradient(
        if (isDark) listOf(Color(0xFF1B1040), Color(0xFF080812), Color(0xFF04141C))
        else listOf(Color(0xFFEDE7FF), Color(0xFFFFFFFF), Color(0xFFE3F7FF))
    )
    val turn = remember { Animatable(0f) }
    LaunchedEffect(showChats, showCommands, showSettings) {
        turn.snapTo(35f)
        turn.animateTo(0f, tween(350))
    }
    Scaffold(
        modifier = Modifier.background(night).floor3d().drawBehind {
            // Soft static glows: no animation, so no extra battery use.
            listOf(Offset(0f, size.height * 0.15f) to Color(0xFF7C4DFF), Offset(size.width, size.height * 0.75f) to Color(0xFF00E5FF))
                .forEach { (at, color) ->
                    drawCircle(
                        Brush.radialGradient(listOf(color.copy(alpha = 0.22f), Color.Transparent), at, size.width),
                        size.width,
                        at
                    )
                }
        },
        containerColor = Color.Transparent,
        contentColor = if (isDark) Color(0xFFEDEBFF) else Color(0xFF15122B)
    ) { inner ->
        var dragged by remember { mutableStateOf(0f) }
        Column(
            Modifier
                .graphicsLayer {
                    rotationY = turn.value
                    cameraDistance = 12f * density
                }
                .fillMaxSize()
                .pointerInput(Unit) {
                    // Swipe right: commands. Swipe left: settings. Opposite swipe: back to chat.
                    detectHorizontalDragGestures(
                        onDragStart = { dragged = 0f },
                        onDragEnd = {
                            if (dragged > 150f) {
                                if (showSettings) showSettings = false else showCommands = true
                            } else if (dragged < -150f) {
                                if (showCommands) showCommands = false else showSettings = true
                            }
                        }
                    ) { _, amount -> dragged += amount }
                }
                .padding(inner)
                .consumeWindowInsets(inner)
                .imePadding()
                .padding(12.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Avatar(vm.listening, vm.speaking, vm.busy)
                Spacer(Modifier.width(12.dp))
                Text(
                    "ULTRON",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        brush = Brush.verticalGradient(listOf(Color(0xFF59E1FF), Color(0xFF7C4DFF))),
                        fontWeight = FontWeight.Black,
                        letterSpacing = 6.sp
                    )
                )
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                val inChat = !showChats && !showCommands && !showSettings
                fun go(chats: Boolean, hub: Boolean, settings: Boolean) {
                    showChats = chats
                    showCommands = hub
                    showSettings = settings
                }
                Button3D("Chat", selected = inChat) { go(false, false, false) }
                Button3D("History", selected = showChats) { go(true, false, false) }
                Button3D("Hub", selected = showCommands) { go(false, true, false) }
                Button3D("⚙", selected = showSettings) { go(false, false, true) }
            }
            if (showChats && !showCommands && !showSettings) {
                Chats(vm) { showChats = false }
            } else if (showCommands && !showSettings) {
                HubPanel(vm) { showCommands = false }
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
        LazyColumn(
            state = list,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (vm.messages.isEmpty()) {
                item { Dashboard(vm) }
            }
            items(vm.messages) { message ->
                Box(
                    Modifier.fillMaxWidth(),
                    contentAlignment = if (message.fromUser) Alignment.CenterEnd else Alignment.CenterStart
                ) {
                    val colors = MaterialTheme.colorScheme
                    Card(
                        modifier = Modifier
                            .animateContentSize()
                            .shadow(12.dp, RoundedCornerShape(22.dp), spotColor = Color(0xFF59E1FF)),
                        shape = RoundedCornerShape(22.dp),
                        border = BorderStroke(1.dp, Brush.linearGradient(listOf(Color(0x9959E1FF), Color(0x66C08BFF)))),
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
                                .clickable(enabled = !message.local || message.text.startsWith("🧰")) { clipboard.setText(AnnotatedString(message.text)) }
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
        if (vm.listening || vm.speaking) Waveform()
        status?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
        if (input.startsWith("/")) {
            val typed = input.substringBefore(' ')
            LazyRow {
                items(Utilities.all.filter { it.example.startsWith(typed) }) { utility ->
                    TextButton(onClick = { input = utility.example }) { Text(utility.example) }
                }
            }
        }
        vm.notice?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (vm.handsFree || vm.speaking || vm.listening) {
                TextButton(onClick = { vm.stop() }) { Text("Thamo") }
            } else {
                TextButton(onClick = { vm.micTapped() }, enabled = !vm.busy) { Text("Mic") }
            }
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text("Likhun, ba / diye tool") },
                modifier = Modifier.weight(1f).padding(end = 8.dp),
                maxLines = 4,
                shape = RoundedCornerShape(28.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = {
                    if (!vm.busy && input.isNotBlank()) {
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
                    enabled = input.isNotBlank()
                ) { Text("Send") }
            }
        }
    }
}
