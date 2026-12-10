package com.msgguard.ui

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import com.msgguard.R

private val BodySize = 20.sp
private val TitleSize = 24.sp

/**
 * Big, numbered permission steps for elderly users. [onChanged] re-reads [status]
 * after a permission dialog returns; settings pages are re-read by the activity's onResume.
 */
@Composable
fun SetupScreen(status: PermissionStatus, onChanged: () -> Unit) {
    val context = LocalContext.current
    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        // Denied twice -> system stops showing the dialog; fall back to the app's notification page.
        if (!granted) openSettings(context, appNotificationSettings(context))
        onChanged()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = stringResource(R.string.setup_title),
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
        )
        Text(text = stringResource(R.string.setup_intro), fontSize = BodySize)

        // Sideloaded APKs on Android 13+ get "restricted settings" (T02 Findings): notification
        // access (and overlay on Android 16) is denied until the user allows it in App info.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            (!status.listenerEnabled || !status.overlayAllowed)
        ) {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                ),
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = stringResource(R.string.setup_restricted_hint),
                        fontSize = BodySize,
                    )
                    OutlinedButton(
                        onClick = { openSettings(context, appDetailsSettings(context)) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                    ) {
                        Text(stringResource(R.string.setup_open_app_info), fontSize = BodySize)
                    }
                }
            }
        }

        SetupStep(
            number = 1,
            title = stringResource(R.string.setup_step_listener_title),
            description = stringResource(R.string.setup_step_listener_desc),
            done = status.listenerEnabled,
            onClick = { openSettings(context, listenerSettings(context)) },
        )
        SetupStep(
            number = 2,
            title = stringResource(R.string.setup_step_notify_title),
            description = stringResource(R.string.setup_step_notify_desc),
            done = status.notificationsAllowed,
            onClick = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    openSettings(context, appNotificationSettings(context))
                }
            },
        )
        SetupStep(
            number = 3,
            title = stringResource(R.string.setup_step_overlay_title),
            description = stringResource(R.string.setup_step_overlay_desc),
            done = status.overlayAllowed,
            onClick = {
                openSettings(
                    context,
                    Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        "package:${context.packageName}".toUri(),
                    ),
                )
            },
        )
        SetupStep(
            number = 4,
            title = stringResource(R.string.setup_step_battery_title),
            description = stringResource(R.string.setup_step_battery_desc),
            done = status.batteryUnrestricted,
            onClick = { openSettings(context, batterySettings(context)) },
        )
    }
}

@Composable
private fun SetupStep(
    number: Int,
    title: String,
    description: String,
    done: Boolean,
    onClick: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.setup_step_label, number, title),
                    fontSize = TitleSize,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                if (done) Text(text = "✅", fontSize = TitleSize)
            }
            Text(text = description, fontSize = BodySize)
            if (done) {
                Text(
                    text = stringResource(R.string.setup_done),
                    fontSize = BodySize,
                    color = MaterialTheme.colorScheme.primary,
                )
            } else {
                Button(onClick = onClick, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                    Text(stringResource(R.string.setup_go), fontSize = BodySize)
                }
            }
        }
    }
}

private fun listenerSettings(context: Context): Intent =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS).putExtra(
            Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME,
            PermissionStatus.listenerComponent(context).flattenToString(),
        )
    } else {
        Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
    }

private fun appNotificationSettings(context: Context): Intent =
    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)

private fun appDetailsSettings(context: Context): Intent =
    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "package:${context.packageName}".toUri())

// Sideloaded app (not Play), so the direct exemption dialog is acceptable here.
@android.annotation.SuppressLint("BatteryLife")
private fun batterySettings(context: Context): Intent =
    Intent(
        Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
        "package:${context.packageName}".toUri(),
    )

/** Some OEM ROMs drop specific pages; fall back to the app info page, then main settings. */
private fun openSettings(context: Context, intent: Intent) {
    val candidates = listOf(intent, appDetailsSettings(context), Intent(Settings.ACTION_SETTINGS))
    for (candidate in candidates) {
        try {
            context.startActivity(candidate)
            return
        } catch (_: ActivityNotFoundException) {
            // try next
        }
    }
}
