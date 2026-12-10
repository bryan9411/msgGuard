package com.msgguard

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.msgguard.bubble.BubbleService
import com.msgguard.ui.PermissionStatus
import com.msgguard.ui.SetupScreen

class MainActivity : ComponentActivity() {
    private var status by mutableStateOf<PermissionStatus?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(Modifier.fillMaxSize()) {
                    val current = status ?: return@Surface
                    if (!current.allGranted) {
                        SetupScreen(status = current, onChanged = ::refreshStatus)
                    } else {
                        // Placeholder until the home screen (T14).
                        Text(
                            text = stringResource(R.string.setup_all_done),
                            fontSize = 24.sp,
                            modifier = Modifier.safeDrawingPadding().padding(20.dp),
                        )
                    }
                }
            }
        }
    }

    // Settings pages return here, so re-read every permission on each resume.
    override fun onResume() {
        super.onResume()
        refreshStatus()
    }

    private fun refreshStatus() {
        status = PermissionStatus.read(this)
        // Bubble appears once overlay is allowed; also refreshes its color after setting changes.
        BubbleService.start(this)
    }
}
