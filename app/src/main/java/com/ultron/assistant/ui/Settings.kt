package com.ultron.assistant.ui

import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.runtime.DisposableEffect
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import java.text.DateFormat
import java.util.Date

@Composable
fun Settings(vm: ChatViewModel, onSaved: () -> Unit) {
    // Deliberately not saveable: the typed key must not be written to saved state.
    var key by remember { mutableStateOf("") }
    var model by remember { mutableStateOf(vm.model) }
    var voiceReply by remember { mutableStateOf(vm.voiceReply) }
    var language by remember { mutableStateOf(vm.speechLanguage) }
    var notes by remember { mutableStateOf(vm.notes()) }
    var log by remember { mutableStateOf(vm.auditLog()) }
    var keyStatus by remember { mutableStateOf("") }

    // A fully typed key is kept even if the user leaves without pressing Save.
    DisposableEffect(Unit) {
        onDispose {
            if (key.trim().length >= 30) vm.saveKey(key)
        }
    }

    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("API key phone-e encrypted thake. Apnar message ar onumoti deya tool result Google Gemini-te jay.")
        OutlinedTextField(
            value = key,
            onValueChange = { key = it },
            label = { Text(if (vm.hasKey) "Notun API key (optional)" else "Gemini API key") },
            visualTransformation = PasswordVisualTransformation(),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Button(
            onClick = {
                if (vm.saveKey(key)) {
                    key = ""
                    keyStatus = "✅ Key save holo"
                } else {
                    keyStatus = "❌ Key save hoy ni"
                }
            },
            enabled = key.isNotBlank()
        ) { Text("API key save") }
        Text(keyStatus.ifEmpty { if (vm.hasKey) "✅ Key save kora ache" else "Key deya nei" })
        OutlinedTextField(
            value = model,
            onValueChange = {
                model = it
                vm.setModelName(it)
            },
            label = { Text("Model") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Uttor mukhe bolbe", Modifier.weight(1f))
            Switch(checked = voiceReply, onCheckedChange = {
                voiceReply = it
                vm.setVoiceReplyOn(it)
            })
        }
        Row {
            listOf("bn-BD" to "Bangla", "en-US" to "English").forEach { (tag, label) ->
                TextButton(onClick = {
                    language = tag
                    vm.setLanguage(tag)
                }) {
                    Text(if (language == tag) "[$label]" else label)
                }
            }
        }
        var shortcut by remember { mutableStateOf(vm.shortcut) }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Notification-e talk shortcut", Modifier.weight(1f))
            Switch(checked = shortcut, onCheckedChange = {
                shortcut = it
                vm.shortcut = it
            })
        }
        Text("Screen-off mode (test): \"Ultron\" bole proshno korun. Battery beshi khoroch hoy.")
        Row {
            Button(onClick = { vm.screenOffMode(true) }, enabled = vm.hasKey) { Text("Chalu") }
            TextButton(onClick = { vm.screenOffMode(false) }) { Text("Bondho") }
        }
        var autoDelete by remember { mutableStateOf(vm.autoDelete) }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("App notun kore khulle chat muche dao", Modifier.weight(1f))
            Switch(checked = autoDelete, onCheckedChange = {
                autoDelete = it
                vm.autoDelete = it
            })
        }
        Text("Personal: expense 50 cha, expense list, habit pani, habit list, vault save ..., vault dekhao, relation vai 017..., call vai, sos number 017..., sos, 5 km")
        var lock by remember { mutableStateOf(vm.appLock) }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("App lock (screen PIN/fingerprint), screenshot bondho", Modifier.weight(1f))
            Switch(checked = lock, onCheckedChange = {
                lock = it
                vm.appLock = it
            })
        }
        Text("Local command (Gemini-te jay na): sms porao, sms <number> <lekha>, call <number>, contact <naam>, torch on, battery, timer 5 min, open <app>")
        var password by remember { mutableStateOf("") }
        val saver = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) {
            if (it != null && password.length >= 6) vm.backup(it, password)
        }
        val loader = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) {
            if (it != null && password.length >= 6) vm.restore(it, password)
        }
        HorizontalDivider()
        Text("Backup: chat, memory, reminder, khoroch, habit. API key ar vault thake na. Password bhule gele file khulbe na.")
        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Backup password (6+)") },
            visualTransformation = PasswordVisualTransformation(),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { saver.launch("ultron-backup.ulb") }, enabled = password.length >= 6) { Text("Backup") }
            Button(onClick = { loader.launch(arrayOf("*/*")) }, enabled = password.length >= 6) { Text("Restore") }
        }
        Text(vm.backupStatus)
        Button(onClick = { onSaved() }) { Text("Chat-e fire jan") }
        if (vm.hasKey) TextButton(onClick = {
            vm.deleteKey()
            keyStatus = ""
        }) { Text("API key delete") }
        TextButton(onClick = { vm.clearChat() }) { Text("Chat history delete") }

        HorizontalDivider()
        Text("Memory (${notes.size})")
        notes.forEach { note ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(note.text, Modifier.weight(1f))
                TextButton(onClick = {
                    vm.forget(note.id)
                    notes = vm.notes()
                }) { Text("Delete") }
            }
        }

        HorizontalDivider()
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Audit log", Modifier.weight(1f))
            TextButton(onClick = {
                vm.clearAudit()
                log = vm.auditLog()
            }) { Text("Muche din") }
        }
        val format = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
        log.forEach { (at, entry) -> Text(format.format(Date(at)) + "  " + entry) }
    }
}
