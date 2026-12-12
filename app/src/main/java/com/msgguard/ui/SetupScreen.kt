package com.msgguard.ui

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import com.msgguard.R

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

    val done = listOf(
        status.listenerEnabled, status.notificationsAllowed, status.overlayAllowed, status.batteryUnrestricted,
    )
    // Opens on the first unfinished step and moves on when one is finished; any step can still be tapped open.
    var expanded by remember(done) { mutableIntStateOf(done.indexOf(false)) }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).navigationBarsPadding()) {
        StatusHeader(
            color = Pine,
            amulet = R.drawable.ic_amulet_safe,
            title = stringResource(R.string.setup_title, done.count { !it }),
            description = stringResource(R.string.setup_intro),
        ) { Progress(done) }

        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // Sideloaded APKs on Android 13+ get "restricted settings" (T02 Findings): notification
            // access (and overlay on Android 16) is denied until the user allows it in App info.
            val mayBeRestricted = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
            SetupStep(
                number = 1,
                title = stringResource(R.string.setup_step_listener_title),
                description = stringResource(R.string.setup_step_listener_desc),
                done = done[0],
                expanded = expanded == 0,
                onExpand = { expanded = 0 },
                restrictedHelp = mayBeRestricted,
                onClick = { openSettings(context, listenerSettings(context)) },
            )
            SetupStep(
                number = 2,
                title = stringResource(R.string.setup_step_notify_title),
                description = stringResource(R.string.setup_step_notify_desc),
                done = done[1],
                expanded = expanded == 1,
                onExpand = { expanded = 1 },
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
                done = done[2],
                expanded = expanded == 2,
                onExpand = { expanded = 2 },
                restrictedHelp = mayBeRestricted,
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
                done = done[3],
                expanded = expanded == 3,
                onExpand = { expanded = 3 },
                onClick = { openSettings(context, batterySettings(context)) },
            )
        }
    }
}

@Composable
private fun Progress(done: List<Boolean>) {
    Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        done.forEach {
            Box(
                Modifier
                    .weight(1f)
                    .height(8.dp)
                    .background(if (it) Cord else Color.White.copy(alpha = 0.3f), CircleShape),
            )
        }
    }
}

@Composable
private fun SetupStep(
    number: Int,
    title: String,
    description: String,
    done: Boolean,
    expanded: Boolean,
    onExpand: () -> Unit,
    onClick: () -> Unit,
    restrictedHelp: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    val open = expanded && !done
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = if (open) colors.surfaceContainerLowest else Color.Transparent,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .clickable(enabled = !done && !expanded, onClick = onExpand)
                .padding(horizontal = if (open) 20.dp else 12.dp, vertical = if (open) 20.dp else 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (done) "✓" else number.toString(),
                    color = if (done || open) colors.onPrimary else colors.primary,
                    fontSize = BodySize,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .size(40.dp)
                        .background(if (done || open) colors.primary else colors.primaryContainer, CircleShape)
                        .wrapContentHeight(),
                )
                Text(
                    text = title,
                    fontSize = if (open) TitleSize else BodySize,
                    lineHeight = 32.sp,
                    fontWeight = if (open) FontWeight.Bold else FontWeight.Medium,
                    modifier = Modifier.weight(1f).padding(start = 14.dp),
                )
                if (done) Text(stringResource(R.string.setup_done), fontSize = 18.sp, color = colors.primary)
            }
            if (open) {
                Text(description, fontSize = BodySize, lineHeight = 30.sp)
                PrimaryButton(stringResource(R.string.setup_go), onClick)
                if (restrictedHelp) RestrictedHelp()
            }
        }
    }
}

@Composable
private fun RestrictedHelp() {
    val context = LocalContext.current
    HorizontalDivider()
    Text(
        text = stringResource(R.string.setup_restricted_title),
        fontSize = BodySize,
        lineHeight = 28.sp,
        fontWeight = FontWeight.Bold,
    )
    Text(stringResource(R.string.setup_restricted_hint), fontSize = 18.sp, lineHeight = 28.sp)
    SecondaryButton(
        stringResource(R.string.setup_open_app_info),
        { openSettings(context, appDetailsSettings(context)) },
    )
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
