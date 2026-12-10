package com.msgguard

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.msgguard.bubble.BubbleService
import com.msgguard.listener.MessageHandler
import com.msgguard.ui.HomeScreen
import com.msgguard.ui.PermissionStatus
import com.msgguard.ui.SetupScreen
import com.msgguard.update.RuleUpdateWorker

class MainActivity : ComponentActivity() {
    private var status by mutableStateOf<PermissionStatus?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val alertStore = MessageHandler.alertStore(this)
        RuleUpdateWorker.schedule(this)
        setContent {
            MaterialTheme {
                Surface(Modifier.fillMaxSize()) {
                    val current = status ?: return@Surface
                    if (!current.allGranted) {
                        SetupScreen(status = current, onChanged = ::refreshStatus)
                    } else {
                        val alerts by alertStore.alerts.collectAsState()
                        HomeScreen(status = current, alerts = alerts)
                    }
                }
            }
        }
    }

    // Settings pages return here, so re-read every permission on each resume.
    override fun onResume() {
        super.onResume()
        refreshStatus()
        // The store only prunes on read, so re-read in case the day changed while away.
        MessageHandler.alertStore(this).today()
    }

    private fun refreshStatus() {
        status = PermissionStatus.read(this)
        // Bubble appears once overlay is allowed; also refreshes its color after setting changes.
        BubbleService.start(this)
    }
}
