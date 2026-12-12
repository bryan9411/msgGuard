package com.msgguard.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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

private val TimeFormat = DateTimeFormatter.ofPattern("HH:mm")

/** Today's warnings, newest first: ones still to handle on top, handled ones as a quiet list below. */
@Composable
fun HomeScreen(
    alerts: List<AlertRecord>,
    onOpenMessage: (AlertRecord) -> Unit,
    onAcknowledge: (AlertRecord) -> Unit,
) {
    val (handled, pending) = alerts.asReversed().partition { it.acknowledged }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).navigationBarsPadding()) {
        if (pending.isEmpty()) {
            StatusHeader(
                color = Pine,
                amulet = R.drawable.ic_amulet_safe,
                title = stringResource(R.string.home_protecting),
                description = stringResource(R.string.home_protecting_desc),
            )
        } else {
            StatusHeader(
                color = Alarm,
                amulet = R.drawable.ic_amulet_alert,
                title = stringResource(R.string.home_alert_title, pending.size),
                description = stringResource(R.string.home_alert_desc),
            )
        }
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            pending.forEach { PendingAlert(it, onOpenMessage, onAcknowledge) }
            if (alerts.isEmpty()) {
                Text(
                    text = stringResource(R.string.home_today_empty),
                    fontSize = TitleSize,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = stringResource(R.string.home_watching, AppAllowlist.displayNames.joinToString("、")),
                    fontSize = BodySize,
                    lineHeight = 30.sp,
                )
            }
            if (handled.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.home_handled_title),
                    fontSize = TitleSize,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 8.dp),
                )
                Column {
                    handled.forEach {
                        HandledAlert(it, onOpenMessage)
                        HorizontalDivider()
                    }
                }
            }
            Text(
                text = stringResource(R.string.home_today_cleared),
                fontSize = 16.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun PendingAlert(
    alert: AlertRecord,
    onOpenMessage: (AlertRecord) -> Unit,
    onAcknowledge: (AlertRecord) -> Unit,
) {
    Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainerLowest) {
        Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            AlertHeading(alert)
            Text(alert.reason, fontSize = 22.sp, lineHeight = 31.sp, fontWeight = FontWeight.Medium)
            alert.domain?.let {
                Text(
                    text = stringResource(R.string.home_domain, it),
                    fontSize = 18.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            PrimaryButton(stringResource(R.string.home_acknowledge), { onAcknowledge(alert) })
            SecondaryButton(stringResource(R.string.home_open_message), { onOpenMessage(alert) })
        }
    }
}

@Composable
private fun HandledAlert(alert: AlertRecord, onOpenMessage: (AlertRecord) -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clickable(onClickLabel = stringResource(R.string.home_open_message)) { onOpenMessage(alert) }
            .padding(vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        AlertHeading(alert)
        Text(alert.reason, fontSize = 18.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            text = stringResource(R.string.home_open_message),
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

@Composable
private fun AlertHeading(alert: AlertRecord) {
    val (level, color) = when (alert.level) {
        VerdictLevel.SCAM -> stringResource(R.string.home_level_scam) to Alarm
        VerdictLevel.SUSPICIOUS -> stringResource(R.string.home_level_suspicious) to Amber
        VerdictLevel.SAFE -> stringResource(R.string.home_level_safe) to Pine
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(level, fontSize = TitleSize, fontWeight = FontWeight.Black, color = color)
        Text(
            text = AppAllowlist.displayName(alert.sourceApp),
            fontSize = BodySize,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = 12.dp).weight(1f),
        )
        Text(
            text = TimeFormat.format(Instant.ofEpochMilli(alert.time).atZone(ZoneId.systemDefault())),
            fontSize = 18.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
