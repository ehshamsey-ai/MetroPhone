package com.metrophone.dialer.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.CallMade
import androidx.compose.material.icons.automirrored.outlined.CallMissed
import androidx.compose.material.icons.automirrored.outlined.CallReceived
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.CallEnd
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrophone.dialer.model.CallDirection
import com.metrophone.dialer.model.CallLogEntry
import com.metrophone.dialer.ui.components.ContactAvatarTile
import com.metrophone.dialer.ui.components.MetroBanner
import com.metrophone.dialer.ui.components.formatCallDuration
import com.metrophone.dialer.ui.components.formatRelativeTime
import com.metrophone.dialer.ui.components.metroTilt
import com.metrophone.dialer.ui.theme.MetroPalette
import com.metrophone.dialer.ui.theme.MetroTheme
import com.metrophone.dialer.ui.theme.MetroTypography
import java.util.Locale

@Composable
fun HistoryScreen(
    entries: List<CallLogEntry>,
    isDemoData: Boolean,
    isDefaultDialer: Boolean,
    onCall: (String) -> Unit,
    onSms: (String) -> Unit,
    onGrantPermissions: () -> Unit,
    onSetDefaultDialer: () -> Unit
) {
    val palette = MetroTheme.palette
    val strings = MetroTheme.strings
    var missedOnly by remember { mutableStateOf(false) }

    val filtered = remember(entries, missedOnly) {
        if (missedOnly) {
            entries.filter { it.direction == CallDirection.MISSED || it.direction == CallDirection.REJECTED }
        } else {
            entries
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Filter strip (All / Missed) in pure Metro style
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterTab(
                text = strings.filterAll,
                selected = !missedOnly,
                onClick = { missedOnly = false }
            )
            FilterTab(
                text = strings.filterMissed,
                selected = missedOnly,
                onClick = { missedOnly = true }
            )
            Spacer(modifier = Modifier.weight(1f))
            if (isDemoData) {
                Text(
                    text = strings.demoDataBadge,
                    fontSize = 11.sp,
                    color = palette.accent
                )
            }
        }

        if (isDemoData) {
            MetroBanner(
                message = strings.grantPermissionHint,
                actionLabel = strings.grantPermissions,
                onAction = onGrantPermissions,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
            )
        } else if (!isDefaultDialer) {
            MetroBanner(
                message = strings.defaultDialerBanner,
                actionLabel = strings.setDefaultDialer,
                onAction = onSetDefaultDialer,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
            )
        }

        if (filtered.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (missedOnly) strings.noMissedCalls else strings.noHistory,
                    style = MetroTypography.ItemTitle,
                    color = palette.onBackgroundMuted
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(filtered, key = { "${it.id}_${it.timestampMillis}" }) { entry ->
                    HistoryRow(
                        entry = entry,
                        onCall = { onCall(entry.number) },
                        onSms = { onSms(entry.number) }
                    )
                }
            }
        }
    }
}

@Composable
private fun FilterTab(
    text: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val palette = MetroTheme.palette
    Column(
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp)
    ) {
        Text(
            text = text,
            style = MetroTypography.SectionHeader,
            color = if (selected) palette.accent else palette.onBackgroundSubtle
        )
        Spacer(modifier = Modifier.height(3.dp))
        Box(
            modifier = Modifier
                .width(if (selected) 28.dp else 0.dp)
                .height(2.dp)
                .background(palette.accent, RectangleShape)
        )
    }
}

@Composable
private fun HistoryRow(
    entry: CallLogEntry,
    onCall: () -> Unit,
    onSms: () -> Unit
) {
    val palette = MetroTheme.palette
    val strings = MetroTheme.strings
    val isMissed = entry.direction == CallDirection.MISSED || entry.direction == CallDirection.REJECTED

    val dirIcon = when (entry.direction) {
        CallDirection.INCOMING -> Icons.AutoMirrored.Outlined.CallReceived
        CallDirection.OUTGOING -> Icons.AutoMirrored.Outlined.CallMade
        CallDirection.MISSED -> Icons.AutoMirrored.Outlined.CallMissed
        CallDirection.REJECTED -> Icons.Outlined.CallEnd
    }
    val dirColor = when (entry.direction) {
        CallDirection.MISSED, CallDirection.REJECTED -> MetroPalette.Missed
        CallDirection.INCOMING -> MetroPalette.Incoming
        CallDirection.OUTGOING -> palette.accent
    }
    val dirLabel = when (entry.direction) {
        CallDirection.INCOMING -> strings.incomingLabel
        CallDirection.OUTGOING -> strings.outgoingLabel
        CallDirection.MISSED -> strings.missedLabel
        CallDirection.REJECTED -> strings.rejectedLabel
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .metroTilt(0.985f)
            .clickable(onClick = onCall)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ContactAvatarTile(
            name = entry.name,
            photoUri = entry.photoUri,
            size = 54.dp,
            fallbackColor = if (isMissed) MetroPalette.Missed else palette.accent
        )

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = entry.displayName.ifBlank { strings.privateNumber },
                    style = MetroTypography.ItemTitle,
                    color = if (isMissed) MetroPalette.Missed else palette.onBackground,
                    fontWeight = if (isMissed) FontWeight.Medium else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (entry.count > 1) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = String.format(Locale.US, strings.callCountFormat, entry.count),
                        style = MetroTypography.ItemSubtitle,
                        color = palette.onBackgroundMuted
                    )
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = dirIcon,
                    contentDescription = dirLabel,
                    tint = dirColor,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = buildString {
                        append(dirLabel)
                        append(" · ")
                        append(formatRelativeTime(entry.timestampMillis, strings))
                        if (entry.durationSeconds > 0L) {
                            append(" · ")
                            append(formatCallDuration(entry.durationSeconds))
                        }
                    },
                    style = MetroTypography.ItemSubtitle,
                    color = palette.onBackgroundMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (entry.number.isNotBlank()) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clickable(onClick = onSms),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Sms,
                    contentDescription = strings.sendSms,
                    tint = palette.onBackgroundSubtle,
                    modifier = Modifier.size(19.dp)
                )
            }
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clickable(onClick = onCall),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Call,
                    contentDescription = strings.call,
                    tint = palette.accent,
                    modifier = Modifier.size(21.dp)
                )
            }
        }
    }
}
