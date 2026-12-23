package com.ultron.assistant

import com.ultron.assistant.ui.ChatViewModel
import androidx.activity.viewModels
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color
import com.ultron.assistant.ui.ChatScreen

class MainActivity : ComponentActivity() {
    private val vm: ChatViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        vm.shortcut = vm.shortcut
        if (savedInstanceState == null) talkIfAsked(intent)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(
                primary = Color(0xFF59E1FF),
                primaryContainer = Color(0xFF3B2A86),
                surfaceVariant = Color(0xFF17213A)
            )) {
                ChatScreen()
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        talkIfAsked(intent)
    }

    override fun onStop() {
        if (!isChangingConfigurations) vm.endHandsFree()
        super.onStop()
    }

    private fun talkIfAsked(intent: Intent) {
        if (intent.action == Intent.ACTION_ASSIST) vm.micTapped()
    }
}
