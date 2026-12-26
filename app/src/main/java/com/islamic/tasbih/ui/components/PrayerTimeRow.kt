package com.islamic.tasbih.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.islamic.tasbih.R
import com.islamic.tasbih.domain.model.PrayerName
import com.islamic.tasbih.domain.model.PrayerTimeItem
import com.islamic.tasbih.domain.model.PrayerTrackingStatus
import com.islamic.tasbih.domain.util.ArabicFormatter
import java.util.Locale

/**
 * Prayer row merged into one TalkBack focus unit via semantics(mergeDescendants = true).
 * Uses FlowRow / flexible spacing so large 200% font scales never clip or overlap.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PrayerTimeRow(
    item: PrayerTimeItem,
    trackingStatus: PrayerTrackingStatus? = null,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val locale = Locale.getDefault()
    val prayerLabel = stringResource(item.name.labelRes)
    val timeLabel = ArabicFormatter.formatTimeDisplay(item.formattedTime, locale)
    val statusNote = if (trackingStatus != null && trackingStatus != PrayerTrackingStatus.NOT_LOGGED) {
        ", ${stringResource(trackingStatus.labelRes)}"
    } else {
        ""
    }

    val rowCd = if (item.isNext) {
        stringResource(R.string.prayer_row_next_cd, prayerLabel, timeLabel) + statusNote
    } else {
        stringResource(R.string.prayer_row_cd, prayerLabel, timeLabel) + statusNote
    }

    val containerColor = if (item.isNext) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainer
    }
    val contentColor = if (item.isNext) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val border = if (item.isNext) {
        BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
    } else {
        null
    }

    val clickMod = if (onClick != null) {
        Modifier.clickable(
            role = Role.Button,
            onClick = onClick
        )
    } else {
        Modifier
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
            .then(clickMod)
            .semantics(mergeDescendants = true) {
                contentDescription = rowCd
            },
        colors = CardDefaults.cardColors(
            containerColor = containerColor,
            contentColor = contentColor
        ),
        border = border
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = when {
                        item.name == PrayerName.SUNRISE -> Icons.Outlined.WbSunny
                        item.isNext -> Icons.Outlined.Schedule
                        item.isAlertEnabled -> Icons.Outlined.NotificationsActive
                        else -> Icons.Outlined.NotificationsOff
                    },
                    contentDescription = null,
                    tint = if (item.isNext) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = prayerLabel,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = if (item.isNext) FontWeight.Bold else FontWeight.Medium
                        )
                        if (item.isNext) {
                            Surface(
                                color = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                shape = MaterialTheme.shapes.small
                            ) {
                                Text(
                                    text = stringResource(R.string.prayer_next_badge),
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                        if (trackingStatus != null && trackingStatus != PrayerTrackingStatus.NOT_LOGGED) {
                            val badgeIcon = when (trackingStatus) {
                                PrayerTrackingStatus.PRAYED_ON_TIME -> Icons.Outlined.CheckCircle
                                PrayerTrackingStatus.PRAYED_LATE -> Icons.Outlined.AccessTime
                                PrayerTrackingStatus.MISSED -> Icons.Outlined.Cancel
                                PrayerTrackingStatus.NOT_LOGGED -> null
                            }
                            if (badgeIcon != null) {
                                Icon(
                                    imageVector = badgeIcon,
                                    contentDescription = null,
                                    tint = when (trackingStatus) {
                                        PrayerTrackingStatus.PRAYED_ON_TIME -> MaterialTheme.colorScheme.primary
                                        PrayerTrackingStatus.PRAYED_LATE -> MaterialTheme.colorScheme.secondary
                                        PrayerTrackingStatus.MISSED -> MaterialTheme.colorScheme.error
                                        PrayerTrackingStatus.NOT_LOGGED -> MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Text(
                text = timeLabel,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = if (item.isNext) FontWeight.Bold else FontWeight.SemiBold
            )
        }
    }
}

