package com.ultron.assistant

import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Text
import androidx.compose.material3.Button
import androidx.compose.material3.Surface
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.activity.result.contract.ActivityResultContracts
import android.view.WindowManager
import android.os.SystemClock
import android.app.KeyguardManager
import androidx.compose.material3.lightColorScheme
import androidx.compose.foundation.isSystemInDarkTheme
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

    private var locked by mutableStateOf(false)
    private var asking = false
    private var leftAt = 0L
    private var talkWaiting = false

    private val unlock = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        asking = false
        if (it.resultCode == RESULT_OK) {
            locked = false
            if (talkWaiting) vm.micTapped()
            talkWaiting = false
        }
    }

    private fun askUnlock() {
        val keyguard = getSystemService(KeyguardManager::class.java)
        @Suppress("DEPRECATION")
        val intent = keyguard.createConfirmDeviceCredentialIntent("ULTRON", "Unlock korun")
        if (intent == null) {
            // The phone has no screen lock, so there is nothing to check against.
            locked = false
        } else if (!asking) {
            asking = true
            unlock.launch(intent)
        }
    }

    override fun onStart() {
        super.onStart()
        if (vm.appLock) {
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
            if (leftAt != 0L && SystemClock.elapsedRealtime() - leftAt > 60_000) {
                locked = true
                askUnlock()
            }
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Ignore taps while another app draws over this one (tapjacking).
        window.decorView.filterTouchesWhenObscured = true
        vm.shortcut = vm.shortcut
        locked = vm.appLock
        if (savedInstanceState == null) talkIfAsked(intent)
        if (locked) askUnlock()
                setContent {
            val dark = darkColorScheme(
                primary = Color(0xFF59E1FF),
                primaryContainer = Color(0xFF3B2A86),
                surfaceVariant = Color(0xFF17213A)
            )
            val light = lightColorScheme(primary = Color(0xFF5B3FD1))
            MaterialTheme(colorScheme = if (isSystemInDarkTheme()) dark else light) {
                if (locked) {
                    Surface(Modifier.fillMaxSize()) {
                        Box(contentAlignment = Alignment.Center) {
                            Button(onClick = { askUnlock() }) { Text("🔒 ULTRON unlock") }
                        }
                    }
                } else {
                    ChatScreen()
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        talkIfAsked(intent)
    }

    override fun onStop() {
        if (!isChangingConfigurations) vm.endHandsFree()
        leftAt = SystemClock.elapsedRealtime()
        super.onStop()
    }

    private fun talkIfAsked(intent: Intent) {
        if (intent.action != Intent.ACTION_ASSIST) return
        if (vm.appLock && locked) talkWaiting = true else vm.micTapped()
    }
}
