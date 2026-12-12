package com.msgguard.bubble

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.msgguard.MainActivity
import com.msgguard.R
import com.msgguard.ai.ApiKey
import com.msgguard.ai.ApiKeyStore

private val BodySize = 20.sp
private val TitleSize = 24.sp

/** Small menu shown when the bubble is tapped: open the app, or paste the OpenAI key. */
class BubbleMenuActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                var editingKey by remember { mutableStateOf(false) }
                Dialog(onDismissRequest = ::finish) {
                    Card(Modifier.fillMaxWidth()) {
                        Column(
                            Modifier.padding(20.dp).verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            if (editingKey) KeyEditor(onDone = ::finish) else Menu(onKey = { editingKey = true })
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun Menu(onKey: () -> Unit) {
        Button(onClick = ::openApp, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
            Text(stringResource(R.string.menu_open_app), fontSize = BodySize)
        }
        OutlinedButton(onClick = onKey, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
            Text(stringResource(R.string.menu_api_key), fontSize = BodySize)
        }
    }

    @Composable
    private fun KeyEditor(onDone: () -> Unit) {
        val context = LocalContext.current
        var saved by remember { mutableStateOf(ApiKeyStore.get(context)) }
        var input by remember { mutableStateOf("") }
        var error by remember { mutableStateOf(false) }

        Text(stringResource(R.string.key_title), fontSize = TitleSize, fontWeight = FontWeight.Bold)
        Text(
            text = saved?.let { stringResource(R.string.key_status_set, ApiKey.mask(it)) }
                ?: stringResource(R.string.key_status_none),
            fontSize = BodySize,
        )
        OutlinedTextField(
            value = input,
            onValueChange = { input = it; error = false },
            label = { Text(stringResource(R.string.key_field_label)) },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            isError = error,
            supportingText = if (error) {
                { Text(stringResource(R.string.key_invalid)) }
            } else {
                null
            },
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedButton(
            onClick = { input = readClipboard(context); error = false },
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
        ) {
            Text(stringResource(R.string.key_paste), fontSize = BodySize)
        }
        Button(
            onClick = {
                val key = ApiKey.normalize(input)
                if (key == null) {
                    error = true
                } else {
                    ApiKeyStore.set(context, key)
                    clearClipboardIfHolds(context, key)
                    onDone()
                }
            },
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
        ) {
            Text(stringResource(R.string.key_save), fontSize = BodySize)
        }
        if (saved != null) {
            OutlinedButton(
                onClick = { ApiKeyStore.clear(context); saved = null },
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
            ) {
                Text(stringResource(R.string.key_clear), fontSize = BodySize)
            }
        }
    }

    private fun openApp() {
        startActivity(
            Intent(this, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT),
        )
        finish()
    }
}

private fun readClipboard(context: Context): String {
    val clip = context.getSystemService(ClipboardManager::class.java).primaryClip ?: return ""
    if (clip.itemCount == 0) return ""
    return clip.getItemAt(0).coerceToText(context).toString()
}

/** Don't leave the key sitting in the clipboard where other apps or keyboards may see it. */
private fun clearClipboardIfHolds(context: Context, key: String) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return
    if (ApiKey.normalize(readClipboard(context)) == key) {
        context.getSystemService(ClipboardManager::class.java).clearPrimaryClip()
    }
}
