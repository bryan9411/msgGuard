package com.msgguard.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.msgguard.R
import com.msgguard.listener.AppAllowlist
import com.msgguard.model.AlertRecord
import com.msgguard.model.VerdictLevel
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val BodySize = 20.sp
private val TitleSize = 24.sp
private val TimeFormat = DateTimeFormatter.ofPattern("HH:mm")
private val ScamRed = Color(0xFFD32F2F)
private val SuspiciousOrange = Color(0xFFE65100)

/** Protection status plus today's warnings, newest first. */
@Composable
fun HomeScreen(status: PermissionStatus, alerts: List<AlertRecord>) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        StatusCard(status)
        Text(
            text = stringResource(R.string.home_today_title, alerts.size),
            fontSize = TitleSize,
            fontWeight = FontWeight.Bold,
        )
        if (alerts.isEmpty()) {
            Text(text = stringResource(R.string.home_today_empty), fontSize = BodySize)
        } else {
            alerts.asReversed().forEach { AlertRow(it) }
        }
        Text(
            text = stringResource(R.string.home_today_cleared),
            fontSize = 16.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun StatusCard(status: PermissionStatus) {
    val ok = status.allGranted
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (ok) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.errorContainer
            },
        ),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(if (ok) R.string.home_protecting else R.string.home_missing),
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = if (ok) {
                    stringResource(R.string.home_protecting_desc)
                } else {
                    stringResource(R.string.home_missing_desc, missingSteps(status).joinToString("、"))
                },
                fontSize = BodySize,
            )
        }
    }
}

@Composable
private fun missingSteps(status: PermissionStatus): List<String> = buildList {
    if (!status.listenerEnabled) add(stringResource(R.string.setup_step_listener_title))
    if (!status.notificationsAllowed) add(stringResource(R.string.setup_step_notify_title))
    if (!status.overlayAllowed) add(stringResource(R.string.setup_step_overlay_title))
    if (!status.batteryUnrestricted) add(stringResource(R.string.setup_step_battery_title))
}

@Composable
private fun AlertRow(alert: AlertRecord) {
    val (levelText, levelColor) = when (alert.level) {
        VerdictLevel.SCAM -> stringResource(R.string.home_level_scam) to ScamRed
        VerdictLevel.SUSPICIOUS -> stringResource(R.string.home_level_suspicious) to SuspiciousOrange
        VerdictLevel.SAFE -> stringResource(R.string.home_level_safe) to MaterialTheme.colorScheme.primary
    }
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = levelText,
                    fontSize = TitleSize,
                    fontWeight = FontWeight.Bold,
                    color = levelColor,
                )
                Text(
                    text = AppAllowlist.displayName(alert.sourceApp),
                    fontSize = BodySize,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(start = 12.dp).weight(1f),
                )
                Text(
                    text = TimeFormat.format(Instant.ofEpochMilli(alert.time).atZone(ZoneId.systemDefault())),
                    fontSize = BodySize,
                )
            }
            Text(text = alert.reason, fontSize = BodySize)
            alert.domain?.let {
                Text(
                    text = stringResource(R.string.home_domain, it),
                    fontSize = BodySize,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
